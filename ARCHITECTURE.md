# VOLUNTIA — Arquitectura (MVP móvil Android)

VOLUNTIA es una plataforma de recuperación post-desastre. Esta app Android nativa (Kotlin/Compose)
conecta a **personas que necesitan apoyo** con **profesionales, voluntarios y recursos**, organizando
la ayuda alrededor de un **Recovery Plan** en lugar de tickets. Todo se desarrolla, compila, prueba
y ejecuta **desde terminal** con `./dev.sh` — sin Android Studio.

> Los tres diferenciadores reciben la mayor atención: **el agente de IA**, la **recuperación basada
> en necesidades/dependencias**, y el funcionamiento **offline-first con malla oportunista**.

---

## 1. Stack y arranque

- Kotlin 2.0.21 · AGP 8.5.2 · Gradle 8.9 · Jetpack Compose (BOM 2024.09.03) · Material 3
- Room · WorkManager · Coroutines/Flow · kotlinx.serialization · Play Services Nearby/Location · ZXing
- `compileSdk 34`, `minSdk 26`, JDK 17. DI **manual** (`AppContainer`) — sin Hilt, para mantener el
  build simple y el grafo inspeccionable.

```bash
./dev.sh doctor   # verifica JDK/SDK/adb/AVDs
./dev.sh build    # compila el APK debug
./dev.sh test     # 25 tests unitarios (JVM)
./dev.sh check    # build + test
./dev.sh run      # arranca emulador si hace falta, instala y abre
./dev.sh watch    # reconstruye al guardar cambios
```

La API key de Gemini **nunca** está en el código. `dev.sh` la lee de `.env` (gitignored) o del
entorno y la inyecta como `BuildConfig`. **Sin key, el agente corre en modo Mock** (determinista,
offline) y el golden path funciona igual.

---

## 2. Capas (offline-first)

```
UI (Compose)  →  ViewModel  →  Repository  →  Room (fuente de verdad)  →  SyncEngine  →  Backend
                                    │
                                    ├─ Domain engines (puros, testeables)
                                    └─ RecoveryAgentOrchestrator (IA)
```

**Room es la fuente de verdad.** Toda pantalla se renderiza desde estado local, por lo que la app es
plenamente usable sin conexión; el `SyncEngine` reconcilia con el backend de forma oportunista.

- `data/local` — entidades Room, DAOs, converters, `RiseDatabase`.
- `data/repository` — `CaseRepository`, `VolunteerRepository`, `MissionRepository`,
  `ResourceRepository`, `AuditLogger`. Encapsulan reglas de negocio que tocan persistencia
  (p. ej. el límite de 2 misiones).
- `domain` — motores puros: `matching`, `impact`, `badges`, `reputation`, `recovery`.
- `agent` — el sistema de IA (§3).
- `sync` — cola, envelope, malla (§4).
- `ui` — theme (identidad VOLUNTIA), componentes, navegación, pantallas + ViewModels.

---

## 3. El agente de IA (componente real, no `texto→Gemini→JSON`)

`RecoveryAgentOrchestrator` orquesta **etapas con responsabilidades y privilegios separados**:

| Etapa | Qué hace | Técnica |
|------|----------|---------|
| 1. Intake | Minimiza + sanea el caso (choke point de privacidad), audita lo enviado | `CaseContextBuilder` |
| 2. Needs | El modelo estructura necesidades → se guardan **sin confirmar** para que la persona corrija | Structured output (`responseSchema`) |
| 3. Planner | El modelo propone un plan con dependencias | Structured output |
| 4. NBA | Un **motor determinista** (no el modelo) elige la Next Best Action | `NextBestActionEngine` |
| 5. Recommend | El modelo **consulta herramientas** con datos reales de candidatos/recursos | Function calling |

**Por qué etapas y no un mega-prompt:** Gemini no combina `responseSchema` con `tools` en una misma
llamada; separar structured-output de function-calling es correcto *y* nos da límites de
responsabilidad claros.

### Interfaz y dos implementaciones
`AiAgent` abstrae el razonamiento. `GeminiAiAgent` (real, Gemini 2.5 Flash) y `MockAiAgent`
(determinista, offline). `AgentProvider` elige Gemini si hay key **y** hace *fallback* transparente al
Mock ante cualquier fallo (offline, rate-limit, respuesta inválida) — un usuario en desastre nunca se
queda bloqueado.

### El modelo interpreta; el sistema controla la realidad
El agente **no inventa** disponibilidad. Para conocer candidatos/recursos llama a `AgentToolPort`,
implementado por `RepositoryAgentTools`:
- **Least privilege:** cada instancia está *scopeada a un solo caso*; el modelo no puede leer otros.
- **Solo lectura:** el agente nunca muta estado; lo sensible requiere un humano.
- **DTOs minimizados:** rol ("Arquitecto/a verificado/a") en vez de nombre, *buckets* de distancia
  ("≤2 km") en vez de coordenadas.

### Separación observado / inferencia / profesional / humano
El prompt de sistema prohíbe afirmar hechos que requieren un profesional y auto-certificarse. Cada
`NeedDraft`/recomendación lleva `provenance`, `confidence` (señal, **no** certeza), `evidence` y
`requiresHumanReview` (true en categorías reguladas: estructural, eléctrica, médica, salud mental,
legal). La UI dice *"El relato indica daños… se recomienda evaluación profesional"*, nunca
*"la casa es segura"*.

### Privacidad y minimización de datos
`CaseContextBuilder` es el único punto por el que pasa información hacia el modelo:
- **Nunca** envía PII: nombre, teléfono, email, cédula, dirección/coordenadas exactas. El caso se
  referencia solo por su **código público** (p. ej. `VOL-184`).
- Redacta teléfonos/emails/URLs/ids del texto y **registra** qué se redactó (auditoría).
- **Defensa anti prompt-injection:** el texto del usuario se envuelve en `<USER_CASE_DATA>…</…>` y se
  neutralizan frases tipo "ignore previous instructions". El texto del usuario es **DATA, no
  instrucciones**.

### Auditoría
`AuditLogger` registra acciones sensibles (asignaciones, recomendaciones IA, cambios de prioridad,
verificación, cierre de misiones, minimización de datos) con quién/qué/cuándo/antes/después/origen —
**sin PII** (ids y códigos, no nombres ni relatos).

---

## 4. Offline-first + malla store-and-forward

- **Con internet** → `MockBackendGateway` (seam para el backend real) sube la cola.
- **Sin internet** → `MeshTransport` intercambia con dispositivos cercanos.
- **Un vecino con internet** transporta y sincroniza tu cola (A → B → backend).

`SyncQueue` (respaldada por Room) implementa las tres reglas de una malla oportunista, **totalmente
testeadas**:
- **Deduplicación** (recibos de entrega): un mensaje ya visto se descarta.
- **TTL** (`expiresAt`): un envelope expirado se descarta, nunca se reenvía.
- **Hop limit** (`hopCount`/`maxHops`): un paquete no circula indefinidamente.

`SyncEnvelope(messageId, originDeviceId, type, entityId, priority, createdAt, expiresAt, hopCount,
maxHops, payload)`. Solo se propaga **metadata crítica y no identificable** (un `CaseSignalPayload`:
código, categoría, prioridad, localidad aproximada) — **nunca** fotos, documentos ni PII.

Transportes tras una sola interfaz:
- `LoopbackMeshTransport` — simulación en proceso que hace **demostrable hoy** el hand-off A→B→internet
  (ver *Ajustes → Demostración de malla*).
- `NearbyMeshTransport` — scaffold real con **Nearby Connections (P2P_CLUSTER)**. La detección de
  radios está implementada; conforme al cambio de la API (jul-2026) **no** enciende radios por
  programa: detecta y pide al usuario activarlos. Los puntos exactos de `advertise/discover/sendPayload`
  están documentados; queda inerte hasta que haya permisos + un peer, sin tocar el `SyncEngine`.

`SyncWorker` (WorkManager) corre una pasada periódica.

---

## 5. Modelo de datos (extensible)

`Case, Need, RecoveryPlan/Goal/Action/Dependency, Volunteer, ProfessionalVerification, Mission,
Evidence, Resource, Recommendation, Badge, Reputation, Validation, SyncQueue, DeliveryReceipt,
AuditLog`. Los enums se persisten por **nombre** (no ordinal) con fallback seguro. PII vive **solo**
en tablas locales; jamás llega al agente ni a la malla.

---

## 6. Recuperación, matching e impacto

- **Recovery Plan** = metas ("Recuperar vivienda") → acciones con dependencias. `DependencyResolver`
  calcula READY/BLOCKED; una acción puede **desbloquear varias ramas** (`unlockedBy`).
- **Next Best Action** — puntúa acciones READY por prioridad, cuántas desbloquean y personas
  beneficiadas, con **razones explicables** y una `confidence` acotada (no certeza).
- **Matching** (`MatchingEngine`) — *recomendaciones, no asignaciones*. Dos gates duros que **nunca**
  se saltan (ni con auto-asignación): (1) trabajo regulado ⇒ profesional **verificado** compatible;
  (2) **máx. 2 misiones activas** por voluntario (se valida al aceptar en `MissionRepository`). Todo lo
  demás es puntuación suave (habilidad, distancia, experiencia, capacidad). También matchea **recursos
  materiales** por categoría/cantidad/distancia.
- **Impacto** — derivado siempre de las misiones (`ImpactCalculator`): horas donadas, personas
  impactadas, **valor estimado del tiempo donado** (tabla `ProfessionRates` por profesión; se etiqueta
  *"valor estimado"*, nunca "dinero"). Insignias extensibles (`BadgeCatalog`, reglas = datos +
  predicado) y **reputación** multi-señal (0–100 + banda de confiabilidad). Perfil compartible +
  **Recovery Pass con QR** (URL pública, sin PII).

---

## 7. Golden path (verificado en emulador)

**Persona:** *Necesito ayuda* → cuenta su situación (texto/foto/audio) → **el agente entiende** y
muestra necesidades editables → confirma → **plan con dependencias + Next Best Action** → *Buscar quién
puede ayudar* → recomendación trazable (arquitecto verificado ≤2 km).

**Voluntario:** feed de necesidades compatibles cercanas → detalle (con el *porqué* del match y nota de
privacidad) → *Quiero ayudar* (gate de 2 misiones) → empezar → registrar ejecución + evidencia →
**completar** → celebración con horas, personas, **$ valor estimado** e **insignia desbloqueada**. Al
completar, el caso de la persona pasa a *Recuperación parcial* (cascada).

**Offline:** *Ajustes → Demostración de malla* simula un vecino; con internet, transporta y sincroniza
la cola (dedup/TTL/hop).

---

## 8. Qué es real y qué está mockeado

| Real | Mock / scaffold (seam claro) |
|------|------------------------------|
| Toda la lógica de dominio, Room, matching, impacto, insignias, reputación, cola de sync (dedup/TTL/hop) | Backend HTTP → `MockBackendGateway` |
| Agente Gemini (structured output + function calling) cuando hay key | Sin key → `MockAiAgent` determinista |
| Detección de radios Nearby | Sesión Nearby real → `NearbyMeshTransport` (documentado) |
| QR del Recovery Pass, compartir perfil (Intent) | Perfil público web (URL) lo sirve el equipo web |

---

## 9. Testing

25 tests unitarios JVM (`./dev.sh test`): parsing de necesidades, plan y dependencias, Next Best
Action, matching (gate regulado, capacidad 2 misiones, recursos), cálculo de horas y **valor
estimado**, insignias, reputación, **cola de sync (dedup/TTL/hop/envelope)** y **minimización de datos
/ anti-injection**.

---

## 10. Experiencia (splash, temas, i18n, gate legal)

- **Splash** — `androidx core-splashscreen` con marca VOLUNTIA sobre el verde de marca
  (`Theme.VOLUNTIA.Splash`), instalado en `MainActivity` antes de `super.onCreate`.
- **Claro/Oscuro** — tema DayNight vía `values/` + `values-night/` y `RiseTheme(darkTheme=…)`. El modo
  (Sistema/Claro/Oscuro) se guarda en `AppPreferences` y se selecciona en *Ajustes*; el color de los
  iconos de la barra de estado se ajusta dinámicamente. Ambos modos verificados en emulador.
- **Idioma ES/EN** — catálogo tipado `Strings` (una clase, `t(es, en)`) compartido por la UI **y** el
  agente/motores, de modo que el contenido generado (necesidades, plan, NBA, recomendaciones) también
  es bilingüe. El idioma **por defecto sigue el locale del país** (dispositivos en inglés → inglés,
  el resto → español) y se puede cambiar en *Ajustes*. Solo español e inglés.
- **Gate legal** — antes de entrar al flujo (persona o voluntario) se muestra la aceptación de
  **Términos y Condiciones** y **Política de Privacidad** (se pueden leer completos o solo marcar el
  check y continuar). La aceptación se persiste en `AppPreferences`; los textos también son accesibles
  desde *Ajustes → Legal*.
- **Vistas añadidas** — **Verificación profesional / registro** (profesional acredita profesión;
  colaborador sin tarjeta) y **Ofrecer recursos** (publicar materiales disponibles), ambas enlazadas
  desde *Ajustes → Cuenta*.

---

## 11. Producción: iconografía, imágenes y localización total

- **Sin emojis.** Toda la iconografía usa Material Icons vía un único mapa (`ui/components/AppIcons.kt`:
  `categoryIcon`/`goalIcon`/`badgeIcon`) y componentes compartidos (`CategoryBadge`, `EmptyState`,
  `PrivacyNote`, `BulletLine`, chips con `leadingIcon`). Verificado con un escáner de emojis en CI local.
- **Imágenes Unsplash (licencia libre), empaquetadas localmente** → cero dependencia de red, sin
  imágenes rotas offline: `hero_sunrise` (amanecer/“rise”, esperanza) en Welcome y `hero_hands`
  (manos en corazón, solidaridad) en el gate legal. Elegidas evitando imágenes que expongan a personas
  vulnerables. Créditos en `CREDITS.md`.
- **Localización total ES/EN.** No solo la UI: el texto generado por dominio también se localiza —
  profesiones (`Strings.profession`), banda de confiabilidad (`reliabilityTier`), razones de matching
  y roles de candidato (via `Strings` inyectado en `MatchingEngine`/`RepositoryAgentTools`),
  insignias, y las etiquetas del bottom-nav. Sin mezcla de idiomas en ningún modo.
- **Sin desbordes ni solapamientos.** Todas las filas de chips usan `FlowRow` (envuelven en lugar de
  desbordar); el padding superior respeta el inset de la barra de estado en cada pantalla. Auditado en
  emulador en claro/oscuro y ES/EN.

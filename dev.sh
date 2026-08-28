#!/usr/bin/env bash
set -euo pipefail

# RISE — terminal-only dev flow. No Android Studio required.
# Conserves the repo's existing dev.sh pattern (run/watch/logs/stop) and extends
# it with build/test/emulator/doctor and Gemini key injection.

export ANDROID_HOME="${ANDROID_HOME:-/opt/homebrew/share/android-commandlinetools}"
export ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-$ANDROID_HOME}"
export PATH="$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$PATH"

APP_ID="com.insights.voluntia"
ACTIVITY="$APP_ID/org.rise.app.MainActivity"
SRC_DIR="app/src"
ROOT_DIR="$(cd "$(dirname "$0")" && pwd)"
cd "$ROOT_DIR"

c_reset="\033[0m"; c_purple="\033[35m"; c_green="\033[32m"; c_red="\033[31m"; c_dim="\033[2m"; c_yellow="\033[33m"
log() { echo -e "${c_purple}[dev]${c_reset} $*"; }
ok()  { echo -e "${c_green}[dev]${c_reset} $*"; }
warn(){ echo -e "${c_yellow}[dev]${c_reset} $*"; }
err() { echo -e "${c_red}[dev]${c_reset} $*" >&2; }

# --- Gemini key: read from .env (gitignored) or environment; never hardcoded. ---
load_env() {
  if [ -f "$ROOT_DIR/.env" ]; then
    # shellcheck disable=SC1090
    set -a; . "$ROOT_DIR/.env"; set +a
  fi
  if [ -n "${GEMINI_API_KEY:-}" ]; then
    GRADLE_KEY_ARGS=(-PGEMINI_API_KEY="${GEMINI_API_KEY}")
    [ -n "${GEMINI_MODEL:-}" ] && GRADLE_KEY_ARGS+=(-PGEMINI_MODEL="${GEMINI_MODEL}")
    ok "Gemini key detectada → el agente usará la API real (${GEMINI_MODEL:-gemini-2.5-flash})."
  else
    GRADLE_KEY_ARGS=()
    warn "Sin GEMINI_API_KEY → el agente correrá en modo Mock (offline, determinista)."
    warn "Para usar Gemini real: copia .env.example a .env y añade tu key de Google AI Studio."
  fi
}

doctor() {
  local ok_all=1
  log "Verificando prerequisitos…"
  if command -v java >/dev/null 2>&1; then ok "java: $(java -version 2>&1 | head -1)"; else err "java no encontrado (se requiere JDK 17)"; ok_all=0; fi
  if [ -d "$ANDROID_HOME" ]; then ok "ANDROID_HOME: $ANDROID_HOME"; else err "ANDROID_HOME inválido: $ANDROID_HOME"; ok_all=0; fi
  if [ -d "$ANDROID_HOME/platforms/android-34" ]; then ok "platform android-34 instalado"; else err "Falta 'platforms;android-34' (sdkmanager \"platforms;android-34\")"; ok_all=0; fi
  if ls "$ANDROID_HOME/build-tools/34."* >/dev/null 2>&1; then ok "build-tools 34.x instalado"; else warn "build-tools 34.x no encontrado"; fi
  if command -v adb >/dev/null 2>&1; then ok "adb disponible"; else err "adb no encontrado"; ok_all=0; fi
  local avds; avds="$(emulator -list-avds 2>/dev/null || true)"
  if [ -n "$avds" ]; then ok "AVDs: $(echo "$avds" | tr '\n' ' ')"; else warn "No hay AVDs. Crea uno o conecta un dispositivo físico."; fi
  [ "$ok_all" = 1 ] && ok "Entorno listo." || { err "Faltan prerequisitos (ver arriba)."; return 1; }
}

pick_device() {
  local serial
  serial="$(adb devices | awk 'NR>1 && $2=="device" {print $1; exit}')"
  echo "${serial}"
}

ensure_device() {
  local serial; serial="$(pick_device)"
  if [ -n "$serial" ]; then echo "$serial"; return 0; fi
  warn "No hay dispositivo/emulador. Intentando arrancar un emulador…" >&2
  local avd; avd="$(emulator -list-avds 2>/dev/null | head -1)"
  if [ -z "$avd" ]; then err "No hay AVDs disponibles. Conecta un dispositivo o crea un AVD."; return 1; fi
  ( emulator -avd "$avd" -netdelay none -netspeed full >/dev/null 2>&1 & )
  log "Esperando a que el emulador ($avd) inicie…" >&2
  adb wait-for-device
  # wait for full boot
  local booted=""
  for _ in $(seq 1 60); do
    booted="$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')"
    [ "$booted" = "1" ] && break
    sleep 2
  done
  serial="$(pick_device)"
  [ -n "$serial" ] && echo "$serial" || { err "El emulador no terminó de arrancar."; return 1; }
}

build_debug() {
  log "Compilando (assembleDebug)…"
  ./gradlew -q :app:assembleDebug ${GRADLE_KEY_ARGS[@]+"${GRADLE_KEY_ARGS[@]}"}
}

install_launch() {
  local serial="$1"
  log "Instalando en ${serial}…"
  adb -s "${serial}" install -r -t app/build/outputs/apk/debug/app-debug.apk >/dev/null
  log "Abriendo la app…"
  adb -s "${serial}" shell am start -n "$ACTIVITY" >/dev/null 2>&1 || true
  ok "Listo. RISE en pantalla."
}

src_signature() {
  find "$SRC_DIR" build.gradle.kts app/build.gradle.kts -type f \
    \( -name '*.kt' -o -name '*.xml' -o -name '*.kts' \) -exec stat -f '%m %N' {} + 2>/dev/null | sort | shasum | awk '{print $1}'
}

cmd="${1:-run}"
load_env

case "$cmd" in
  doctor) doctor ;;
  build)  build_debug; ok "APK: app/build/outputs/apk/debug/app-debug.apk" ;;
  test)
    log "Ejecutando tests unitarios (JVM)…"
    ./gradlew :app:testDebugUnitTest ${GRADLE_KEY_ARGS[@]+"${GRADLE_KEY_ARGS[@]}"}
    ok "Tests completados. Reporte: app/build/reports/tests/testDebugUnitTest/index.html"
    ;;
  check) build_debug; ./gradlew :app:testDebugUnitTest ${GRADLE_KEY_ARGS[@]+"${GRADLE_KEY_ARGS[@]}"}; ok "Build + tests OK." ;;
  emulator) ensure_device >/dev/null && ok "Emulador listo." ;;
  run)
    serial="$(ensure_device)"
    build_debug
    install_launch "$serial"
    ;;
  watch)
    serial="$(ensure_device)"
    ok "Modo watch en ${serial}. Guarda cualquier .kt/.xml para reconstruir. Ctrl+C para salir."
    build_debug && install_launch "$serial" || true
    last="$(src_signature)"
    while true; do
      sleep 2
      current="$(src_signature)"
      if [ "$current" != "$last" ]; then
        last="$current"
        echo -e "${c_dim}--- cambios detectados ---${c_reset}"
        build_debug && install_launch "$serial" || true
      fi
    done
    ;;
  logs)
    serial="$(pick_device)"; [ -z "$serial" ] && { err "No hay dispositivo."; exit 1; }
    adb -s "${serial}" logcat -c
    adb -s "${serial}" logcat "$APP_ID:V" "RISE:V" AndroidRuntime:E "*:S"
    ;;
  stop)
    serial="$(pick_device)"; [ -z "$serial" ] && { err "No hay dispositivo."; exit 1; }
    adb -s "${serial}" shell am force-stop "$APP_ID"; ok "App detenida."
    ;;
  clean) ./gradlew clean; ok "Limpio." ;;
  backend)
    # Deploy the Firebase backend (functions + Firestore rules/indexes). Storage rules deploy once
    # the bucket is provisioned (see BACKEND.md).
    log "Desplegando funciones + reglas de Firestore…"
    firebase deploy --only functions,firestore:rules,firestore:indexes --project voluntia
    ok "Backend desplegado."
    ;;
  *)
    cat <<EOF
Uso: ./dev.sh [comando]

  doctor    Verifica JDK, SDK, adb, AVDs.
  build     Compila el APK debug.
  test      Ejecuta los tests unitarios (JVM).
  check     build + test.
  run       Compila, arranca emulador si hace falta, instala y abre (por defecto).
  watch     Igual que run y reconstruye al guardar cambios.
  emulator  Arranca un emulador disponible.
  logs      Muestra los logs de RISE.
  stop      Cierra la app.
  clean     gradle clean.

Gemini: exporta GEMINI_API_KEY o crea un archivo .env (ver .env.example).
Sin key, el agente corre en modo Mock (offline, determinista).
EOF
    exit 1
    ;;
esac

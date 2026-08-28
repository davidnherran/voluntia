package org.rise.app.core.i18n

import org.rise.app.core.AppLanguage
import org.rise.app.domain.model.ActionStatus
import org.rise.app.domain.model.CaseStatus
import org.rise.app.domain.model.MissionStatus
import org.rise.app.domain.model.NeedCategory
import org.rise.app.domain.model.Priority

/**
 * The single VOLUNTIA string catalogue for Spanish and English. One class, `t(es, en)` picks the
 * variant — far less boilerplate than parallel resource files and, crucially, usable from BOTH the
 * Compose UI (via LocalStrings) AND the domain/agent layers, so generated content is bilingual too.
 *
 * VOLUNTIA ships in Spanish and English only; the language defaults to the device/country locale and
 * is overridable in Settings.
 */
class Strings(val lang: AppLanguage) {
    private val en get() = lang == AppLanguage.ENGLISH
    private fun t(es: String, en: String): String = if (this.en) en else es

    val appName get() = "VOLUNTIA"

    // --- Auth ---
    val authTitle get() = t("Entra a VOLUNTIA", "Sign in to VOLUNTIA")
    val authSubtitle get() = t(
        "Elige la forma más fácil para ti. Tu cuenta protege tu caso y tu progreso.",
        "Choose the easiest option for you. Your account protects your case and your progress.",
    )
    val continueWithGoogle get() = t("Continuar con Google", "Continue with Google")
    val continueWithPhone get() = t("Continuar con teléfono", "Continue with phone")
    val continueWithEmail get() = t("Continuar con correo", "Continue with email")
    val continueAsGuest get() = t("Entrar como invitado", "Continue as guest")
    val guestNote get() = t(
        "Sin crear cuenta. Podrás vincularla después para no perder tu progreso.",
        "No account needed. You can link one later so you don't lose your progress.",
    )
    val orLabel get() = t("o", "or")
    val emailLabel get() = t("Correo", "Email")
    val passwordLabel get() = t("Contraseña", "Password")
    val nameLabel get() = t("Nombre", "Name")
    val registerTitle get() = t("Crea tu cuenta", "Create your account")
    val loginTitle get() = t("Inicia sesión", "Sign in")
    fun registerSubtitle(role: String) = t(
        if (role == "volunteer") "Regístrate para empezar a ayudar." else "Regístrate para organizar tu recuperación.",
        if (role == "volunteer") "Sign up to start helping." else "Sign up to organize your recovery.",
    )
    fun loginSubtitle(role: String) = t("Nos alegra verte de nuevo.", "Good to see you again.")
    val orContinueWith get() = t("o continúa con", "or continue with")
    val minPasswordHint get() = t("Mínimo 6 caracteres", "At least 6 characters")
    val signInAction get() = t("Entrar", "Sign in")
    val createAccountAction get() = t("Crear cuenta", "Create account")
    val haveAccountQ get() = t("¿Ya tienes cuenta? Entrar", "Already have an account? Sign in")
    val noAccountQ get() = t("¿Nuevo/a? Crear cuenta", "New here? Create account")
    val forgotPassword get() = t("Olvidé mi contraseña", "I forgot my password")
    val resetSent get() = t("Te enviamos un correo para restablecer tu contraseña.", "We sent you a password reset email.")
    val phoneNumberLabel get() = t("Número de teléfono", "Phone number")
    val phoneHint get() = t("Ej: +57 300 123 4567", "E.g. +1 555 123 4567")
    val sendCode get() = t("Enviar código", "Send code")
    val smsCodeLabel get() = t("Código SMS", "SMS code")
    val verifyCode get() = t("Verificar", "Verify")
    val signingIn get() = t("Entrando…", "Signing in…")
    val authPrivacyNote get() = t(
        "Tu identidad se mantiene separada de los datos del caso. El asistente y la malla nunca reciben tus datos de cuenta.",
        "Your identity is kept separate from case data. The assistant and the mesh never receive your account details.",
    )
    fun signedInAs(who: String) = t("Sesión: $who", "Signed in as $who")
    val signOut get() = t("Cerrar sesión", "Sign out")

    // --- Bottom navigation (volunteer) ---
    val navNeeds get() = t("Necesidades", "Needs")
    val navImpact get() = t("Mi impacto", "My impact")
    val navSettings get() = t("Ajustes", "Settings")

    // --- Approximate localities (demo/seed) ---
    val areaCentral get() = t("Zona centro", "Central area")
    val areaNorth get() = t("Zona norte", "North area")

    val you get() = t("Tú", "You")

    // --- Professions (localized labels; ProfessionRates keeps Spanish canonical) ---
    fun profession(key: String?): String = when (key) {
        "architect" -> t("Arquitecto/a", "Architect")
        "civil_engineer" -> t("Ingeniero/a civil", "Civil engineer")
        "electrician_certified" -> t("Electricista certificado/a", "Certified electrician")
        "doctor" -> t("Médico/a", "Doctor")
        "psychologist" -> t("Psicólogo/a", "Psychologist")
        "lawyer" -> t("Abogado/a", "Lawyer")
        "accountant" -> t("Contador/a", "Accountant")
        "it_professional" -> t("Profesional TI", "IT professional")
        "plumber" -> t("Plomero/a", "Plumber")
        "master_builder" -> t("Maestro/a de obra", "Master builder")
        "carpenter" -> t("Carpintero/a", "Carpenter")
        "driver" -> t("Transporte", "Transport")
        "cleaner" -> t("Limpieza y remoción", "Cleanup & removal")
        "general_volunteer" -> t("Voluntario/a general", "General volunteer")
        else -> t("Profesional", "Professional")
    }

    // --- Reliability tier (localized band for a 0..100 score) ---
    fun reliabilityTier(score: Int): String = when {
        score >= 85 -> t("Muy confiable", "Highly reliable")
        score >= 65 -> t("Confiable", "Reliable")
        score >= 40 -> t("En construcción", "Building trust")
        else -> t("Nuevo", "New")
    }

    // --- Match reasons / roles (shown in "why we're showing it to you") ---
    fun matchProfessionFor(prof: String, cat: String) = t("$prof para $cat", "$prof for $cat")
    fun matchSkillFor(cat: String) = t("Habilidad compatible con $cat", "Compatible skill for $cat")
    val matchVerifiedProfessional get() = t("Profesional verificado", "Verified professional")
    fun matchDistanceKm(km: String) = t("A $km km", "$km km away")
    fun matchExperience(n: Int) = t("$n intervenciones previas", "$n previous interventions")
    val matchAvailableNow get() = t("Disponible ahora", "Available now")
    val matchRegulated get() = t("Trabajo regulado: requiere profesional verificado", "Regulated work: requires a verified professional")
    fun ineligibleNeedsVerified(cat: String) = t("Requiere profesional verificado en $cat", "Requires a verified professional in $cat")
    fun ineligibleOtherSpecialty(cat: String) = t("Requiere otra especialidad ($cat)", "Requires a different specialty ($cat)")
    val matchOtherSpecialty get() = t("No coincide con tu especialidad", "Doesn't match your specialty")
    fun ineligibleAtCap(max: Int) = t("Ya tiene $max misiones activas", "Already has $max active missions")
    fun ineligibleCapReached(max: Int) = t("Límite de $max misiones activas alcanzado", "$max active-mission limit reached")
    fun resourceQty(title: String, qty: String, unit: String) = "$title: $qty $unit"
    val resourceCoversFull get() = t("Cubre la cantidad requerida", "Covers the required quantity")
    fun resourceCoversPartial(have: String, need: String, unit: String) =
        t("Cubre parcialmente ($have/$need $unit)", "Partially covers ($have/$need $unit)")
    fun roleVerified(prof: String) = t("$prof verificado/a", "$prof (verified)")
    fun roleUnverified(prof: String) = t("$prof (sin verificar)", "$prof (unverified)")
    val roleCollaborator get() = t("Colaborador/a", "Collaborator")
    val noLocation get() = t("sin ubicación", "no location")

    // --- Common ---
    val continueLabel get() = t("Continuar", "Continue")
    val back get() = t("Volver", "Back")
    val cancel get() = t("Cancelar", "Cancel")
    val loadingShort get() = t("Un momento…", "One moment…")
    val notNow get() = t("Ahora no puedo", "Not right now")
    val readMore get() = t("Leer", "Read")

    // --- Onboarding ---
    val onbSkip get() = t("Saltar", "Skip")
    val onbNext get() = t("Siguiente", "Next")
    val onbStart get() = t("Empezar", "Get started")
    val onb1Title get() = t("Recupérate después del desastre", "Recover after the disaster")
    val onb1Body get() = t(
        "Tras un terremoto, inundación o tormenta, VOLUNTIA te acompaña a rehacer tu vida — con el apoyo de una comunidad que aporta tiempo, oficio y recursos.",
        "After an earthquake, flood or storm, VOLUNTIA helps you rebuild your life — supported by a community that contributes time, skills and resources.",
    )
    val onb2Title get() = t("De la emergencia a un plan", "From emergency to a plan")
    val onb2Body get() = t(
        "Cuenta qué ocurrió con tus palabras. El asistente estructura tus necesidades — techo, agua, electricidad, refugio — en un plan de recuperación claro.",
        "Tell us what happened in your own words. The assistant structures your needs — roof, water, power, shelter — into a clear recovery plan.",
    )
    val onb3Title get() = t("La comunidad responde", "The community responds")
    val onb3Body get() = t(
        "Voluntarios y profesionales cercanos toman las acciones que coinciden con sus habilidades y aportan recursos, mientras tú ves avanzar tu recuperación.",
        "Nearby volunteers and professionals take on the actions that match their skills and contribute resources, while you watch your recovery move forward.",
    )

    // --- Welcome ---
    val welcomeTagline get() = t("Nadie se recupera solo.", "No one recovers alone.")
    val welcomeSubtitle get() = t(
        "VOLUNTIA conecta a quienes necesitan apoyo con personas que aportan tiempo, oficio y recursos para recuperarse después de un desastre.",
        "VOLUNTIA connects those who need support with people who contribute time, skills and resources to recover after a disaster.",
    )
    val needHelp get() = t("Necesito ayuda", "I need help")
    val needHelpBody get() = t(
        "Cuéntanos qué pasó. Te ayudamos a organizar tu recuperación, paso a paso.",
        "Tell us what happened. We help you organize your recovery, step by step.",
    )
    val wantHelp get() = t("Quiero ayudar", "I want to help")
    val wantHelpBody get() = t(
        "Descubre necesidades cercanas que coinciden con tus habilidades y recursos.",
        "Discover nearby needs that match your skills and resources.",
    )
    fun assistant(label: String) = t("Asistente: $label", "Assistant: $label")
    val assistantLocalLabel get() = t("Asistente local (offline)", "Local assistant (offline)")
    /** Localized label for whichever agent is active (Gemini model name stays as-is). */
    fun agentDisplayLabel(rawLabel: String, remote: Boolean) = if (remote) rawLabel else assistantLocalLabel

    // --- Legal gate ---
    val legalTitle get() = t("Antes de continuar", "Before you continue")
    val legalIntro get() = t(
        "Para usar VOLUNTIA necesitas aceptar nuestros Términos y Condiciones y la Política de Privacidad.",
        "To use VOLUNTIA you need to accept our Terms & Conditions and Privacy Policy.",
    )
    val termsTitle get() = t("Términos y Condiciones", "Terms & Conditions")
    val privacyTitle get() = t("Política de Privacidad", "Privacy Policy")
    val readTerms get() = t("Leer Términos y Condiciones", "Read Terms & Conditions")
    val readPrivacy get() = t("Leer Política de Privacidad", "Read Privacy Policy")
    val acceptCheckbox get() = t(
        "He leído y acepto los Términos y Condiciones y la Política de Privacidad.",
        "I have read and accept the Terms & Conditions and Privacy Policy.",
    )
    val acceptAndContinue get() = t("Aceptar y continuar", "Accept and continue")
    val mustAccept get() = t("Debes aceptar para continuar.", "You must accept to continue.")

    // --- Seeker home ---
    val yourRecovery get() = t("Tu recuperación", "Your recovery")
    val seekerHomeSubtitle get() = t("Estamos contigo, paso a paso.", "We're with you, step by step.")
    val needSupport get() = t("¿Necesitas apoyo?", "Need support?")
    val needSupportBody get() = t(
        "Cuéntanos qué ocurrió con tus palabras. Nosotros organizamos el resto.",
        "Tell us what happened in your own words. We'll organize the rest.",
    )
    val myCases get() = t("Mis casos", "My cases")
    val noCasesTitle get() = t("Aún no tienes casos", "You don't have any cases yet")
    val noCasesBody get() = t(
        "Cuando cuentes tu situación, aquí verás tu plan de recuperación.",
        "Once you share your situation, your recovery plan will appear here.",
    )

    // --- Intake ---
    val intakeTitle get() = t("Cuéntanos qué ocurrió", "Tell us what happened")
    val intakeBody get() = t(
        "Escribe con tus palabras. No necesitas llenar formularios largos — el asistente entenderá tu situación y te hará solo las preguntas necesarias.",
        "Write in your own words. No long forms — the assistant will understand your situation and ask only what's necessary.",
    )
    val intakePlaceholder get() = t(
        "Ej: Durante el terremoto se cayó parte del techo de mi casa y no tenemos electricidad…",
        "E.g. During the earthquake part of my roof collapsed and we have no electricity…",
    )
    val forWhomTitle get() = t("¿Para quién es la ayuda?", "Who is this help for?")
    val forMyself get() = t("Para mí", "For me")
    val forOther get() = t("Para otra persona", "For someone else")
    val relationshipLabel get() = t("¿Qué relación tienes con esa persona?", "What's your relationship to them?")
    val onBehalfNote get() = t(
        "Puedes pedir ayuda por alguien que no puede hacerlo (un familiar, vecino/a…). No pedimos sus datos personales.",
        "You can request help for someone who can't do it themselves (a relative, neighbor…). We don't ask for their personal data.",
    )
    val onBehalfBadge get() = t("En nombre de un tercero", "On behalf of someone else")
    val relationshipOptions get() = listOf("family", "neighbor", "friend", "caregiver", "other")
    fun relationshipName(key: String?): String = when (key) {
        "family" -> t("Familiar", "Family")
        "neighbor" -> t("Vecino/a", "Neighbor")
        "friend" -> t("Amigo/a", "Friend")
        "caregiver" -> t("Cuidador/a", "Caregiver")
        else -> t("Otro", "Other")
    }
    val photo get() = t("Foto", "Photo")
    val takePhoto get() = t("Tomar foto", "Take photo")
    val retakePhoto get() = t("Volver a tomar", "Retake photo")
    val photoTaken get() = t("Foto tomada", "Photo taken")
    val cameraOnlyNote get() = t(
        "La foto se toma en el momento con la cámara (no desde la galería), para verificar la situación.",
        "The photo is taken live with the camera (not from the gallery), to verify the situation.",
    )
    val audio get() = t("Audio", "Audio")
    val howManyPeople get() = t("¿Cuántas personas viven contigo?", "How many people live with you?")
    val vulnerablePeople get() = t("Hay personas vulnerables", "There are vulnerable people")
    val vulnerableSub get() = t("Niños, adultos mayores, personas enfermas", "Children, older adults, people who are ill")
    val analyzingSituation get() = t("Analizando tu situación…", "Analyzing your situation…")
    val intakePrivacy get() = t(
        "Tu nombre, teléfono y dirección exacta nunca se envían al asistente. Solo se analiza lo necesario para ayudarte.",
        "Your name, phone and exact address are never sent to the assistant. Only what's needed to help you is analyzed.",
    )

    // --- Understanding ---
    val understoodTitle get() = t("Esto es lo que entendimos", "Here's what we understood")
    val understoodSubtitle get() = t("Corrige o quita lo que no sea correcto.", "Correct or remove anything that's wrong.")
    val understoodBanner get() = t(
        "El asistente identificó estas necesidades a partir de tu relato. Tú tienes la última palabra.",
        "The assistant identified these needs from your story. You have the final say.",
    )
    val confirm get() = t("Confirmar", "Confirm")
    val confirmed get() = t("Confirmada", "Confirmed")
    val requiresProfessional get() = t("Requiere profesional", "Needs a professional")
    val createPlan get() = t("Crear mi plan de recuperación", "Create my recovery plan")
    val creatingPlan get() = t("Creando tu plan…", "Creating your plan…")
    val stillAnalyzing get() = t("Todavía analizando", "Still analyzing")
    val stillAnalyzingBody get() = t(
        "Si tarda, vuelve a tu relato y añade más detalles.",
        "If it takes long, go back and add more details.",
    )

    // --- Plan ---
    val planTitle get() = t("Tu plan de recuperación", "Your recovery plan")
    fun percentComplete(p: Int) = t("$p% completado", "$p% complete")
    val nextBestAction get() = t("Siguiente mejor acción", "Next best action")
    val findHelp get() = t("Buscar quién puede ayudar", "Find who can help")
    val searching get() = t("Buscando…", "Searching…")
    val offlineTag get() = t("modo offline", "offline mode")
    fun confidencePct(n: Int) = t("confianza $n%", "confidence $n%")
    val viewMyCase get() = t("Ver mi caso", "View my case")
    fun waitsFor(x: String) = t("Espera a: $x", "Waiting for: $x")
    fun onComplete(x: String) = t("Al completarse: $x", "When complete: $x")
    val preparingPlan get() = t("Preparando tu plan", "Preparing your plan")

    // --- Case ---
    val myCase get() = t("Mi caso", "My case")
    val viewRecoveryPass get() = t("Ver Recovery Pass", "View Recovery Pass")
    val achieved get() = t("Logrado", "Achieved")
    val pending get() = t("Pendiente", "Pending")
    val peopleHelping get() = t("Personas ayudando", "People helping")
    val loadingCase get() = t("Cargando tu caso", "Loading your case")

    // --- Recovery pass ---
    val recoveryPass get() = t("Recovery Pass", "Recovery Pass")
    val passBrand get() = "VOLUNTIA PASS"
    val qrDesc get() = t(
        "Sin datos personales. Solo el estado público de la recuperación.",
        "No personal data. Only the public recovery status.",
    )
    fun statePrefix(x: String) = t("Estado: $x", "Status: $x")
    val ngoNote get() = t(
        "Una organización puede escanear este código para descubrir necesidades que siguen pendientes.",
        "An organization can scan this code to discover needs that are still pending.",
    )

    // --- Volunteer feed ---
    val needsNearYou get() = t("Necesidades cerca de ti", "Needs near you")
    fun matchCount(n: Int) = t("$n coinciden con tus habilidades", "$n match your skills")
    fun myActiveMissions(n: Int) = t("Mis misiones activas ($n/2)", "My active missions ($n/2)")
    val continueMission get() = t("Continuar misión →", "Continue mission →")
    val recommendedForYou get() = t("Recomendadas para ti", "Recommended for you")
    val nothingNow get() = t("Nada por ahora", "Nothing right now")
    val nothingNowBody get() = t(
        "Cuando surjan necesidades compatibles con tu perfil, aparecerán aquí.",
        "When needs compatible with your profile arise, they'll show up here.",
    )
    val blocked get() = t("Bloqueada", "Blocked")
    val compatible get() = t("Compatible", "Compatible")

    // --- Need detail ---
    val needLabel get() = t("Necesidad", "Need")
    val whyShown get() = t("Por qué te la mostramos", "Why we're showing it to you")
    val needPrivacyNote get() = t(
        "No compartimos datos personales de la persona afectada. Solo lo necesario para coordinar la ayuda.",
        "We don't share the affected person's personal data. Only what's needed to coordinate help.",
    )
    val iWantToHelp get() = t("Quiero ayudar", "I want to help")
    val notAvailableForYou get() = t("No disponible para ti", "Not available for you")

    // --- Mission execution ---
    val missionLabel get() = t("Misión", "Mission")
    val start get() = t("Empezar", "Start")
    val registerToClose get() = t(
        "Registra tu trabajo y una evidencia para cerrar la misión.",
        "Log your work and an evidence item to close the mission.",
    )
    val registerWork get() = t("Registrar ejecución", "Log your work")
    val hoursLabel get() = t("Horas", "Hours")
    val peopleLabel get() = t("Personas", "People")
    val noteEvidence get() = t("Nota / evidencia", "Note / evidence")
    val attachPhotoEvidence get() = t("Adjuntar foto de evidencia", "Attach photo evidence")
    val photoAttachedLabel get() = t("Foto adjunta — cambiar", "Photo attached — change")
    val completeMission get() = t("Completar misión", "Complete mission")
    val closing get() = t("Cerrando…", "Closing…")
    val missionCompleted get() = t("¡Misión completada!", "Mission complete!")
    fun youRegistered(hours: String, people: Int) = t(
        "Registraste $hours y ayudaste a $people persona(s).",
        "You logged $hours and helped $people person(s).",
    )
    fun estimatedValueLine(cop: String) = t(
        "Valor estimado del tiempo donado: $cop",
        "Estimated value of donated time: $cop",
    )
    val badgesUnlocked get() = t("Insignias desbloqueadas", "Badges unlocked")
    val seeMyImpact get() = t("Ver mi impacto", "See my impact")

    // --- Profile ---
    val myImpact get() = t("Mi impacto", "My impact")
    val noImpactTitle get() = t("Aún sin impacto", "No impact yet")
    val noImpactBody get() = t(
        "Cuando completes misiones, aquí verás tu huella.",
        "When you complete missions, you'll see your footprint here.",
    )
    val verified get() = t("Verificado", "Verified")
    val hoursDonated get() = t("Horas donadas", "Hours donated")
    val peopleImpacted get() = t("Personas impactadas", "People impacted")
    val estimatedTimeValue get() = t("Valor estimado del tiempo donado", "Estimated value of donated time")
    val interventions get() = t("Intervenciones", "Interventions")
    val reliability get() = t("Confiabilidad", "Reliability")
    val outOf100 get() = t(" / 100", " / 100")
    fun repuStats(completed: Int, cancellations: Int, minutes: Int) = t(
        "$completed completadas · $cancellations cancelaciones · responde en ~$minutes min",
        "$completed completed · $cancellations cancellations · responds in ~$minutes min",
    )
    val badges get() = t("Insignias", "Badges")
    val closeToUnlock get() = t("Cerca de desbloquear", "Close to unlocking")

    fun badgeTitle(key: String): String = when (key) {
        "first_mission" -> t("Primera misión", "First mission")
        "verified_professional" -> t("Profesional verificado", "Verified professional")
        "collaborator" -> t("Colaborador", "Collaborator")
        "volunteer" -> t("Voluntario", "Volunteer")
        "philanthropist" -> t("Filántropo", "Philanthropist")
        "ambassador" -> t("Embajador", "Ambassador")
        "constancy" -> t("Constancia", "Consistency")
        "hours_10" -> t("10 horas donadas", "10 hours donated")
        "hours_50" -> t("50 horas donadas", "50 hours donated")
        "hours_100" -> t("100 horas donadas", "100 hours donated")
        "people_10" -> t("10 personas impactadas", "10 people impacted")
        "people_50" -> t("50 personas impactadas", "50 people impacted")
        else -> key
    }

    fun badgeDescription(key: String): String = when (key) {
        "first_mission" -> t("Completaste tu primera intervención", "You completed your first intervention")
        "verified_professional" -> t("Tu profesión fue verificada", "Your profession was verified")
        "collaborator" -> t("Aportaste tu trabajo a la comunidad", "You contributed your work to the community")
        "volunteer" -> t("5 intervenciones completadas", "5 interventions completed")
        "philanthropist" -> t("Tu tiempo generó gran impacto", "Your time made a great impact")
        "ambassador" -> t("15 intervenciones completadas", "15 interventions completed")
        "constancy" -> t("10 intervenciones completadas", "10 interventions completed")
        else -> badgeTitle(key)
    }
    val shareMyImpact get() = t("Compartir mi impacto", "Share my impact")
    fun shareText(hours: String, people: Int, cop: String, url: String) = t(
        "En VOLUNTIA doné $hours y ayudé a $people personas a recuperarse. Valor estimado del tiempo donado: $cop. Perfil público: $url",
        "On VOLUNTIA I donated $hours and helped $people people recover. Estimated value of donated time: $cop. Public profile: $url",
    )
    val shareChooser get() = t("Compartir mi impacto", "Share my impact")
    val shareTagline get() = t("Juntos hacemos más", "Together we do more")
    fun shareCaption(hours: String, people: Int) = t(
        "Llevo $hours ayudando a $people personas a recuperarse tras un desastre en VOLUNTIA. Juntos hacemos más.",
        "I've spent $hours helping $people people recover after a disaster on VOLUNTIA. Together we do more.",
    )

    // --- Settings ---
    val settings get() = t("Ajustes", "Settings")
    val availableToggle get() = t("Estoy disponible", "I'm available")
    val availableSub get() = t(
        "Recibe recomendaciones cuando estás activo/a",
        "Get recommendations when you're active",
    )
    val autoAssign get() = t("Asignación automática", "Automatic assignment")
    val autoAssignSub get() = t(
        "Te notificamos coincidencias, pero siempre decides tú: nada se asigna sin tu aceptación.",
        "We notify you of matches, but you always decide: nothing is assigned without your acceptance.",
    )
    val connAndSync get() = t("Conexión y sincronización", "Connection & sync")
    val onlineSync get() = t("En línea · sincroniza con el servidor", "Online · syncing with the server")
    val offlineMesh get() = t("Sin conexión · usando malla local", "Offline · using local mesh")
    fun queuedRadio(n: Int, radio: String) = t("En cola: $n · Radio Nearby: $radio", "Queued: $n · Nearby radio: $radio")
    fun lastRound(up: Int, fwd: Int, rec: Int, dup: Int, exp: Int) = t(
        "Última ronda → subidos $up · reenviados $fwd · recibidos $rec · duplicados $dup · expirados $exp",
        "Last round → uploaded $up · forwarded $fwd · received $rec · duplicates $dup · expired $exp",
    )
    val syncNow get() = t("Sincronizar ahora", "Sync now")
    val meshDemo get() = t("Demostración de malla (store-and-forward)", "Mesh demo (store-and-forward)")
    val meshDemoSub get() = t(
        "Simula un dispositivo cercano. Si ese dispositivo tiene internet, transporta y sincroniza tu cola.",
        "Simulates a nearby device. If that device has internet, it carries and syncs your queue.",
    )
    val peerHasInternet get() = t("El dispositivo cercano tiene internet", "The nearby device has internet")
    val simulateIncoming get() = t("Simular llegada de un caso vecino", "Simulate an incoming neighbor case")
    val aiAssistant get() = t("Asistente de IA", "AI assistant")
    fun aiAssistantMode(label: String, remote: Boolean) =
        label + (if (remote) t(" · en la nube", " · in the cloud") else t(" · local, offline", " · local, offline"))
    val aiPrivacyNote get() = t(
        "Los datos personales nunca se envían al asistente. Cada recomendación es trazable y revisable por humanos.",
        "Personal data is never sent to the assistant. Every recommendation is traceable and reviewable by humans.",
    )
    val changeRole get() = t("Cambiar de rol", "Change role")
    val preferences get() = t("Preferencias", "Preferences")
    val language get() = t("Idioma", "Language")
    val spanish get() = t("Español", "Spanish")
    val english get() = t("Inglés", "English")
    val theme get() = t("Tema", "Theme")
    val themeSystem get() = t("Sistema", "System")
    val themeLight get() = t("Claro", "Light")
    val themeDark get() = t("Oscuro", "Dark")
    val legalSection get() = t("Legal", "Legal")
    val account get() = t("Cuenta", "Account")
    val profilePhoto get() = t("Foto de perfil", "Profile photo")
    val changePhoto get() = t("Cambiar foto", "Change photo")
    val removePhoto get() = t("Quitar", "Remove")

    // --- Verification / registration ---
    val verifTitle get() = t("Verificación profesional", "Professional verification")
    val verifBody get() = t(
        "Si eres profesional en un área regulada, acredita tu profesión. Los colaboradores no necesitan tarjeta profesional.",
        "If you're a professional in a regulated field, verify your profession. Collaborators don't need a professional license.",
    )
    val iAmProfessional get() = t("Soy profesional", "I'm a professional")
    val iAmCollaborator get() = t("Soy colaborador/a", "I'm a collaborator")
    val profession get() = t("Profesión", "Profession")
    val credentialType get() = t("Tipo de credencial", "Credential type")
    val credentialTypeHint get() = t("Tarjeta profesional, licencia, certificación…", "Professional card, license, certification…")
    val credentialRef get() = t("Número o referencia", "Number or reference")
    val submitVerification get() = t("Enviar para verificación", "Submit for verification")
    val verifPendingMsg get() = t(
        "Verificación enviada. Queda pendiente de revisión.",
        "Verification submitted. It's now pending review.",
    )
    val collaboratorNoCredential get() = t(
        "Como colaborador/a no necesitas acreditar una profesión. ¡Gracias por sumarte!",
        "As a collaborator you don't need to verify a profession. Thanks for joining!",
    )

    // --- Offer resources ---
    val offerResources get() = t("Ofrecer recursos", "Offer resources")
    val offerResourcesBody get() = t(
        "¿Te sobran materiales o puedes aportar algo? Regístralo para que otros puedan encontrarlo.",
        "Have spare materials or something to contribute? Register it so others can find it.",
    )
    val resourceTitle get() = t("Qué ofreces", "What you're offering")
    val resourceTitleHint get() = t("Ej: Baldosa cerámica", "E.g. Ceramic tile")
    val categoryLabel get() = t("Categoría", "Category")
    val quantity get() = t("Cantidad", "Quantity")
    val unit get() = t("Unidad", "Unit")
    val unitHint get() = t("m², m, unid, bulto…", "m², m, units, bags…")
    val addResource get() = t("Publicar recurso", "Publish resource")
    val resourceAdded get() = t("¡Recurso publicado! Gracias por aportar.", "Resource published! Thanks for contributing.")

    // --- Legal content ---
    val termsBody get() = t(
        """
        Última actualización: 2026.

        1. Qué es VOLUNTIA
        VOLUNTIA es una plataforma de recuperación post-desastre que conecta a personas afectadas con voluntarios, profesionales y recursos. No es un servicio de emergencias. Ante peligro inmediato, contacta a las autoridades locales.

        2. Uso responsable
        Te comprometes a proporcionar información veraz sobre tu situación o tus capacidades, y a tratar a las demás personas con respeto y dignidad.

        3. Voluntarios y profesionales
        Los profesionales de disciplinas reguladas (arquitectura, medicina, derecho, electricidad, etc.) deben acreditar su profesión antes de ser recomendados para trabajos que la requieran. VOLUNTIA facilita la coordinación, pero no sustituye el juicio profesional ni certifica resultados.

        4. Recomendaciones e IA
        El asistente de IA ayuda a comprender y estructurar los casos. Sus salidas son recomendaciones con un nivel de confianza, nunca certezas, y pueden requerir revisión humana. No dependas de ellas para decisiones críticas de seguridad o salud.

        5. Sin garantías
        VOLUNTIA se ofrece "tal cual". No garantizamos que una necesidad será atendida ni la idoneidad de un voluntario o recurso.

        6. Responsabilidad
        En la medida permitida por la ley, VOLUNTIA no será responsable por daños derivados del uso de la plataforma o de la interacción entre usuarios.

        Al continuar, aceptas estos Términos.
        """.trimIndent(),
        """
        Last updated: 2026.

        1. What VOLUNTIA is
        VOLUNTIA is a post-disaster recovery platform that connects affected people with volunteers, professionals and resources. It is not an emergency service. In case of immediate danger, contact your local authorities.

        2. Responsible use
        You agree to provide truthful information about your situation or your capabilities, and to treat others with respect and dignity.

        3. Volunteers and professionals
        Professionals in regulated fields (architecture, medicine, law, electrical work, etc.) must verify their profession before being recommended for work that requires it. VOLUNTIA facilitates coordination but does not replace professional judgment nor certify outcomes.

        4. Recommendations and AI
        The AI assistant helps to understand and structure cases. Its outputs are recommendations with a confidence level, never certainties, and may require human review. Do not rely on them for critical safety or health decisions.

        5. No warranties
        VOLUNTIA is provided "as is". We do not guarantee that a need will be met, nor the suitability of a volunteer or resource.

        6. Liability
        To the extent permitted by law, VOLUNTIA is not liable for damages arising from use of the platform or interactions between users.

        By continuing, you accept these Terms.
        """.trimIndent(),
    )

    val privacyBody get() = t(
        """
        Última actualización: 2026.

        1. Minimización de datos
        Recopilamos lo mínimo necesario para ayudarte. Tu nombre, teléfono y dirección exacta se guardan solo en tu dispositivo y NUNCA se envían al asistente de IA.

        2. Qué ve el asistente de IA
        El asistente trabaja con un código de caso (p. ej. VOL-184), una localidad aproximada y una descripción saneada de la situación. Se redactan teléfonos, correos e identificaciones antes de cualquier análisis.

        3. Qué se propaga sin conexión
        En modo offline, solo se comparte metadata mínima y no identificable (código de caso, categoría, prioridad, localidad aproximada) para que organizaciones cercanas puedan descubrir necesidades. Nunca fotos, documentos ni datos personales.

        4. Qué ven los voluntarios
        Los voluntarios ven la necesidad, su localidad aproximada y por qué coincide con su perfil. No ven datos personales de la persona afectada.

        5. Auditoría
        Las acciones sensibles se registran (quién, qué, cuándo) sin datos personales, para transparencia y seguridad.

        6. Tus decisiones
        La validación del impacto es opcional. Puedes cambiar idioma, tema y disponibilidad en cualquier momento.

        Al continuar, aceptas esta Política de Privacidad.
        """.trimIndent(),
        """
        Last updated: 2026.

        1. Data minimization
        We collect the minimum needed to help you. Your name, phone and exact address are stored only on your device and are NEVER sent to the AI assistant.

        2. What the AI assistant sees
        The assistant works with a case code (e.g. VOL-184), an approximate locality and a sanitized description of the situation. Phone numbers, emails and IDs are redacted before any analysis.

        3. What is propagated offline
        In offline mode, only minimal, non-identifying metadata is shared (case code, category, priority, approximate locality) so nearby organizations can discover needs. Never photos, documents or personal data.

        4. What volunteers see
        Volunteers see the need, its approximate locality and why it matches their profile. They do not see the affected person's personal data.

        5. Auditing
        Sensitive actions are logged (who, what, when) without personal data, for transparency and safety.

        6. Your choices
        Impact validation is optional. You can change language, theme and availability at any time.

        By continuing, you accept this Privacy Policy.
        """.trimIndent(),
    )

    // --- Enum localizers ---
    fun category(c: NeedCategory): String = when (c) {
        NeedCategory.STRUCTURAL -> t("Evaluación estructural", "Structural assessment")
        NeedCategory.ROOFING -> t("Reparación de techo", "Roof repair")
        NeedCategory.ELECTRICAL -> t("Electricidad", "Electricity")
        NeedCategory.WATER -> t("Agua y saneamiento", "Water & sanitation")
        NeedCategory.SHELTER -> t("Alojamiento", "Shelter")
        NeedCategory.MEDICAL -> t("Atención médica", "Medical care")
        NeedCategory.MENTAL_HEALTH -> t("Apoyo psicológico", "Psychological support")
        NeedCategory.LEGAL -> t("Apoyo legal", "Legal support")
        NeedCategory.FOOD -> t("Alimentos", "Food")
        NeedCategory.MATERIALS -> t("Materiales", "Materials")
        NeedCategory.LOGISTICS -> t("Logística y transporte", "Logistics & transport")
        NeedCategory.CLEANUP -> t("Limpieza y remoción", "Cleanup & removal")
        NeedCategory.OTHER -> t("Otro", "Other")
    }

    fun priority(p: Priority): String = when (p) {
        Priority.CRITICAL -> t("Crítica", "Critical")
        Priority.HIGH -> t("Alta", "High")
        Priority.MEDIUM -> t("Media", "Medium")
        Priority.LOW -> t("Baja", "Low")
    }

    fun caseStatus(s: CaseStatus): String = when (s) {
        CaseStatus.DRAFT -> t("Borrador", "Draft")
        CaseStatus.ANALYZING -> t("Analizando", "Analyzing")
        CaseStatus.ACTIVE -> t("En recuperación", "In recovery")
        CaseStatus.PARTIALLY_RESOLVED -> t("Recuperación parcial", "Partial recovery")
        CaseStatus.RESOLVED -> t("Recuperado", "Recovered")
        CaseStatus.ARCHIVED -> t("Archivado", "Archived")
    }

    fun actionStatus(s: ActionStatus): String = when (s) {
        ActionStatus.BLOCKED -> t("Bloqueada", "Blocked")
        ActionStatus.READY -> t("Lista", "Ready")
        ActionStatus.IN_PROGRESS -> t("En progreso", "In progress")
        ActionStatus.DONE -> t("Completada", "Completed")
    }

    fun missionStatus(s: MissionStatus): String = when (s) {
        MissionStatus.RECOMMENDED -> t("Recomendada", "Recommended")
        MissionStatus.OFFERED -> t("Ofrecida", "Offered")
        MissionStatus.ACCEPTED -> t("Aceptada", "Accepted")
        MissionStatus.IN_PROGRESS -> t("En progreso", "In progress")
        MissionStatus.EVIDENCE_SUBMITTED -> t("Evidencia enviada", "Evidence submitted")
        MissionStatus.COMPLETED -> t("Completada", "Completed")
        MissionStatus.VALIDATED -> t("Validada", "Validated")
        MissionStatus.DECLINED -> t("Rechazada", "Declined")
        MissionStatus.CANCELLED -> t("Cancelada", "Cancelled")
    }

    companion object {
        fun of(lang: AppLanguage) = Strings(lang)
    }
}

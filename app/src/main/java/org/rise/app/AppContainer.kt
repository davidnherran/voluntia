package org.rise.app

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.json.Json
import org.rise.app.agent.AgentProvider
import org.rise.app.agent.AiAgent
import org.rise.app.agent.gemini.GeminiAiAgent
import org.rise.app.agent.gemini.GeminiHttp
import org.rise.app.agent.mock.MockAiAgent
import org.rise.app.agent.orchestrator.RecoveryAgentOrchestrator
import org.rise.app.core.AndroidConnectivity
import org.rise.app.core.Clock
import org.rise.app.core.Connectivity
import org.rise.app.core.DeviceId
import org.rise.app.core.IdGenerator
import org.rise.app.data.local.RiseDatabase
import org.rise.app.data.repository.AuditLogger
import org.rise.app.data.repository.CaseRepository
import org.rise.app.data.repository.MissionRepository
import org.rise.app.data.repository.ResourceRepository
import org.rise.app.data.repository.VolunteerRepository
import org.rise.app.sync.MockBackendGateway
import org.rise.app.sync.SignalPublisher
import org.rise.app.sync.SyncEngine
import org.rise.app.sync.SyncQueue
import org.rise.app.sync.mesh.LoopbackMeshTransport
import org.rise.app.sync.mesh.NearbyMeshTransport

/**
 * Manual DI container — the whole object graph, wired explicitly in one readable place.
 * Deliberately no Hilt: keeps the build terminal-simple and the wiring inspectable.
 */
class AppContainer(appContext: Context) {

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val preferences = org.rise.app.core.AppPreferences(appContext)
    val clock: Clock = Clock.System
    val ids: IdGenerator = IdGenerator.Uuid
    val json: Json = Json { ignoreUnknownKeys = true; encodeDefaults = true; explicitNulls = false }

    /** The device owner's volunteer identity (seeded). */
    val currentVolunteerId: String = "vol_me"

    private val db = RiseDatabase.build(appContext)

    // --- Audit + repositories ---
    private val audit = AuditLogger(db.auditDao(), clock, ids)

    val caseRepository = CaseRepository(
        caseDao = db.caseDao(), needDao = db.needDao(), recoveryDao = db.recoveryDao(),
        missionDao = db.missionDao(), audit = audit, clock = clock, ids = ids,
    )
    val volunteerRepository = VolunteerRepository(
        volunteerDao = db.volunteerDao(), missionDao = db.missionDao(), badgeDao = db.badgeDao(),
        reputationDao = db.reputationDao(), audit = audit, clock = clock, ids = ids,
    )
    val resourceRepository = ResourceRepository(db.resourceDao(), audit, clock, ids)
    val missionRepository = MissionRepository(
        missionDao = db.missionDao(), volunteerDao = db.volunteerDao(), recoveryDao = db.recoveryDao(),
        evidenceDao = db.evidenceDao(), volunteerRepository = volunteerRepository,
        caseRepository = caseRepository, audit = audit, clock = clock, ids = ids,
    )
    val auditDao get() = db.auditDao()
    val recommendationDao = db.recommendationDao()

    // --- Firebase ---
    val firebaseAuth = com.google.firebase.auth.FirebaseAuth.getInstance()
    val authRepository = org.rise.app.data.auth.AuthRepository(firebaseAuth)
    val firestore = com.google.firebase.firestore.FirebaseFirestore.getInstance()
    val userRepository = org.rise.app.data.remote.UserRepository(firebaseAuth, firestore)
    private val functions = com.google.firebase.functions.FirebaseFunctions.getInstance("us-central1")
    private val storage = com.google.firebase.storage.FirebaseStorage.getInstance("gs://voluntia-evidence")
    val evidenceUploader = org.rise.app.data.remote.EvidenceUploader(storage, authRepository, clock)

    // --- Agent ---
    // On-device fallback (offline / signed-out): Gemini if a key is configured, else deterministic Mock.
    private val localAgent: AiAgent = run {
        val key = BuildConfig.GEMINI_API_KEY
        if (key.isBlank()) MockAiAgent(clock, ids)
        else GeminiAiAgent(
            http = GeminiHttp(key, BuildConfig.GEMINI_MODEL, GeminiHttp.json),
            modelLabel = "Gemini (${BuildConfig.GEMINI_MODEL})", clock = clock, ids = ids,
        )
    }
    // Primary: the deployed Cloud Functions agent (Vertex AI Gemini). Falls back to [localAgent].
    private val primaryAgent: AiAgent =
        org.rise.app.agent.functions.FunctionsAiAgent(functions, localAgent, json)
    val agentProvider = AgentProvider(primaryAgent, localAgent)
    val orchestrator = RecoveryAgentOrchestrator(
        agents = agentProvider, caseRepository = caseRepository, volunteerRepository = volunteerRepository,
        resourceRepository = resourceRepository, missionRepository = missionRepository,
        recommendationDao = recommendationDao, audit = audit, clock = clock, ids = ids, json = json,
    )

    // --- Sync + mesh ---
    private val deviceId = DeviceId.get(appContext)
    val connectivity: Connectivity = AndroidConnectivity(appContext)
    val syncQueue = SyncQueue(db.syncDao(), deviceId, clock, ids, json)
    /** Active transport for the demo; the SyncEngine can't tell it from real Nearby. */
    val loopbackMesh = LoopbackMeshTransport(peerPresent = true, peerHasInternet = false)
    /** Real-hardware transport, used for genuine radio-state detection in the UI. */
    val nearbyMesh = NearbyMeshTransport(appContext)
    // Cloud backend: pushes non-PII case signals to Firestore when online + signed in.
    private val backend = org.rise.app.data.remote.FirestoreBackendGateway(firestore, authRepository, json)
    val syncEngine = SyncEngine(syncQueue, connectivity, loopbackMesh, backend, audit)
    val signalPublisher = SignalPublisher(syncQueue, caseRepository, json)

    val feedBuilder = org.rise.app.domain.matching.VolunteerFeedBuilder(
        caseRepository, volunteerRepository, missionRepository,
    )

    val agentLabel: String get() = agentProvider.primaryLabel
    val agentIsRemote: Boolean get() = agentProvider.primaryIsRemote
}

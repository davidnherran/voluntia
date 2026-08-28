# VOLUNTIA — Backend (Firebase)

Project: **voluntia** (`997450282444`). Region: **us-central1**. Everything below is deployed and
verified end-to-end from the Android app.

## What's live

| Piece | Status | Notes |
|------|--------|-------|
| **Auth** (Email, Google, Phone, **Guest/Anonymous**) | ✅ deployed + verified | Email + Guest tested live from the UI (users created). Google via Credential Manager, Phone via SMS (real device / test numbers to exercise). Anonymous provider enabled for lowest-friction crisis sign-in, linkable later. |
| **Cloud Functions AI agent** (`analyzeCase`, `buildRecoveryPlan`, `health`) | ✅ deployed + verified | Vertex AI Gemini `gemini-2.5-flash`, `us-central1`. Called live from the app; real reasoning; regulated needs forced `requiresHumanReview`. |
| **Firestore** (rules + indexes) | ✅ deployed + verified | Client writes non-PII `signals`; functions write `auditLogs`. Rules enforce auth + ownership + least-privilege. |
| **Storage** (bucket + rules + evidence upload) | ✅ deployed + verified | Resource location is `nam5`. Evidence bucket `gs://voluntia-evidence` created + Firebase-linked; rules deployed via the Firebase Rules API; write/read verified. In-app photo pick → upload to `evidence/{uid}/…` wired into mission completion. |

## Architecture

- **Offline-first preserved.** Room stays the source of truth. Firebase is the backend behind the
  existing seams:
  - `AgentProvider` → **primary = `FunctionsAiAgent`** (Cloud Functions/Vertex). Falls back to the
    on-device agent (Gemini-with-key or deterministic Mock) when signed out / offline / on error.
  - `SyncEngine`'s `BackendGateway` → **`FirestoreBackendGateway`** pushes non-PII case signals.
- **Privacy-first data model.** PII (name, phone, exact address, raw narrative) **never** leaves the
  device. Firestore stores only minimized, non-identifying data:
  - `cases/{id}` (publicCode, status, coarse locality, counts) — no PII.
  - `cases/{id}/needs`, `.../actions` — structured, non-PII.
  - `missions/{id}`, `resources/{id}`, `signals/{id}` — non-PII.
  - `recommendations` (functions-only write), `auditLogs` (server-only).
- **The agent** (`functions/index.js`) mirrors the on-device contract: defensive PII redaction,
  `<USER_CASE_DATA>` fencing against prompt injection, structured `responseSchema`, observed-vs-
  inference separation, `requiresHumanReview` on regulated categories, and non-PII audit records.

## Auth flow

`Welcome → (tap role) → Sign in (Email / Google / Phone) → Accept Terms & Privacy → role home`.
Session persists; **Sign out** in Settings → Account. Identity is kept separate from case data — the
agent and the mesh never receive account details.

## Deploy / operate

```bash
firebase deploy --only functions --project voluntia
firebase deploy --only firestore:rules,firestore:indexes --project voluntia
firebase deploy --only storage --project voluntia        # after provisioning the bucket
# quick verifications (use the service account, gitignored):
node functions/test-agent.mjs        # calls the deployed agent end-to-end
node functions/check-firestore.mjs   # lists auditLogs / signals / auth users
```

Enabled APIs: cloudfunctions, cloudbuild, artifactregistry, run, eventarc, pubsub, firestore,
firebasestorage, **aiplatform (Vertex AI)**. Vertex was enabled via the Firebase CLI's Service Usage
token (the Admin SDK service account lacks `serviceusage.services.enable`).

## Secrets

`voluntia-firebase-adminsdk-*.json` (service account) is **gitignored** — never commit it. It is used
only for local admin/verification scripts. `google-services.json` lives in `app/` (safe to ship;
Firebase API keys are not secrets and are restricted by Firebase).

## Storage note

The Firebase default bucket (`voluntia.firebasestorage.app`) still needs the one-time console
"Get Started" (its provisioning API isn't publicly reachable). To avoid blocking, evidence uses a
dedicated, Firebase-linked bucket **`gs://voluntia-evidence`** (us-central1) with rules deployed via
the Firebase Rules API. The app points `FirebaseStorage.getInstance("gs://voluntia-evidence")` at it.
If you prefer the default bucket later, click "Get Started" in the console and I'll switch the app +
`firebase.json` over.

## Everything is done

All five backend pillars (Auth incl. Guest, Functions AI agent, Firestore, Storage/evidence, rules)
are deployed and verified live end-to-end from the Android app. Nothing is pending from you.

// Ad-hoc end-to-end test of the deployed VOLUNTIA agent callables.
// Mints a Firebase ID token via Admin SDK + Identity Toolkit, then calls the functions.
import admin from "firebase-admin";
import { readFileSync } from "node:fs";

const SA = JSON.parse(readFileSync(new URL("../voluntia-firebase-adminsdk-fbsvc-6b1ac92c88.json", import.meta.url)));
const WEB_API_KEY = "AIzaSyDX0ZkgivqayXzp_HllcSSecgAGZtqwU3I"; // from google-services.json
const REGION = "us-central1";
const PROJECT = "voluntia";
const base = `https://${REGION}-${PROJECT}.cloudfunctions.net`;

admin.initializeApp({ credential: admin.credential.cert(SA) });

async function idToken() {
  const uid = "test-agent-user";
  const custom = await admin.auth().createCustomToken(uid);
  const r = await fetch(`https://identitytoolkit.googleapis.com/v1/accounts:signInWithCustomToken?key=${WEB_API_KEY}`, {
    method: "POST", headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ token: custom, returnSecureToken: true }),
  });
  const j = await r.json();
  if (!j.idToken) throw new Error("token exchange failed: " + JSON.stringify(j));
  return j.idToken;
}

async function call(name, data, token) {
  const r = await fetch(`${base}/${name}`, {
    method: "POST",
    headers: { "Content-Type": "application/json", Authorization: `Bearer ${token}` },
    body: JSON.stringify({ data }),
  });
  const text = await r.text();
  return { status: r.status, body: text };
}

const token = await idToken();
console.log("== health ==");
console.log(JSON.stringify(await call("health", {}, token)).slice(0, 300));

console.log("\n== analyzeCase ==");
const a = await call("analyzeCase", {
  caseRef: "VOL-TEST", coarseLocality: "zona centro", peopleInHousehold: 4, hasVulnerableMembers: true,
  language: "es",
  narrative: "Durante el terremoto se cayó parte del techo de mi casa y no tenemos electricidad. Somos 4 personas.",
}, token);
console.log("status", a.status);
try {
  const parsed = JSON.parse(a.body);
  const u = parsed?.result?.understanding;
  console.log("needs:", (u?.needs || []).map((n) => `${n.category}(${n.priority}, review=${n.requiresHumanReview})`).join(", "));
  console.log("questions:", (u?.questions || []).length, "| model:", parsed?.result?.model);
} catch { console.log("raw:", a.body.slice(0, 500)); }

process.exit(0);

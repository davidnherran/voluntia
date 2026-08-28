import admin from "firebase-admin";
import { readFileSync } from "node:fs";
const SA = JSON.parse(readFileSync(new URL("../voluntia-firebase-adminsdk-fbsvc-6b1ac92c88.json", import.meta.url)));
admin.initializeApp({ credential: admin.credential.cert(SA) });
const db = admin.firestore();

const audit = await db.collection("auditLogs").orderBy("at", "desc").limit(5).get();
console.log("auditLogs (recent):", audit.size);
audit.forEach((d) => { const x = d.data(); console.log("  -", x.action, "| caseRef:", x.caseRef, "| meta:", JSON.stringify(x.meta)); });

const signals = await db.collection("signals").limit(5).get();
console.log("signals:", signals.size);
signals.forEach((d) => { const x = d.data(); console.log("  -", x.caseRef, x.topCategory, x.signalPriority, x.approxLocality); });

let userCount = 0;
const list = await admin.auth().listUsers(10);
list.users.forEach((u) => { userCount++; console.log("  user:", u.uid, "|", u.email || u.phoneNumber || "(anon)", "| providers:", u.providerData.map((p)=>p.providerId).join(",")); });
console.log("auth users (up to 10):", userCount);
process.exit(0);

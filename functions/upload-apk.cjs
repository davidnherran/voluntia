// Uploads the debug APK to Firebase Storage and prints a shareable download link.
// Run: node functions/upload-apk.cjs
const admin = require('firebase-admin');
const path = require('path');

const ROOT = path.resolve(__dirname, '..');
const sa = require(path.join(ROOT, 'voluntia-firebase-adminsdk-fbsvc-6b1ac92c88.json'));
const APK = path.join(ROOT, 'app/build/outputs/apk/debug/app-debug.apk');

admin.initializeApp({ credential: admin.credential.cert(sa), storageBucket: 'voluntia-evidence' });
const bucket = admin.storage().bucket();

(async () => {
  const stamp = new Date().toISOString().slice(0, 16).replace(/[:T]/g, '');
  const dest = `downloads/voluntia-${stamp}.apk`;
  await bucket.upload(APK, {
    destination: dest,
    metadata: { contentType: 'application/vnd.android.package-archive' },
  });
  const file = bucket.file(dest);
  try {
    await file.makePublic();
    console.log('PUBLIC_URL=https://storage.googleapis.com/voluntia-evidence/' + dest);
  } catch (e) {
    const [url] = await file.getSignedUrl({
      action: 'read',
      expires: Date.now() + 7 * 24 * 3600 * 1000, // 7 days (V4 max)
    });
    console.log('SIGNED_URL=' + url);
  }
  process.exit(0);
})().catch((e) => {
  console.error('ERR ' + e.message);
  process.exit(1);
});

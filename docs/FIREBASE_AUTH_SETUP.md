# Firebase Auth + Google Sign-In Setup (5 Minutes)

Shivar uses **Firebase Authentication** + **Android Credential Manager** (`GetSignInWithGoogleOption`) as a required login gate.

The app compiles cleanly even before `google-services.json` is added — the login screen displays a clear setup notice until you complete the steps below.

---

## 1. Create / Open Your Firebase Project

1. Go to [https://console.firebase.google.com/](https://console.firebase.google.com/).
2. Create a project (e.g., `shivar-krishimitra`) or select your existing project.

## 2. Enable Google Sign-In

1. Open **Authentication → Sign-in method**.
2. Click **Google**, toggle **Enable**, set your support email, and click **Save**.

## 3. Register the Android App & SHA Fingerprints

1. Go to **Project Settings → General → Your apps → Add app → Android**.
2. **Android package name:** `com.shivar.krishimitra`
3. **App nickname:** `Shivar (KrishiMitra)`
4. Add your **Debug SHA-1 / SHA-256** (from this machine):
   - **SHA-1:** `BD:E9:C4:FD:C2:0A:B1:7A:C4:4D:01:91:D1:58:21:76:78:88:E9:8C`
   - **SHA-256:** `6C:8A:C5:BF:E2:62:3A:76:B0:32:CB:13:76:18:B3:DB:04:D0:06:87:FD:10:7B:ED:33:DA:FF:F2:5A:EC:09:81`
5. When you generate your permanent release keystore (`shivar-release.jks`), also add its SHA-1 and SHA-256 here:
   ```bash
   keytool -list -v -keystore shivar-release.jks -alias shivar
   ```

## 4. Download & Place `google-services.json`

1. Download **`google-services.json`** from Firebase Console (**Project Settings → General → Your apps**).
2. Place it at:
   ```text
   android/app/google-services.json
   ```
   *(Already gitignored — never commit it to Git.)*
3. Rebuild and run:
   ```bash
   cd android
   ./gradlew :app:assembleDebug
   ```
   Gradle automatically activates the `com.google.gms.google-services` plugin and generates `default_web_client_id` for Credential Manager.

## 5. GitHub Actions Release APK Secret

Encode `google-services.json` and save it as a GitHub Repository Secret named **`GOOGLE_SERVICES_JSON_BASE64`**:

```bash
base64 -i android/app/google-services.json | tr -d '\n' | pbcopy
```

`.github/workflows/release-apk.yml` automatically decodes it during tagged release builds.

# Nursing Store (Phase 1 – Read-Only Prototype)

Android hospital store inventory prototype built with Kotlin, Jetpack Compose, Material 3, and Room, featuring a modular `OracleService` boundary (`MockOracleService` in Phase 1).

## CI/CD Pipeline (`.github/workflows/build.yml`)

Every push to `main`, pull request targeting `main`, `v*` tag, or manual **Run workflow** dispatch runs:
1. **`test`**: Verifies no production Oracle host or `Authorization:` / `Bearer` literals appear in `app/src`, then runs `./gradlew :app:lintDebug :app:testDebugUnitTest`.
2. **`secret-scan`**: Runs Gitleaks across git history to block committed credentials or tokens.
3. **`build-debug`**: Builds the debug APK and uploads `nursing-store-debug-apk` (14-day retention).
4. **`build-release`**: Runs on manual dispatch or `v*` tags. Builds a signed release `.aab` and `.apk` if all four signing secrets exist; otherwise skips cleanly without failing.

## Creating an Android Release Keystore

Run this command on your local machine (requires JDK `keytool`). Keep the resulting `.jks` file outside git and never commit it:

```bash
keytool -genkeypair -v \
  -keystore nursing-store-upload.jks \
  -alias upload \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000
```

> **Note:** Use `-alias upload` because `app/build.gradle.kts` configures `signingConfigs.release` with `keyAlias = "upload"`.

Convert the keystore to a single-line Base64 string for GitHub Secrets:

```bash
# macOS / Linux
base64 -w 0 nursing-store-upload.jks   # Linux
base64 -i nursing-store-upload.jks | tr -d '\n'  # macOS
```

## Required GitHub Secrets (for Release Builds)

Add these in your GitHub repository under **Settings → Secrets and variables → Actions → New repository secret**:

| Secret name | Value |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | Single-line Base64 output of `nursing-store-upload.jks` |
| `ANDROID_KEYSTORE_PASSWORD` | Keystore password you entered in `keytool` |
| `ANDROID_KEY_ALIAS` | `upload` |
| `ANDROID_KEY_PASSWORD` | Key password for the `upload` alias |

If any of these four secrets are missing, `build-debug` still runs normally and `build-release` skips cleanly.

## Downloading the APK from GitHub Actions

1. Open your repository on GitHub and click the **Actions** tab.
2. Select the latest **Nursing Store CI** run (green checkmark).
3. Scroll down to the **Artifacts** section at the bottom of the run summary.
4. Click **`nursing-store-debug-apk`** (or **`nursing-store-release-bundles`** on tag/manual release runs) to download the `.zip` archive, then unzip it to get the `.apk` (and `.aab` for release).

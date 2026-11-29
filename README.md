# NFC.IFRU (Android)

A floating, dark-themed AI assistant for Android. All text in the app is in English.
It uses OpenAI-compatible chat-completions APIs and lets you change providers, models and
API keys from the **Settings** screen inside the floating window — no rebuild needed.

## Providers

Seeded on first launch (all editable in Settings):

| Provider | Base URL | Default model |
| --- | --- | --- |
| Groq | `https://api.groq.com/openai/v1` | `openai/gpt-oss-20b` |
| Google Gemini | `https://generativelanguage.googleapis.com/v1beta/openai/` | `gemini-3.5-flash-lite` |

Sources: [Groq OpenAI compatibility](https://console.groq.com/docs/openai),
[Groq models](https://console.groq.com/docs/models),
[Gemini OpenAI compatibility](https://ai.google.dev/gemini-api/docs/openai),
[Gemini models](https://ai.google.dev/gemini-api/docs/models).

OpenRouter is intentionally **not** included.

The Primary profile is tried first. On HTTP 429, 5xx or a network timeout, the Backup
profile is tried exactly once. HTTP 401/403 is reported without failover so you can fix
the key in Settings.

## Build and install (phone-only workflow)

1. Open the GitHub app/browser and go to `ifranmahmudnihel/NFC-IFRU`.
2. Tap **Actions** → **Build debug APK** → **Run workflow** → **Run workflow**.
3. Wait for the run to finish, then open it and tap **NFC.IFRU-debug** under
   **Artifacts** to download the ZIP.
4. Unzip it on your phone and tap `app-debug.apk` to install. Allow "Install unknown apps"
   for your file manager/browser if Android asks.
   (An older `app-debug.apk` in the artifact is also available if your phone rejects a split APK.)

## Optional GitHub secrets

Both are optional; the build succeeds when they are absent. They are only fallback keys —
keys you paste in Settings take priority.

- `GROQ_API_KEY` — get one at https://console.groq.com/keys
- `GEMINI_API_KEY` — get one at https://aistudio.google.com/apikey

Add them under **Settings → Secrets and variables → Actions → New repository secret**.
They are passed into `BuildConfig` by `.github/workflows/build.yml`.

## Permissions to enable by hand

- **Display over other apps** — the app opens this setting on first launch.
- **Notifications** — requested on Android 13+ so the foreground service can run.
- **Battery optimization** — use the button on the launcher screen, then keep NFC.IFRU
  exempt from battery saving.
- **Auto-start** — on Funtouch OS, enable it in Settings → Apps → NFC.IFRU → Auto-start.

## Using the app

- Tap the blue **N** bubble to open the floating window; drag it anywhere.
- **Minimize** and **Close window** hide the window but keep the bubble and service running,
  so the pop-up stays on screen. The foreground service is sticky and is recreated after
  Android restarts it.
- Choose **Search** or **Custom Chat**. Custom Chat adds five emoji modes:
  Funny 😂, Normal 🙂, Casual 😎, Angry 😡, Mentalist 🧠.
- Banglish input such as "kemon acho" is understood, and replies come back in natural
  Banglish; English input gets English replies. Replies are kept short (1–3 sentences).
- **Paste** inserts copied text into the input. **Copy output** copies the full reply.
- The gear icon opens **Settings**: enable/disable profiles, set Primary and Backup,
  add/edit/delete profiles, paste keys (masked with a show/hide toggle), and run a
  one-request **Test connection** (no automatic retry).
- **History** saves replies when enabled; each entry can be copied or deleted, and
  Clear all is available.
- **Debug Log** shows provider, model, HTTP code, duration, role (Primary/Backup/Test)
  and only the last four characters of a key. **Copy all** copies the log. Crashes are
  saved and shown there on the next launch.

## Notes

- Build path: GitHub Actions `gradle assembleDebug` with JDK 17 and Gradle 8.7;
  `compileSdk`/`targetSdk` 35, `minSdk` 26. No local tools are required.
- Profile data and keys are stored in `EncryptedSharedPreferences`. Keys are never written
  to history or the Debug Log.
- Free-tier model availability can change; edit the model in Settings if a provider
  returns 404/429. Test connection never retries automatically.

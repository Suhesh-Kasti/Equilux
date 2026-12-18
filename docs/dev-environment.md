# Development environment (Linux desktop + rooted OnePlus Nord CE 4 + Command Code)

## 1. Host requirements

Linux desktop with 16 GB RAM (8 GB works with `-Xmx3g` Gradle), 30 GB free disk, JDK 17, git, unzip, python3, curl, jq, Node.js (for Command Code).

```bash
java -version          # 17.x
git --version
python3 --version
```

## 2. Android SDK without Android Studio

1. Download the "Command line tools only" zip for Linux from the Android Studio downloads page (developer.android.com/studio).
2. Unpack so that `sdkmanager` is at `$HOME/Android/Sdk/cmdline-tools/latest/bin/sdkmanager`.
3. Add to your shell profile:
```bash
export ANDROID_HOME=$HOME/Android/Sdk
export PATH=$PATH:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools
```
4. Accept licenses and install tools. Resolve the latest stable platform and build-tools from `sdkmanager --list`:
```bash
yes | sdkmanager --licenses
sdkmanager "platform-tools" "platforms;android-<N>" "build-tools;<VERSION>"
```
5. The project's `local.properties` (not committed) holds `sdk.dir=/home/<you>/Android/Sdk`.

Gradle settings in `gradle.properties`: `org.gradle.jvmargs=-Xmx3g -Dfile.encoding=UTF-8`, `org.gradle.caching=true`, `org.gradle.parallel=true`, `org.gradle.configuration-cache=true`, `android.useAndroidX=true`, `kotlin.code.style=official`. Always call Gradle with `--console=plain` and pipe output through `tail`.

## 3. Phone setup (OnePlus Nord CE 4)

1. Settings, About, tap Build number 7 times. Developer options on.
2. Enable USB debugging, Wireless debugging, and "Disable adb authorization timeout".
3. Keep the phone on the same Wi-Fi as the desktop. Reserve a fixed IP for it in your router (DHCP lease) so the address stays stable.
4. Pair once: Developer options, Wireless debugging, "Pair device with pairing code". It shows `IP:PAIRPORT` and a 6-digit code.
```bash
scripts/adb-wireless.sh pair <IP:PAIRPORT> <CODE>
```
5. Connect using the port shown on the main Wireless debugging screen (it differs from the pairing port and changes when you toggle the switch):
```bash
scripts/adb-wireless.sh connect <IP:PORT>
scripts/adb-wireless.sh status
```
6. For long sessions: `adb shell svc power stayon true` (while charging) and set screen timeout to 10 minutes. Undo with `adb shell svc power stayon false`.
7. For testing background reminders, set the app's battery usage to Unrestricted in system settings (the app itself does not ask).

If the connection drops, the port probably changed. The agent must ask the human for the new IP:PORT instead of guessing.

## 4. Root usage rules

The phone is rooted (Magisk). Grant root to the adb shell when prompted on the phone. Allowed in dev tooling only:
- `adb shell su -c "pm grant <pkg> <permission>"`, clear app data, inspect `/data/data/com.equilux.app*` to prove the database is encrypted (docs/security.md section 11).
- Macrobenchmark compilation control and dropping caches for stable measurements.
Never: app code that checks for root, depends on it, or behaves differently because of it. Never modify system partitions or other apps.

## 5. Command Code with DeepSeek

- Install Command Code per its docs (https://commandcode.ai/docs; npm package `command-code`) and choose DeepSeek as the model with your DeepSeek API key. The key lives in Command Code's own configuration, never in this repo.
- Run Command Code from the repository root. It loads AGENTS.md automatically as project memory. Do not run `/init` (it would create a template). Use `/memory` to confirm which file loaded and `/context` to see what memory costs in the context window.
- Subdirectory files app/AGENTS.md and server/AGENTS.md load on demand when the agent touches files there.
- Use the DeepSeek model you configured (a high reasoning effort suits this project). AGENTS.md grants it decision authority inside guardrails (section 3), so human review is needed mainly at phase gates.
- The docs avoid at-path references on purpose: Command Code inlines referenced files, which would waste context.
- Prompts to start and continue are in README.md.

## 6. Secrets hygiene for the agent

- Real AI provider keys for testing are exported in the shell (`export EQ_TEST_AI_KEY=...`), used by scripts, and revoked after the project. Never in files that git tracks.
- The agent never prints `.env`, keystores or `local.properties`.
- Release signing: create a keystore yourself (`keytool -genkeypair ...`), keep it outside the repo, reference it from `keystore.properties` (ignored by git).

## 7. Useful commands

```bash
adb devices -l
adb shell getprop ro.build.version.release        # Android version
adb shell wm size && adb shell wm density
adb logcat -d -t 200 '*:W'                         # recent warnings and errors
adb shell pm list packages | grep equilux
adb shell dumpsys gfxinfo com.equilux.app.debug # frame stats
adb shell am force-stop com.equilux.app.debug
adb shell pm clear com.equilux.app.debug        # wipes app data
```

## 8. Troubleshooting

| Symptom | Fix |
|---|---|
| `device offline` or `unauthorized` | Toggle Wireless debugging off and on, reconnect with the new port, accept the prompt |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | Uninstall the other signature variant: `adb uninstall <pkg>` |
| Gradle out of memory | Raise `-Xmx` in gradle.properties, stop other daemons: `./gradlew --stop` |
| `SDK location not found` | Create local.properties with sdk.dir |
| Build slow | Keep the daemon running, enable build cache and configuration cache |
| Health Connect permission dialog missing | Check manifest permissions and the rationale activity, reinstall the app |

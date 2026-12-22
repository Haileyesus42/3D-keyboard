# Local-development artifacts (v1.3.0, Phase 3)

These APKs were built from this repository with Expo SDK 58, JDK 17, Android SDK
37 and R8/resource shrinking enabled. They are signed with the generated local
debug keystore so they can be installed for testing; create a real upload key
before publishing.

**Important:** these are local-development builds. Their backend URL is
`http://127.0.0.1:8787`, reachable only while the local backend is running and
`adb reverse tcp:8787 tcp:8787` is active. Rebuild with the production HTTPS
`FIDEL_BACKEND_URL` before distributing.

| File | ABI | Bytes | SHA-256 |
| --- | --- | ---: | --- |
| `fidel-arm64-v8a-release.apk` | arm64-v8a | 15,047,269 | `1f21637cbda1de590ade6ed755f1e1a70bc42bde7a08247b9b361f76d9e1d6ae` |
| `fidel-armeabi-v7a-release.apk` | armeabi-v7a | 14,260,539 | `e936e74fc97fcb30296183272a31eb25a50c01c0aadab6945b541974dcf62022` |

Rebuild them with:

```bash
cd native && ./gradlew :fidel-engine:test
cd .. && npm install --legacy-peer-deps && npx expo prebuild --platform android
cd android
./gradlew :app:assembleRelease -PreactNativeArchitectures=arm64-v8a
cp app/build/outputs/apk/release/app-arm64-v8a-release.apk ../artifacts/fidel-arm64-v8a-release.apk
./gradlew :app:assembleRelease -PreactNativeArchitectures=armeabi-v7a
cp app/build/outputs/apk/release/app-armeabi-v7a-release.apk ../artifacts/fidel-armeabi-v7a-release.apk
```

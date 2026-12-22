# Release artifacts (v1.2.0, Phase 2)

These APKs were built from this repository with Expo SDK 58, JDK 17, Android SDK
37 and R8/resource shrinking enabled. They are signed with the generated local
debug keystore so they can be installed for testing; create a real upload key
before publishing.

| File | ABI | Bytes | SHA-256 |
| --- | --- | ---: | --- |
| `fidel-arm64-v8a-release.apk` | arm64-v8a | 12,298,803 | `b80e9f38b674bbbb87c9575f52d4bc59c3c0d640c1ca51d75defb9dc496a2901` |
| `fidel-armeabi-v7a-release.apk` | armeabi-v7a | 11,512,073 | `463a3fb8a5ea686170aa0f039b204d1492c41418d0af333d93c7292e309f3498` |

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

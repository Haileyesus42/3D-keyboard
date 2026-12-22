# Release artifacts

These APKs were built from this repository with Expo SDK 58, JDK 17, Android SDK
37 and R8/resource shrinking enabled. They are signed with the generated local
debug keystore so they can be installed for testing; create a real upload key
before publishing.

| File | ABI | Bytes | SHA-256 |
| --- | --- | ---: | --- |
| `fidel-arm64-v8a-release.apk` | arm64-v8a | 12,324,647 | `324ebab55c004c688064e893a131dbf81c47baab9a95098db8229ad937046ec4` |
| `fidel-armeabi-v7a-release.apk` | armeabi-v7a | 11,537,917 | `d694f136f0f62564b1c308a090b20e4478aa3e151c9ecea6f691a61a576bb717` |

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

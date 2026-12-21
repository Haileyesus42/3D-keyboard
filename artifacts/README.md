# Release artifacts

These APKs were built from this repository with Expo SDK 58, JDK 17, Android SDK
37 and R8/resource shrinking enabled. They are signed with the generated local
debug keystore so they can be installed for testing; create a real upload key
before publishing.

| File | ABI | Bytes | SHA-256 |
| --- | --- | ---: | --- |
| `fidel-arm64-v8a-release.apk` | arm64-v8a | 12,283,635 | `14c98f61aa08ac33960d20d524af2a9e5685adfba7a97678ce900144b0fc5809` |
| `fidel-armeabi-v7a-release.apk` | armeabi-v7a | 11,496,905 | `f2cc79993ba45704c743f9f4ee6628f5418a8e863714b437f564cff76ae6229e` |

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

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
| `fidel-arm64-v8a-release.apk` | arm64-v8a | 14,152,114 | `5005c9030b563afdfda7da6ffb2874d313ca46e2f733d1329e0733a0b2806a10` |
| `fidel-armeabi-v7a-release.apk` | armeabi-v7a | 13,170,194 | `d9430e09ebcd1913c590017e2cdc8277156fde0ea535151168b2417b65051e7a` |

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

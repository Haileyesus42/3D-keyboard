// Registers the native Kotlin engine and the InputMethodService library with
// the generated Android project. Everything is injected here, never by
// hand-editing android/ after `expo prebuild`.
const {
  withAndroidManifest,
  withAppBuildGradle,
  withDangerousMod,
  withGradleProperties,
  withSettingsGradle,
} = require('expo/config-plugins');
const fs = require('fs');
const path = require('path');

const SERVICE = 'et.fidel.keyboard.FidelInputMethodService';

function withKeyboard(config) {
  config = withSettingsGradle(config, (cfg) => {
    if (!cfg.modResults.contents.includes(':fidel-keyboard')) {
      cfg.modResults.contents +=
        '\n// Added by plugins/with-keyboard.js\n' +
        "include ':fidel-engine'\n" +
        "project(':fidel-engine').projectDir = new File(rootProject.projectDir, '../native/engine')\n" +
        "include ':fidel-keyboard'\n" +
        "project(':fidel-keyboard').projectDir = new File(rootProject.projectDir, '../native/keyboard')\n";
    }
    return cfg;
  });

  config = withAppBuildGradle(config, (cfg) => {
    if (!cfg.modResults.contents.includes("project(':fidel-keyboard')")) {
      cfg.modResults.contents +=
        '\n// Added by plugins/with-keyboard.js\n' +
        'dependencies {\n' +
        "  implementation project(':fidel-keyboard')\n" +
        '}\n';
    }
    if (!cfg.modResults.contents.includes('Fidel without a server')) {
      // Decided when the APK is built, like the server address in the keyboard's
      // BuildConfig, so the two can never disagree.
      cfg.modResults.contents +=
        '\n// Fidel without a server: no internet, no microphone (added by plugins/with-keyboard.js)\n' +
        "def fidelServer = (findProperty('FIDEL_BACKEND_URL') ?: System.getenv('FIDEL_BACKEND_URL') ?: '').toString().trim()\n" +
        'android {\n' +
        '  sourceSets {\n' +
        '    release {\n' +
        "      manifest.srcFile fidelServer ? 'src/release/AndroidManifest.xml' : 'src/release/AndroidManifest.offline.xml'\n" +
        '    }\n' +
        '  }\n' +
        '}\n';
    }
    if (!cfg.modResults.contents.includes('Fidel store signing')) {
      // -PfidelStore=true signs the release for Google Play. The key and its
      // password stay outside this public repository, in ~/fidel-signing or the
      // folder named with -PfidelSigning. Other release builds keep the debug
      // key, so they install over each other on test phones.
      cfg.modResults.contents +=
        '\n// Fidel store signing (added by plugins/with-keyboard.js)\n' +
        "if ((findProperty('fidelStore') ?: 'false').toString().toBoolean()) {\n" +
        "  def signingFolder = new File((findProperty('fidelSigning') ?: \"${System.getProperty('user.home')}/fidel-signing\").toString())\n" +
        "  def signingFile = new File(signingFolder, 'signing.properties')\n" +
        '  if (!signingFile.isFile()) {\n' +
        '    throw new GradleException("No Play key: ${signingFile} is missing. See README.md, Google Play.")\n' +
        '  }\n' +
        '  def signing = new Properties()\n' +
        '  signingFile.withInputStream { signing.load(it) }\n' +
        '  android {\n' +
        '    signingConfigs {\n' +
        '      playUpload {\n' +
        "        storeFile new File(signingFolder, signing.getProperty('storeFile'))\n" +
        "        storePassword signing.getProperty('storePassword')\n" +
        "        keyAlias signing.getProperty('keyAlias')\n" +
        "        keyPassword signing.getProperty('keyPassword')\n" +
        '      }\n' +
        '    }\n' +
        '    buildTypes {\n' +
        '      release {\n' +
        '        signingConfig signingConfigs.playUpload\n' +
        '      }\n' +
        '    }\n' +
        '  }\n' +
        '}\n';
    }
    if (!cfg.modResults.contents.includes('Fidel ABI splits')) {
      // One APK per ABI, using the same architecture list as React Native's
      // native build. Release builds ship arm64-v8a and armeabi-v7a.
      // -PfidelUniversalApk=true turns the splits off for one APK (or bundle)
      // holding every listed ABI, to share with people who do not know their
      // phone's ABI. React Native's Gradle plugin then limits all native
      // libraries, its own prebuilt ones included, to reactNativeArchitectures,
      // so no x86 half-set from prebuilt libraries is packaged.
      cfg.modResults.contents +=
        '\n// Fidel ABI splits (added by plugins/with-keyboard.js)\n' +
        'android {\n' +
        '  splits {\n' +
        '    abi {\n' +
        "      enable !['fidelUniversalApk', 'fidelStore'].any { (findProperty(it) ?: 'false').toString().toBoolean() }\n" +
        '      reset()\n' +
        "      include(*((findProperty('reactNativeArchitectures') ?: 'arm64-v8a').toString().split(',') as String[]))\n" +
        '      universalApk false\n' +
        '    }\n' +
        '  }\n' +
        '}\n';
    }
    return cfg;
  });

  config = withGradleProperties(config, (cfg) => {
    const wanted = {
      'android.enableProguardInReleaseBuilds': 'true',
      'android.enableShrinkResourcesInReleaseBuilds': 'true',
      'android.enablePngCrunchInReleaseBuilds': 'true',
      'reactNativeArchitectures': 'arm64-v8a,armeabi-v7a',
      'org.gradle.jvmargs': '-Xmx2048m -Dfile.encoding=UTF-8',
    };
    for (const [key, value] of Object.entries(wanted)) {
      const existing = cfg.modResults.find((item) => item.type === 'property' && item.key === key);
      if (existing) {
        existing.value = value;
      } else {
        cfg.modResults.push({ type: 'property', key, value });
      }
    }
    return cfg;
  });

  config = withAndroidManifest(config, (cfg) => {
    const manifest = cfg.modResults.manifest;
    const application = manifest.application?.[0];
    if (application) {
      // Personal memory and calendar events must not be copied by cloud backup.
      application.$['android:allowBackup'] = 'false';
      application.$['android:fullBackupContent'] = 'false';
      // Cleartext is allowed only for a developer-running local backend. All
      // remote endpoints must be HTTPS.
      application.$['android:networkSecurityConfig'] = '@xml/network_security_config';
    }

    // INTERNET is for developers (the Metro bundler) and for builds with a Fidel
    // server. Without a server the release build removes it again, below.
    manifest['uses-permission'] = manifest['uses-permission'] || [];
    for (const permission of [
      'android.permission.INTERNET',
      'android.permission.POST_NOTIFICATIONS',
    ]) {
      const already = manifest['uses-permission'].some(
        (entry) => entry.$?.['android:name'] === permission,
      );
      if (!already) {
        manifest['uses-permission'].push({ $: { 'android:name': permission } });
      }
    }

    // Android 10+ needs no storage permission for ACTION_CREATE_DOCUMENT. Older
    // transitive Expo modules may still request these for legacy filesystem
    // paths; Fidel does not use those paths, so remove them from the manifest.
    const legacyStorage = [
      'android.permission.READ_EXTERNAL_STORAGE',
      'android.permission.WRITE_EXTERNAL_STORAGE',
    ];
    manifest['uses-permission'] = manifest['uses-permission'].filter(
      (entry) => !legacyStorage.includes(entry.$?.['android:name']),
    );
    // Transitive libraries still declare these; tools:node="remove" strips
    // them during manifest merging.
    for (const permission of legacyStorage) {
      manifest['uses-permission'].push({
        $: { 'android:name': permission, 'tools:node': 'remove' },
      });
    }

    return cfg;
  });

  // Keep the method.xml / sticker assets visible in prebuild output for people
  // reading the generated project, and fail fast if the plugin source moved.
  config = withDangerousMod(config, [
    'android',
    async (cfg) => {
      const required = [
        path.join(cfg.modRequest.projectRoot, 'native/keyboard/src/main/res/xml/method.xml'),
        path.join(cfg.modRequest.projectRoot, 'native/keyboard/src/main/AndroidManifest.xml'),
      ];
      for (const file of required) {
        if (!fs.existsSync(file)) throw new Error(`Missing keyboard source file: ${file}`);
      }

      // React Native's debug overlay uses SYSTEM_ALERT_WINDOW. It is not needed
      // in release and is not on Fidel's permission list, so strip it only for
      // the release variant and keep the debug overlay working for developers.
      const releaseDir = path.join(cfg.modRequest.platformProjectRoot, 'app/src/release');
      fs.mkdirSync(releaseDir, { recursive: true });
      const xmlDir = path.join(cfg.modRequest.platformProjectRoot, 'app/src/main/res/xml');
      fs.mkdirSync(xmlDir, { recursive: true });
      fs.writeFileSync(
        path.join(xmlDir, 'network_security_config.xml'),
        '<?xml version="1.0" encoding="utf-8"?>\n' +
          '<network-security-config>\n' +
          '  <domain-config cleartextTrafficPermitted="true">\n' +
          '    <domain includeSubdomains="false">localhost</domain>\n' +
          '    <domain includeSubdomains="false">127.0.0.1</domain>\n' +
          '    <domain includeSubdomains="false">10.0.2.2</domain>\n' +
          '  </domain-config>\n' +
          '</network-security-config>\n',
      );
      const release = (permissions, features = []) =>
        '<?xml version="1.0" encoding="utf-8"?>\n' +
        '<manifest xmlns:android="http://schemas.android.com/apk/res/android"\n' +
        '    xmlns:tools="http://schemas.android.com/tools">\n' +
        permissions
          .map((name) => `    <uses-permission android:name="android.permission.${name}" tools:node="remove" />\n`)
          .join('') +
        features
          .map((name) => `    <uses-feature android:name="${name}" tools:node="remove" />\n`)
          .join('') +
        '</manifest>\n';
      const developerOnly = ['SYSTEM_ALERT_WINDOW', 'ACCESS_LOCAL_NETWORK'];
      fs.writeFileSync(path.join(releaseDir, 'AndroidManifest.xml'), release(developerOnly));
      // Without a server Fidel works on the phone alone and does not even ask
      // for internet access. See PRIVACY.md.
      fs.writeFileSync(
        path.join(releaseDir, 'AndroidManifest.offline.xml'),
        release(
          [...developerOnly, 'INTERNET', 'ACCESS_NETWORK_STATE', 'ACCESS_WIFI_STATE', 'RECORD_AUDIO'],
          ['android.hardware.microphone'],
        ),
      );
      return cfg;
    },
  ]);

  return config;
}

module.exports = withKeyboard;

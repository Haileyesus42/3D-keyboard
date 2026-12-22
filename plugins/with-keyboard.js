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
    if (!cfg.modResults.contents.includes('Fidel ABI splits')) {
      // One APK per ABI, using the same architecture list as React Native's
      // native build. Release builds ship arm64-v8a and armeabi-v7a.
      cfg.modResults.contents +=
        '\n// Fidel ABI splits (added by plugins/with-keyboard.js)\n' +
        'android {\n' +
        '  splits {\n' +
        '    abi {\n' +
        '      enable true\n' +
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

    // INTERNET is declared for future optional model packs only. Phase 1 makes
    // no network call; the privacy tests scan for networking APIs.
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
      fs.writeFileSync(
        path.join(releaseDir, 'AndroidManifest.xml'),
        '<?xml version="1.0" encoding="utf-8"?>\n' +
          '<manifest xmlns:android="http://schemas.android.com/apk/res/android"\n' +
          '    xmlns:tools="http://schemas.android.com/tools">\n' +
          '    <uses-permission android:name="android.permission.SYSTEM_ALERT_WINDOW" tools:node="remove" />\n' +
          '    <uses-permission android:name="android.permission.ACCESS_LOCAL_NETWORK" tools:node="remove" />\n' +
          '</manifest>\n',
      );
      return cfg;
    },
  ]);

  return config;
}

module.exports = withKeyboard;

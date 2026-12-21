import { useEffect } from 'react';
import { Stack, useRouter, useSegments } from 'expo-router';
import { StatusBar } from 'expo-status-bar';
import { SafeAreaProvider } from 'react-native-safe-area-context';
import { I18nProvider } from '@/i18n';
import { useAppTheme } from '@/lib/useAppTheme';
import { syncAllReminders } from '@/lib/reminders';
import { SettingsProvider, useSettings } from '@/lib/settings';

function RootNavigator() {
  const { settings } = useSettings();
  const segments = useSegments();
  const router = useRouter();
  const theme = useAppTheme();

  useEffect(() => {
    // Re-arm repeating reminders on launch, but never ask for permission here.
    void syncAllReminders();
  }, []);

  useEffect(() => {
    const atOnboarding = segments[0] === 'onboarding';
    const atPrivacy = segments[0] === 'privacy';
    if (!settings.onboardingDone && !atOnboarding && !atPrivacy) {
      router.replace('/onboarding');
    }
  }, [router, segments, settings.onboardingDone]);

  return (
    <>
      <StatusBar style={theme.dark ? 'light' : 'dark'} />
      <Stack
        screenOptions={{
          headerShown: false,
          contentStyle: { backgroundColor: theme.background },
          animation: 'fade',
        }}
      >
        <Stack.Screen name="(tabs)" />
        <Stack.Screen name="onboarding" />
        <Stack.Screen name="privacy" />
        <Stack.Screen name="memory" />
      </Stack>
    </>
  );
}

export default function RootLayout() {
  return (
    <SafeAreaProvider>
      <SettingsProvider>
        <I18nProvider>
          <RootNavigator />
        </I18nProvider>
      </SettingsProvider>
    </SafeAreaProvider>
  );
}

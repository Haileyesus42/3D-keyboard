import { StyleSheet, View } from 'react-native';
import { Tabs } from 'expo-router';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { Icon, type IconName } from '@/components/ui';
import { useI18n } from '@/i18n';
import { useAppTheme } from '@/lib/useAppTheme';

/** Material 3 navigation bar item: the active icon sits on a tinted pill. */
function TabIcon({ name, activeName, focused }: { name: IconName; activeName: IconName; focused: boolean }) {
  const theme = useAppTheme();
  return (
    <View style={[styles.indicator, focused && { backgroundColor: theme.accentSoft }]}>
      <Icon name={focused ? activeName : name} size={24} color={focused ? theme.accent : theme.tabInactive} />
    </View>
  );
}

export default function TabsLayout() {
  const { t, language } = useI18n();
  const theme = useAppTheme();
  const insets = useSafeAreaInsets();

  return (
    <Tabs
      screenOptions={{
        headerShown: false,
        tabBarActiveTintColor: theme.text,
        tabBarInactiveTintColor: theme.tabInactive,
        tabBarHideOnKeyboard: true,
        tabBarLabelStyle: [styles.label, language === 'am' && styles.labelAm],
        tabBarItemStyle: styles.item,
        tabBarStyle: {
          backgroundColor: theme.tabBar,
          borderTopColor: theme.hairline,
          borderTopWidth: StyleSheet.hairlineWidth,
          height: 72 + insets.bottom,
          paddingBottom: insets.bottom + 8,
          paddingTop: 10,
          elevation: 0,
        },
      }}
    >
      <Tabs.Screen
        name="index"
        options={{
          title: t('tabs.home'),
          tabBarIcon: ({ focused }) => <TabIcon name="home-outline" activeName="home" focused={focused} />,
        }}
      />
      <Tabs.Screen
        name="calendar"
        options={{
          title: t('tabs.calendar'),
          tabBarIcon: ({ focused }) => (
            <TabIcon name="calendar-blank-outline" activeName="calendar-blank" focused={focused} />
          ),
        }}
      />
      <Tabs.Screen
        name="scan"
        options={{
          title: t('tabs.scan'),
          tabBarIcon: ({ focused }) => (
            <TabIcon name="file-document-outline" activeName="file-document" focused={focused} />
          ),
        }}
      />
      <Tabs.Screen
        name="settings"
        options={{
          title: t('tabs.settings'),
          tabBarIcon: ({ focused }) => <TabIcon name="cog-outline" activeName="cog" focused={focused} />,
        }}
      />
    </Tabs>
  );
}

const styles = StyleSheet.create({
  indicator: {
    width: 56,
    height: 30,
    borderRadius: 15,
    alignItems: 'center',
    justifyContent: 'center',
  },
  item: { gap: 4 },
  label: { fontSize: 12, lineHeight: 16, fontWeight: '600', marginTop: 4 },
  labelAm: { fontSize: 14, lineHeight: 18 },
});

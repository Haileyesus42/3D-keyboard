import { useColorScheme } from 'react-native';
import { resolveTheme, type ThemeColors } from './theme';
import { useSettings } from './settings';

export function useAppTheme(): ThemeColors {
  const colorScheme = useColorScheme();
  const { settings } = useSettings();
  return resolveTheme(settings.theme, colorScheme);
}

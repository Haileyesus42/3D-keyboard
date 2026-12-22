import { Pressable, StyleSheet, Text, View } from 'react-native';
import { useAppTheme } from '@/lib/useAppTheme';

export function GameOption({
  label,
  selected,
  correct,
  disabled,
  onPress,
  large = false,
}: {
  label: string;
  selected: boolean;
  correct: boolean;
  disabled: boolean;
  onPress: () => void;
  large?: boolean;
}) {
  const theme = useAppTheme();
  const showCorrect = selected && correct;
  const showWrong = selected && !correct;
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel={label}
      disabled={disabled}
      onPress={onPress}
      style={({ pressed }) => [
        styles.option,
        large && styles.optionLarge,
        {
          backgroundColor: showCorrect
            ? theme.accentSoft
            : showWrong
              ? theme.danger
              : theme.cardAlt,
          borderColor: showCorrect
            ? theme.accent
            : showWrong
              ? theme.danger
              : theme.border,
          opacity: disabled ? 0.75 : pressed ? 0.82 : 1,
        },
      ]}
    >
      <Text
        style={[
          styles.optionText,
          large && styles.optionTextLarge,
          {
            color: showCorrect
              ? theme.accent
              : showWrong
                ? theme.dark
                  ? '#3A0A07'
                  : '#FFFFFF'
                : theme.text,
          },
        ]}
      >
        {label}
      </Text>
    </Pressable>
  );
}

export function GameStat({
  label,
  value,
  wide = false,
}: {
  label: string;
  value: string | number;
  wide?: boolean;
}) {
  const theme = useAppTheme();
  return (
    <View style={[styles.stat, wide && styles.statWide, { backgroundColor: theme.cardAlt }]}>
      <Text style={[styles.statLabel, { color: theme.muted }]}>{label}</Text>
      <Text style={[styles.statValue, { color: theme.text }]}>{value}</Text>
    </View>
  );
}

const styles = StyleSheet.create({
  option: {
    minHeight: 50,
    borderRadius: 14,
    borderWidth: 1,
    alignItems: 'center',
    justifyContent: 'center',
    paddingHorizontal: 12,
    paddingVertical: 10,
    marginBottom: 8,
  },
  optionLarge: {
    minHeight: 68,
    borderRadius: 16,
  },
  optionText: { fontSize: 18, fontWeight: '700' },
  optionTextLarge: { fontSize: 28 },
  stat: {
    flex: 1,
    borderRadius: 14,
    paddingHorizontal: 10,
    paddingVertical: 9,
    alignItems: 'center',
    minWidth: 74,
  },
  statWide: { flex: 1.5 },
  statLabel: { fontSize: 10.5, fontWeight: '700', letterSpacing: 0.4 },
  statValue: { fontSize: 19, fontWeight: '800', marginTop: 2 },
});

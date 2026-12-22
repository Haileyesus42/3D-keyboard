import { useState, type ComponentProps, type ReactNode } from 'react';
import {
  ActivityIndicator,
  Pressable,
  ScrollView,
  StyleSheet,
  Switch,
  Text,
  TextInput,
  View,
  type KeyboardTypeOptions,
  type StyleProp,
  type TextStyle,
  type ViewStyle,
} from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { SafeAreaView, type Edge } from 'react-native-safe-area-context';
import { fonts, radii, spacing } from '@/lib/theme';
import { useAppTheme } from '@/lib/useAppTheme';

type IconName = ComponentProps<typeof Ionicons>['name'];

type ScreenProps = {
  children: ReactNode;
  scroll?: boolean;
  edges?: Edge[];
  contentStyle?: StyleProp<ViewStyle>;
};

export function Screen({ children, scroll = true, edges = ['top'], contentStyle }: ScreenProps) {
  const theme = useAppTheme();
  const content = <View style={[styles.screenContent, contentStyle]}>{children}</View>;
  return (
    <SafeAreaView style={[styles.safe, { backgroundColor: theme.background }]} edges={edges}>
      {scroll ? (
        <ScrollView
          style={styles.flex}
          contentContainerStyle={styles.scrollContent}
          keyboardShouldPersistTaps="handled"
          showsVerticalScrollIndicator={false}
        >
          {content}
        </ScrollView>
      ) : (
        content
      )}
    </SafeAreaView>
  );
}

export function PageHeader({
  eyebrow,
  title,
  subtitle,
  compact = false,
}: {
  eyebrow?: string;
  title: string;
  subtitle?: string;
  compact?: boolean;
}) {
  const theme = useAppTheme();
  return (
    <View style={[styles.pageHeader, compact && styles.pageHeaderCompact]}>
      {eyebrow ? (
        <Text style={[styles.eyebrow, { color: theme.accent }]}>{eyebrow.toUpperCase()}</Text>
      ) : null}
      <Text style={[styles.pageTitle, compact && styles.pageTitleCompact, { color: theme.text }]}>
        {title}
      </Text>
      {subtitle ? (
        <Text
          style={[styles.pageSubtitle, compact && styles.pageSubtitleCompact, { color: theme.muted }]}
        >
          {subtitle}
        </Text>
      ) : null}
    </View>
  );
}

export function Card({
  children,
  style,
  tone = 'card',
}: {
  children: ReactNode;
  style?: StyleProp<ViewStyle>;
  tone?: 'card' | 'alt';
}) {
  const theme = useAppTheme();
  return (
    <View
      style={[
        styles.card,
        { backgroundColor: tone === 'alt' ? theme.cardAlt : theme.card, borderColor: theme.border },
        style,
      ]}
    >
      {children}
    </View>
  );
}

export function SectionTitle({ children }: { children: ReactNode }) {
  const theme = useAppTheme();
  return <Text style={[styles.sectionTitle, { color: theme.text }]}>{children}</Text>;
}

export function BodyText({
  children,
  style,
  muted = false,
}: {
  children: ReactNode;
  style?: StyleProp<TextStyle>;
  muted?: boolean;
}) {
  const theme = useAppTheme();
  return (
    <Text style={[styles.body, { color: muted ? theme.muted : theme.text }, style]}>{children}</Text>
  );
}

export function Button({
  label,
  onPress,
  kind = 'primary',
  disabled = false,
  loading = false,
  icon,
  style,
  accessibilityLabel,
}: {
  label: string;
  onPress: () => void;
  kind?: 'primary' | 'secondary' | 'danger' | 'quiet';
  disabled?: boolean;
  loading?: boolean;
  icon?: ReactNode;
  style?: StyleProp<ViewStyle>;
  accessibilityLabel?: string;
}) {
  const theme = useAppTheme();
  const mutedState = disabled && !loading;
  const backgroundColor = mutedState
    ? theme.cardAlt
    : kind === 'primary'
      ? theme.accent
      : kind === 'danger'
        ? theme.danger
        : kind === 'quiet'
          ? 'transparent'
          : theme.cardAlt;
  const color = mutedState
    ? theme.muted
    : kind === 'primary'
      ? theme.accentText
      : kind === 'danger'
        ? theme.dangerText
        : kind === 'quiet'
          ? theme.accent
          : theme.text;
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel={accessibilityLabel ?? label}
      accessibilityState={{ disabled: disabled || loading }}
      disabled={disabled || loading}
      onPress={onPress}
      style={({ pressed }) => [
        styles.button,
        {
          backgroundColor,
          opacity: disabled ? 1 : pressed ? 0.78 : 1,
          borderColor: mutedState || kind === 'secondary' ? theme.border : 'transparent',
        },
        style,
      ]}
    >
      <View style={styles.buttonContent}>
        {loading ? (
          <ActivityIndicator size="small" color={color} />
        ) : icon && !mutedState ? (
          <View style={styles.buttonIcon}>{icon}</View>
        ) : null}
        <Text style={[styles.buttonLabel, { color }]}>{label}</Text>
      </View>
    </Pressable>
  );
}

export function IconButton({
  name,
  label,
  onPress,
  disabled = false,
  kind = 'quiet',
}: {
  name: IconName;
  label: string;
  onPress: () => void;
  disabled?: boolean;
  kind?: 'quiet' | 'secondary';
}) {
  const theme = useAppTheme();
  const color = kind === 'quiet' ? theme.accent : theme.text;
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel={label}
      accessibilityState={{ disabled }}
      disabled={disabled}
      onPress={onPress}
      hitSlop={6}
      style={({ pressed }) => [
        styles.iconButton,
        {
          backgroundColor: kind === 'secondary' ? theme.cardAlt : 'transparent',
          borderColor: kind === 'secondary' ? theme.border : 'transparent',
          opacity: disabled ? 0.4 : pressed ? 0.65 : 1,
        },
      ]}
    >
      <Ionicons name={name} size={22} color={color} />
    </Pressable>
  );
}

export function Segmented<T extends string>({
  options,
  value,
  onChange,
}: {
  options: { label: string; value: T }[];
  value: T;
  onChange: (value: T) => void;
}) {
  const theme = useAppTheme();
  return (
    <View style={[styles.segmented, { backgroundColor: theme.cardAlt, borderColor: theme.border }]}>
      {options.map((option) => {
        const selected = option.value === value;
        return (
          <Pressable
            key={option.value}
            accessibilityRole="button"
            accessibilityState={{ selected }}
            onPress={() => onChange(option.value)}
            style={[
              styles.segment,
              { backgroundColor: selected ? theme.accent : 'transparent' },
            ]}
          >
            <Text
              style={[
                styles.segmentLabel,
                { color: selected ? theme.accentText : theme.muted },
              ]}
            >
              {option.label}
            </Text>
          </Pressable>
        );
      })}
    </View>
  );
}

export function ToggleRow({
  label,
  description,
  value,
  onValueChange,
}: {
  label: string;
  description?: string;
  value: boolean;
  onValueChange: (value: boolean) => void;
}) {
  const theme = useAppTheme();
  return (
    <View style={styles.toggleRow}>
      <View style={styles.toggleText}>
        <Text style={[styles.rowLabel, { color: theme.text }]}>{label}</Text>
        {description ? (
          <Text style={[styles.rowDescription, { color: theme.muted }]}>{description}</Text>
        ) : null}
      </View>
      <Switch
        value={value}
        onValueChange={onValueChange}
        trackColor={{ false: theme.border, true: theme.accent }}
        thumbColor={theme.switchThumb}
        accessibilityLabel={label}
        accessibilityRole="switch"
      />
    </View>
  );
}

export function LabeledInput({
  label,
  value,
  onChangeText,
  placeholder,
  keyboardType,
  multiline = false,
  style,
  editable = true,
  secureTextEntry = false,
}: {
  label?: string;
  value: string;
  onChangeText: (value: string) => void;
  placeholder?: string;
  keyboardType?: KeyboardTypeOptions;
  multiline?: boolean;
  style?: StyleProp<ViewStyle>;
  editable?: boolean;
  secureTextEntry?: boolean;
}) {
  const theme = useAppTheme();
  const [focused, setFocused] = useState(false);
  return (
    <View style={style}>
      {label ? (
        <Text style={[styles.inputLabel, { color: focused ? theme.accent : theme.muted }]}>
          {label}
        </Text>
      ) : null}
      <TextInput
        value={value}
        onChangeText={onChangeText}
        onFocus={() => setFocused(true)}
        onBlur={() => setFocused(false)}
        placeholder={placeholder}
        placeholderTextColor={theme.muted}
        keyboardType={keyboardType}
        multiline={multiline}
        editable={editable}
        secureTextEntry={secureTextEntry}
        autoCapitalize="none"
        autoCorrect={false}
        spellCheck={false}
        selectionColor={theme.accent}
        accessibilityLabel={label}
        style={[
          styles.input,
          multiline && styles.inputMultiline,
          {
            color: theme.text,
            backgroundColor: theme.input,
            borderColor: focused ? theme.focus : theme.border,
          },
        ]}
      />
    </View>
  );
}

export function Pill({
  label,
  tone = 'accent',
}: {
  label: string;
  tone?: 'accent' | 'muted' | 'warning';
}) {
  const theme = useAppTheme();
  const colors =
    tone === 'muted'
      ? { bg: theme.cardAlt, fg: theme.muted }
      : tone === 'warning'
        ? { bg: theme.warningSoft, fg: theme.warningText }
        : { bg: theme.accentSoft, fg: theme.accent };
  return (
    <View style={[styles.pill, { backgroundColor: colors.bg }]}>
      <Text style={[styles.pillLabel, { color: colors.fg }]}>{label}</Text>
    </View>
  );
}

export function Divider() {
  const theme = useAppTheme();
  return <View style={[styles.divider, { backgroundColor: theme.border }]} />;
}

export function CandidateChip({ label, onPress }: { label: string; onPress: () => void }) {
  const theme = useAppTheme();
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel={label}
      onPress={onPress}
      style={({ pressed }) => [
        styles.candidate,
        { backgroundColor: pressed ? theme.accentSoft : theme.card },
      ]}
    >
      <Text style={[styles.candidateText, { color: theme.text }]}>{label}</Text>
    </Pressable>
  );
}

export function EmptyState({
  icon,
  title,
  body,
  action,
}: {
  icon: IconName;
  title: string;
  body?: string;
  action?: ReactNode;
}) {
  const theme = useAppTheme();
  return (
    <View style={styles.emptyState}>
      <View style={[styles.emptyIcon, { backgroundColor: theme.accentSoft }]}>
        <Ionicons name={icon} size={26} color={theme.accent} />
      </View>
      <Text style={[styles.emptyTitle, { color: theme.text }]}>{title}</Text>
      {body ? <Text style={[styles.emptyBody, { color: theme.muted }]}>{body}</Text> : null}
      {action ? <View style={styles.emptyAction}>{action}</View> : null}
    </View>
  );
}

const styles = StyleSheet.create({
  flex: { flex: 1 },
  safe: { flex: 1 },
  scrollContent: { flexGrow: 1 },
  screenContent: {
    width: '100%',
    maxWidth: 760,
    alignSelf: 'center',
    paddingHorizontal: spacing.lg,
    paddingTop: spacing.md,
    paddingBottom: spacing.xxxl,
  },
  pageHeader: { marginBottom: spacing.xl },
  pageHeaderCompact: { marginBottom: spacing.lg },
  eyebrow: {
    fontSize: 11,
    fontWeight: '800',
    letterSpacing: 1.3,
    marginBottom: spacing.xs,
  },
  pageTitle: {
    fontFamily: fonts.display,
    fontSize: 34,
    fontWeight: '700',
    lineHeight: 39,
    letterSpacing: -0.4,
  },
  pageTitleCompact: { fontSize: 28, lineHeight: 33 },
  pageSubtitle: { fontSize: 15.5, lineHeight: 24, marginTop: spacing.sm },
  pageSubtitleCompact: { fontSize: 14.5, lineHeight: 21, marginTop: spacing.xs },
  card: {
    borderWidth: 1,
    borderRadius: radii.lg,
    padding: spacing.lg,
    marginBottom: spacing.md,
  },
  sectionTitle: {
    fontSize: 16,
    fontWeight: '700',
    marginBottom: spacing.sm,
    letterSpacing: -0.1,
  },
  body: { fontSize: 15, lineHeight: 23 },
  button: {
    minHeight: 48,
    borderRadius: radii.md,
    borderWidth: 1,
    paddingHorizontal: spacing.md,
    alignItems: 'center',
    justifyContent: 'center',
    marginVertical: spacing.xxs,
  },
  buttonContent: { flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 8 },
  buttonIcon: { alignItems: 'center', justifyContent: 'center' },
  buttonLabel: { fontSize: 15, fontWeight: '700', letterSpacing: 0.1 },
  iconButton: {
    width: 44,
    height: 44,
    borderRadius: radii.md,
    borderWidth: 1,
    alignItems: 'center',
    justifyContent: 'center',
  },
  segmented: {
    flexDirection: 'row',
    borderWidth: 1,
    borderRadius: radii.md,
    padding: 3,
    gap: 3,
  },
  segment: {
    flex: 1,
    minHeight: 44,
    borderRadius: radii.sm,
    alignItems: 'center',
    justifyContent: 'center',
    paddingHorizontal: 6,
  },
  segmentLabel: { fontSize: 13.5, fontWeight: '600' },
  toggleRow: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: spacing.sm,
    paddingVertical: 10,
  },
  toggleText: { flex: 1 },
  rowLabel: { fontSize: 15.5, fontWeight: '600' },
  rowDescription: { fontSize: 12.5, lineHeight: 18, marginTop: 3 },
  inputLabel: {
    fontSize: 11.5,
    fontWeight: '800',
    marginBottom: 6,
    letterSpacing: 0.6,
    textTransform: 'uppercase',
  },
  input: {
    minHeight: 48,
    borderWidth: 1,
    borderRadius: radii.md,
    paddingHorizontal: 13,
    paddingVertical: 10,
    fontSize: 16,
  },
  inputMultiline: { minHeight: 92, textAlignVertical: 'top' },
  pill: {
    paddingHorizontal: 9,
    paddingVertical: 4,
    borderRadius: radii.pill,
    alignSelf: 'flex-start',
  },
  pillLabel: { fontSize: 11.5, fontWeight: '700' },
  divider: { height: StyleSheet.hairlineWidth, marginVertical: spacing.md },
  candidate: {
    borderRadius: radii.sm,
    paddingHorizontal: 10,
    paddingVertical: 7,
    marginRight: spacing.xs,
    marginBottom: spacing.xs,
  },
  candidateText: { fontSize: 16, fontWeight: '600' },
  emptyState: { alignItems: 'center', paddingVertical: spacing.lg, paddingHorizontal: spacing.md },
  emptyIcon: {
    width: 52,
    height: 52,
    borderRadius: 26,
    alignItems: 'center',
    justifyContent: 'center',
    marginBottom: spacing.sm,
  },
  emptyTitle: { fontSize: 18, fontWeight: '700', textAlign: 'center' },
  emptyBody: { fontSize: 14, lineHeight: 21, textAlign: 'center', marginTop: 6 },
  emptyAction: { marginTop: spacing.md },
});

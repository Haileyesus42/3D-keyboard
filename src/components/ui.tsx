import { Children, Fragment, isValidElement, useState, type ComponentProps, type ReactNode, type Ref } from 'react';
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
  type ScrollViewInstance,
  type StyleProp,
  type TextStyle,
  type ViewStyle,
} from 'react-native';
import { MaterialCommunityIcons } from '@expo/vector-icons';
import { SafeAreaView, type Edge } from 'react-native-safe-area-context';
import { radii, spacing, type } from '@/lib/theme';
import { useAppTheme } from '@/lib/useAppTheme';

export type IconName = ComponentProps<typeof MaterialCommunityIcons>['name'];

export function Icon({ name, size = 22, color }: { name: IconName; size?: number; color: string }) {
  return <MaterialCommunityIcons name={name} size={size} color={color} />;
}

/* ------------------------------------------------------------------ */
/* Page structure                                                      */
/* ------------------------------------------------------------------ */

type ScreenProps = {
  children: ReactNode;
  scroll?: boolean;
  edges?: Edge[];
  contentStyle?: StyleProp<ViewStyle>;
  ref?: Ref<ScrollViewInstance>;
};

export function Screen({ children, scroll = true, edges = ['top'], contentStyle, ref }: ScreenProps) {
  const theme = useAppTheme();
  const content = <View style={[styles.screenContent, contentStyle]}>{children}</View>;
  return (
    <SafeAreaView style={[styles.safe, { backgroundColor: theme.background }]} edges={edges}>
      {scroll ? (
        <ScrollView
          ref={ref}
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

/** Screen title. Top-level screens pass no `onBack`; sub-screens do. */
export function PageHeader({
  title,
  onBack,
  backLabel,
  action,
}: {
  title: string;
  onBack?: () => void;
  backLabel?: string;
  action?: ReactNode;
}) {
  const theme = useAppTheme();
  return (
    <View style={[styles.pageHeader, onBack && styles.pageHeaderWithBack]}>
      {onBack ? (
        <IconButton name="arrow-left" label={backLabel ?? 'Back'} onPress={onBack} tone="text" />
      ) : null}
      <Text
        accessibilityRole="header"
        numberOfLines={1}
        style={[type.title, styles.pageTitle, { color: theme.text }]}
      >
        {title}
      </Text>
      {action ? <View style={styles.pageAction}>{action}</View> : null}
    </View>
  );
}

/**
 * A group of rows under an optional sentence-case label. Rows are separated
 * by hairlines; there is no card around them.
 */
export function Section({
  label,
  children,
  footer,
  style,
  ruled = true,
}: {
  label?: string;
  children: ReactNode;
  footer?: string;
  style?: StyleProp<ViewStyle>;
  ruled?: boolean;
}) {
  const theme = useAppTheme();
  const items = Children.toArray(children).filter(isValidElement);
  return (
    <View style={[styles.section, style]}>
      {label ? (
        <Text accessibilityRole="header" style={[type.label, styles.sectionLabel, { color: theme.muted }]}>
          {label}
        </Text>
      ) : null}
      {items.map((child, index) => (
        <Fragment key={child.key ?? index}>
          {ruled && index > 0 ? <Divider /> : null}
          {child}
        </Fragment>
      ))}
      {footer ? (
        <Text style={[type.caption, styles.sectionFooter, { color: theme.muted }]}>{footer}</Text>
      ) : null}
    </View>
  );
}

export function Divider({ inset = 0 }: { inset?: number }) {
  const theme = useAppTheme();
  return <View style={[styles.divider, { backgroundColor: theme.hairline, marginLeft: inset }]} />;
}

/* ------------------------------------------------------------------ */
/* Text                                                                */
/* ------------------------------------------------------------------ */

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
  return <Text style={[type.secondary, { color: muted ? theme.muted : theme.text }, style]}>{children}</Text>;
}

/* ------------------------------------------------------------------ */
/* Rows                                                                */
/* ------------------------------------------------------------------ */

export function Row({
  title,
  subtitle,
  icon,
  iconColor,
  trailing,
  value,
  chevron = false,
  onPress,
  disabled = false,
  titleStyle,
  accessibilityLabel,
}: {
  title: ReactNode;
  subtitle?: ReactNode;
  icon?: IconName;
  iconColor?: string;
  trailing?: ReactNode;
  value?: string;
  chevron?: boolean;
  onPress?: () => void;
  disabled?: boolean;
  titleStyle?: StyleProp<TextStyle>;
  accessibilityLabel?: string;
}) {
  const theme = useAppTheme();
  const body = (
    <>
      {icon ? (
        <View style={styles.rowIcon}>
          <Icon name={icon} size={22} color={iconColor ?? theme.muted} />
        </View>
      ) : null}
      <View style={styles.rowText}>
        {typeof title === 'string' ? (
          <Text style={[type.body, { color: theme.text }, titleStyle]}>{title}</Text>
        ) : (
          title
        )}
        {subtitle ? (
          typeof subtitle === 'string' ? (
            <Text style={[type.secondary, styles.rowSubtitle, { color: theme.muted }]}>{subtitle}</Text>
          ) : (
            subtitle
          )
        ) : null}
      </View>
      {value ? <Text style={[type.secondary, { color: theme.muted }]}>{value}</Text> : null}
      {trailing}
      {chevron ? <Icon name="chevron-right" size={22} color={theme.muted} /> : null}
    </>
  );
  if (!onPress) return <View style={styles.row}>{body}</View>;
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel={accessibilityLabel}
      accessibilityState={{ disabled }}
      disabled={disabled}
      onPress={onPress}
      android_ripple={{ color: theme.fill }}
      style={({ pressed }) => [
        styles.row,
        styles.rowPressable,
        pressed && { backgroundColor: theme.fill },
        disabled && styles.disabled,
      ]}
    >
      {body}
    </Pressable>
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
    <Pressable
      accessibilityRole="switch"
      accessibilityLabel={label}
      accessibilityState={{ checked: value }}
      onPress={() => onValueChange(!value)}
      style={[styles.row, styles.rowPressable]}
    >
      <View style={styles.rowText}>
        <Text style={[type.body, { color: theme.text }]}>{label}</Text>
        {description ? (
          <Text style={[type.secondary, styles.rowSubtitle, { color: theme.muted }]}>{description}</Text>
        ) : null}
      </View>
      <Switch
        value={value}
        onValueChange={onValueChange}
        trackColor={{ false: theme.switchTrackOff, true: theme.accent }}
        thumbColor={theme.switchThumb}
        importantForAccessibility="no"
      />
    </Pressable>
  );
}

/* ------------------------------------------------------------------ */
/* Controls                                                            */
/* ------------------------------------------------------------------ */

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
  kind?: 'primary' | 'tonal' | 'text' | 'danger';
  disabled?: boolean;
  loading?: boolean;
  icon?: IconName;
  style?: StyleProp<ViewStyle>;
  accessibilityLabel?: string;
}) {
  const theme = useAppTheme();
  const inactive = disabled && !loading;
  const palette = {
    primary: { bg: theme.accent, fg: theme.accentText },
    tonal: { bg: theme.fill, fg: theme.text },
    text: { bg: 'transparent', fg: theme.accent },
    danger: { bg: 'transparent', fg: theme.danger },
  }[kind];
  const bg = inactive && kind !== 'text' && kind !== 'danger' ? theme.fill : palette.bg;
  const fg = inactive ? theme.muted : palette.fg;
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel={accessibilityLabel ?? label}
      accessibilityState={{ disabled: disabled || loading, busy: loading }}
      disabled={disabled || loading}
      onPress={onPress}
      style={({ pressed }) => [
        styles.button,
        kind === 'text' || kind === 'danger' ? styles.buttonText : null,
        { backgroundColor: bg, opacity: pressed ? 0.8 : 1 },
        style,
      ]}
    >
      {loading ? (
        <ActivityIndicator size="small" color={fg} />
      ) : icon ? (
        <Icon name={icon} size={20} color={fg} />
      ) : null}
      <Text numberOfLines={1} style={[type.label, styles.buttonLabel, { color: fg }]}>
        {label}
      </Text>
    </Pressable>
  );
}

export function IconButton({
  name,
  label,
  onPress,
  disabled = false,
  tone = 'muted',
}: {
  name: IconName;
  label: string;
  onPress: () => void;
  disabled?: boolean;
  tone?: 'muted' | 'text' | 'accent';
}) {
  const theme = useAppTheme();
  const color = tone === 'accent' ? theme.accent : tone === 'text' ? theme.text : theme.muted;
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel={label}
      accessibilityState={{ disabled }}
      disabled={disabled}
      onPress={onPress}
      style={({ pressed }) => [
        styles.iconButton,
        pressed && { backgroundColor: theme.fill },
        disabled && styles.disabled,
      ]}
    >
      <Icon name={name} size={24} color={color} />
    </Pressable>
  );
}

export function Segmented<T extends string>({
  options,
  value,
  onChange,
  accessibilityLabel,
}: {
  options: { label: string; value: T }[];
  value: T;
  onChange: (value: T) => void;
  accessibilityLabel?: string;
}) {
  const theme = useAppTheme();
  return (
    <View
      accessibilityRole="radiogroup"
      accessibilityLabel={accessibilityLabel}
      style={[styles.segmented, { borderColor: theme.border }]}
    >
      {options.map((option, index) => {
        const selected = option.value === value;
        return (
          <Pressable
            key={option.value}
            accessibilityRole="radio"
            accessibilityState={{ checked: selected }}
            onPress={() => onChange(option.value)}
            style={[
              styles.segment,
              index > 0 && { borderLeftWidth: 1, borderLeftColor: theme.border },
              selected && { backgroundColor: theme.accentSoft },
            ]}
          >
            {selected ? <Icon name="check" size={16} color={theme.accent} /> : null}
            <Text
              numberOfLines={1}
              style={[type.label, { color: selected ? theme.accent : theme.text }]}
            >
              {option.label}
            </Text>
          </Pressable>
        );
      })}
    </View>
  );
}

export function TextField({
  label,
  value,
  onChangeText,
  placeholder,
  keyboardType,
  multiline = false,
  style,
  inputStyle,
  editable = true,
  autoFocus = false,
  onBlur,
}: {
  label?: string;
  value: string;
  onChangeText: (value: string) => void;
  placeholder?: string;
  keyboardType?: KeyboardTypeOptions;
  multiline?: boolean;
  style?: StyleProp<ViewStyle>;
  inputStyle?: StyleProp<TextStyle>;
  editable?: boolean;
  autoFocus?: boolean;
  onBlur?: () => void;
}) {
  const theme = useAppTheme();
  const [focused, setFocused] = useState(false);
  return (
    <View style={style}>
      {label ? (
        <Text style={[type.label, styles.fieldLabel, { color: theme.muted }]}>{label}</Text>
      ) : null}
      <TextInput
        value={value}
        onChangeText={onChangeText}
        onFocus={() => setFocused(true)}
        onBlur={() => {
          setFocused(false);
          onBlur?.();
        }}
        placeholder={placeholder}
        placeholderTextColor={theme.muted}
        keyboardType={keyboardType}
        multiline={multiline}
        editable={editable}
        autoFocus={autoFocus}
        autoCapitalize="none"
        autoCorrect={false}
        spellCheck={false}
        selectionColor={theme.accent}
        cursorColor={theme.accent}
        accessibilityLabel={label ?? placeholder}
        style={[
          type.body,
          styles.input,
          multiline && styles.inputMultiline,
          {
            color: theme.text,
            backgroundColor: theme.fill,
            borderColor: focused ? theme.accent : 'transparent',
          },
          inputStyle,
        ]}
      />
    </View>
  );
}

export function Tag({ label, tone = 'neutral' }: { label: string; tone?: 'neutral' | 'accent' | 'rubric' }) {
  const theme = useAppTheme();
  const color = tone === 'accent' ? theme.accent : tone === 'rubric' ? theme.rubric : theme.muted;
  return (
    <View style={[styles.tag, { borderColor: tone === 'neutral' ? theme.border : color }]}>
      <Text style={[type.caption, { color }]}>{label}</Text>
    </View>
  );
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
        { borderColor: theme.border, backgroundColor: pressed ? theme.accentSoft : 'transparent' },
      ]}
    >
      <Text style={[type.bodyStrong, { color: theme.text }]}>{label}</Text>
    </Pressable>
  );
}

/** Empty or unavailable content: one line of state and, if useful, one action. */
export function EmptyState({ title, body, action }: { title: string; body?: string; action?: ReactNode }) {
  const theme = useAppTheme();
  return (
    <View style={styles.emptyState}>
      <Text style={[type.bodyStrong, { color: theme.text }]}>{title}</Text>
      {body ? <Text style={[type.secondary, styles.emptyBody, { color: theme.muted }]}>{body}</Text> : null}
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
    maxWidth: 640,
    alignSelf: 'center',
    paddingHorizontal: spacing.md,
    paddingBottom: spacing.xl,
  },
  pageHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    minHeight: 64,
    paddingTop: spacing.xs,
  },
  pageHeaderWithBack: { marginLeft: -spacing.sm, gap: spacing.xxs },
  pageTitle: { flex: 1 },
  pageAction: { marginRight: -spacing.sm, flexDirection: 'row', alignItems: 'center' },
  section: { marginTop: spacing.lg },
  sectionLabel: { marginBottom: spacing.xxs },
  sectionFooter: { marginTop: spacing.xs },
  divider: { height: StyleSheet.hairlineWidth },
  row: {
    flexDirection: 'row',
    alignItems: 'center',
    minHeight: 56,
    paddingVertical: spacing.xs,
    gap: spacing.md,
  },
  rowPressable: { marginHorizontal: -spacing.md, paddingHorizontal: spacing.md },
  rowIcon: { width: 24, alignItems: 'center' },
  rowText: { flex: 1 },
  rowSubtitle: { marginTop: 2 },
  disabled: { opacity: 0.4 },
  button: {
    minHeight: 48,
    borderRadius: radii.md,
    paddingHorizontal: spacing.lg,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: spacing.xs,
  },
  buttonText: { paddingHorizontal: spacing.sm, minHeight: 48 },
  buttonLabel: { fontSize: 15 },
  iconButton: {
    width: 48,
    height: 48,
    borderRadius: 24,
    alignItems: 'center',
    justifyContent: 'center',
  },
  segmented: {
    flexDirection: 'row',
    borderWidth: 1,
    borderRadius: radii.md,
    overflow: 'hidden',
  },
  segment: {
    flex: 1,
    minHeight: 44,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 4,
    paddingHorizontal: spacing.xs,
  },
  fieldLabel: { marginBottom: spacing.xs },
  input: {
    minHeight: 52,
    borderWidth: 2,
    borderRadius: radii.md,
    paddingHorizontal: spacing.sm,
    paddingVertical: 12,
  },
  inputMultiline: { minHeight: 112, textAlignVertical: 'top' },
  tag: {
    borderWidth: 1,
    borderRadius: radii.pill,
    paddingHorizontal: spacing.xs,
    paddingVertical: 2,
    alignSelf: 'center',
  },
  candidate: {
    borderWidth: 1,
    borderRadius: radii.sm,
    paddingHorizontal: spacing.sm,
    minHeight: 44,
    justifyContent: 'center',
  },
  emptyState: { paddingVertical: spacing.lg },
  emptyBody: { marginTop: spacing.xxs },
  emptyAction: { marginTop: spacing.sm, alignItems: 'flex-start' },
});

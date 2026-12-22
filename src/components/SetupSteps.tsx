import { StyleSheet, Text, View } from 'react-native';
import { Button, Icon } from '@/components/ui';
import { useI18n } from '@/i18n';
import type { KeyboardStatus } from '@/lib/core';
import { CoreEngine } from '@/lib/core';
import { spacing, type } from '@/lib/theme';
import { useAppTheme } from '@/lib/useAppTheme';

/** One setup step. The current step carries the rubric mark; done steps are ticked. */
function Step({
  index,
  title,
  hint,
  done,
  current,
}: {
  index: number;
  title: string;
  hint: string;
  done: boolean;
  current: boolean;
}) {
  const theme = useAppTheme();
  return (
    <View style={styles.step} accessible accessibilityState={{ checked: done }}>
      <View
        style={[
          styles.mark,
          { borderColor: done ? theme.accent : current ? theme.rubric : theme.border },
          done && { backgroundColor: theme.accent },
        ]}
      >
        {done ? (
          <Icon name="check" size={16} color={theme.accentText} />
        ) : (
          <Text style={[type.label, { color: current ? theme.rubric : theme.muted }]}>{index}</Text>
        )}
      </View>
      <View style={styles.text}>
        <Text style={[type.bodyStrong, { color: done ? theme.muted : theme.text }]}>{title}</Text>
        {!done ? <Text style={[type.secondary, { color: theme.muted }]}>{hint}</Text> : null}
      </View>
    </View>
  );
}

/**
 * The two-step keyboard setup with a single button for whichever step is
 * next. Renders nothing once both steps are done.
 */
export function SetupSteps({ status, onAction }: { status: KeyboardStatus; onAction: () => void }) {
  const { t } = useI18n();
  if (status.enabled && status.selected) return null;
  const run = () => {
    if (status.enabled) CoreEngine.showKeyboardPicker();
    else CoreEngine.openKeyboardSettings();
    onAction();
  };
  return (
    <View style={styles.steps}>
      <Step
        index={1}
        title={t('home.stepEnable')}
        hint={t('home.stepEnableHint')}
        done={status.enabled}
        current={!status.enabled}
      />
      <Step
        index={2}
        title={t('home.stepSelect')}
        hint={t('home.stepSelectHint')}
        done={status.selected}
        current={status.enabled && !status.selected}
      />
      <Button
        label={status.enabled ? t('home.selectAction') : t('home.enableAction')}
        icon={status.enabled ? 'keyboard-outline' : 'toggle-switch-outline'}
        onPress={run}
        style={styles.button}
      />
    </View>
  );
}

const styles = StyleSheet.create({
  steps: { gap: spacing.md },
  step: { flexDirection: 'row', alignItems: 'flex-start', gap: spacing.md },
  mark: {
    width: 28,
    height: 28,
    borderRadius: 14,
    borderWidth: 2,
    alignItems: 'center',
    justifyContent: 'center',
  },
  text: { flex: 1, gap: 2 },
  button: { marginTop: spacing.xxs },
});

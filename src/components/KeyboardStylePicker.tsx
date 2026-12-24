import { Pressable, StyleSheet, Text, View } from 'react-native';
import { Icon } from '@/components/ui';
import type { KeyboardStyle } from '@/lib/core';
import { radii, spacing, type } from '@/lib/theme';
import { useAppTheme } from '@/lib/useAppTheme';

type Option = { value: KeyboardStyle; label: string };

/** Colours of the mini keyboard drawn in each tile; mirrors KeyboardPalette.kt. */
function previewColors(style: KeyboardStyle, dark: boolean) {
  if (style === 'genna') {
    return { ground: '#2C1E18', key: '#4C382D', edge: '#1A110D', fn: '#782B23', fnEdge: '#35100C', ink: '#F3E3CB', fnInk: '#FAE7CF' };
  }
  if (dark) {
    return style === 'raised'
      ? { ground: '#151816', key: '#353A36', edge: '#0B0D0C', fn: '#272B28', fnEdge: '#070808', ink: '#F1F2EF', fnInk: '#F1F2EF' }
      : { ground: '#1A1D1B', key: '#2E322F', edge: '#2E322F', fn: '#242725', fnEdge: '#242725', ink: '#F1F2EF', fnInk: '#F1F2EF' };
  }
  return style === 'raised'
    ? { ground: '#C7CCC7', key: '#DCDFDB', edge: '#9AA29C', fn: '#B3BAB4', fnEdge: '#7F8781', ink: '#121513', fnInk: '#121513' }
    : { ground: '#E9EBE8', key: '#FFFFFF', edge: '#FFFFFF', fn: '#D3D7D4', fnEdge: '#D3D7D4', ink: '#121513', fnInk: '#121513' };
}

function MiniKey({ label, face, edge, ink, depth }: { label: string; face: string; edge: string; ink: string; depth: number }) {
  return (
    <View style={[styles.key, { backgroundColor: face, borderBottomColor: edge, borderBottomWidth: depth }]}>
      <Text style={[styles.keyLabel, { color: ink }]}>{label}</Text>
    </View>
  );
}

function Preview({ style, dark }: { style: KeyboardStyle; dark: boolean }) {
  const c = previewColors(style, dark);
  const depth = style === 'default' ? 0 : 3;
  return (
    <View style={[styles.preview, { backgroundColor: c.ground }]}>
      {style === 'genna' ? (
        <View style={styles.tibeb}>
          {Array.from({ length: 7 }, (_, i) => (
            <View key={i} style={styles.diamond} />
          ))}
        </View>
      ) : null}
      <View style={styles.keys}>
        <MiniKey label="ሰ" face={c.key} edge={c.edge} ink={c.ink} depth={depth} />
        <MiniKey label="ላ" face={c.key} edge={c.edge} ink={c.ink} depth={depth} />
        <MiniKey label="ም" face={c.fn} edge={c.fnEdge} ink={c.fnInk} depth={depth} />
      </View>
    </View>
  );
}

export function KeyboardStylePicker({
  label,
  value,
  options,
  onChange,
}: {
  label: string;
  value: KeyboardStyle;
  options: Option[];
  onChange: (value: KeyboardStyle) => void;
}) {
  const theme = useAppTheme();
  return (
    <View style={styles.field}>
      <Text style={[type.body, { color: theme.text }]}>{label}</Text>
      <View style={styles.row} accessibilityRole="radiogroup" accessibilityLabel={label}>
        {options.map((option) => {
          const selected = option.value === value;
          return (
            <Pressable
              key={option.value}
              accessibilityRole="radio"
              accessibilityState={{ selected }}
              accessibilityLabel={option.label}
              onPress={() => onChange(option.value)}
              style={({ pressed }) => [
                styles.tile,
                { borderColor: selected ? theme.accent : theme.hairline, opacity: pressed ? 0.85 : 1 },
                selected && styles.tileSelected,
              ]}
            >
              <Preview style={option.value} dark={theme.dark} />
              <View style={styles.caption}>
                {selected ? <Icon name="check" size={16} color={theme.accent} /> : null}
                <Text style={[type.label, { color: selected ? theme.text : theme.muted }]} numberOfLines={1}>
                  {option.label}
                </Text>
              </View>
            </Pressable>
          );
        })}
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  field: { gap: spacing.sm, paddingVertical: spacing.sm },
  row: { flexDirection: 'row', gap: spacing.xs },
  tile: { flex: 1, borderWidth: 1, borderRadius: radii.md, overflow: 'hidden' },
  tileSelected: { borderWidth: 2 },
  preview: { height: 56, justifyContent: 'center' },
  tibeb: {
    position: 'absolute',
    top: 0,
    left: 0,
    right: 0,
    height: 8,
    backgroundColor: '#3A2A20',
    borderTopWidth: 1,
    borderBottomWidth: 1,
    borderColor: '#3E7F57',
    flexDirection: 'row',
    justifyContent: 'space-around',
    alignItems: 'center',
    overflow: 'hidden',
  },
  diamond: { width: 4, height: 4, backgroundColor: '#B9503F', transform: [{ rotate: '45deg' }] },
  keys: { flexDirection: 'row', gap: 3, paddingHorizontal: 6, paddingTop: 6 },
  key: { flex: 1, height: 30, borderRadius: 6, alignItems: 'center', justifyContent: 'center' },
  keyLabel: { fontSize: 15, lineHeight: 20 },
  caption: { flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 4, minHeight: 36 },
});

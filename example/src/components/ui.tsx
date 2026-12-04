import * as React from 'react';
import {
  ActivityIndicator,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  View,
  type StyleProp,
  type ViewStyle,
} from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { radius, space, type, useColors } from '../theme';
import { outcomeJson, type Outcome } from '../call';

export function Screen({
  title,
  subtitle,
  children,
  testID,
}: {
  title: string;
  subtitle?: string;
  children: React.ReactNode;
  testID?: string;
}) {
  const c = useColors();
  const insets = useSafeAreaInsets();
  return (
    <ScrollView
      testID={testID}
      style={{ backgroundColor: c.background }}
      contentContainerStyle={[
        styles.screen,
        { paddingTop: insets.top + space.lg },
      ]}
    >
      <Text style={[type.title, { color: c.ink }]}>{title}</Text>
      {subtitle ? (
        <Text style={[type.body, { color: c.inkMuted }]}>{subtitle}</Text>
      ) : null}
      {children}
    </ScrollView>
  );
}

export function Card({
  title,
  children,
  style,
}: {
  title?: string;
  children: React.ReactNode;
  style?: StyleProp<ViewStyle>;
}) {
  const c = useColors();
  return (
    <View
      style={[
        styles.card,
        { backgroundColor: c.surface, borderColor: c.line },
        style,
      ]}
    >
      {title ? (
        <Text style={[type.heading, { color: c.ink }]}>{title}</Text>
      ) : null}
      {children}
    </View>
  );
}

export function Body({
  children,
  muted,
  testID,
}: {
  children: React.ReactNode;
  muted?: boolean;
  testID?: string;
}) {
  const c = useColors();
  return (
    <Text
      testID={testID}
      style={[type.body, { color: muted ? c.inkMuted : c.ink }]}
    >
      {children}
    </Text>
  );
}

export function Button({
  label,
  onPress,
  testID,
  variant = 'primary',
  disabled,
  busy,
}: {
  label: string;
  onPress: () => void;
  testID?: string;
  variant?: 'primary' | 'secondary' | 'danger';
  disabled?: boolean;
  busy?: boolean;
}) {
  const c = useColors();
  const filled = variant === 'primary';
  const fg = filled ? c.onAccent : variant === 'danger' ? c.fail : c.accent;
  return (
    <Pressable
      testID={testID}
      accessibilityRole="button"
      accessibilityLabel={label}
      accessibilityState={{ disabled: disabled || busy, busy }}
      disabled={disabled || busy}
      onPress={onPress}
      style={({ pressed }) => [
        styles.button,
        filled
          ? { backgroundColor: c.accent }
          : { borderColor: c.line, backgroundColor: c.surface },
        (pressed || disabled) && styles.dimmed,
      ]}
    >
      {busy ? <ActivityIndicator size="small" color={fg} /> : null}
      <Text style={[type.label, { color: fg }]}>{label}</Text>
    </Pressable>
  );
}

export function ButtonRow({ children }: { children: React.ReactNode }) {
  return <View style={styles.buttonRow}>{children}</View>;
}

export type Status = 'pass' | 'fail' | 'unsupported' | 'running' | 'idle';

const STATUS_TEXT: Record<Status, string> = {
  pass: 'Pass',
  fail: 'Fail',
  unsupported: 'Not supported',
  running: 'Running',
  idle: 'Not run',
};

export function Pill({
  status,
  label,
  testID,
}: {
  status: Status;
  label?: string;
  testID?: string;
}) {
  const c = useColors();
  const [fg, bg] = {
    pass: [c.pass, c.passSoft],
    fail: [c.fail, c.failSoft],
    unsupported: [c.warn, c.warnSoft],
    running: [c.accent, c.surfaceMuted],
    idle: [c.inkMuted, c.surfaceMuted],
  }[status];
  const text = label ?? STATUS_TEXT[status];
  return (
    <View
      testID={testID}
      accessibilityLabel={text}
      style={[styles.pill, { backgroundColor: bg }]}
    >
      <Text style={[type.caption, styles.pillText, { color: fg }]}>{text}</Text>
    </View>
  );
}

const COLLAPSED_LINES = 14;

export function JsonView({
  value,
  testID,
}: {
  value: unknown;
  testID?: string;
}) {
  const c = useColors();
  const [expanded, setExpanded] = React.useState(false);
  const lines = React.useMemo(
    () => (JSON.stringify(value, null, 2) ?? 'undefined').split('\n'),
    [value]
  );
  const long = lines.length > COLLAPSED_LINES;
  const shown = expanded || !long ? lines : lines.slice(0, COLLAPSED_LINES);
  return (
    <View
      style={[styles.json, { backgroundColor: c.code, borderColor: c.line }]}
    >
      <Text testID={testID} selectable style={[type.mono, { color: c.ink }]}>
        {shown.join('\n')}
      </Text>
      {long ? (
        <Pressable
          accessibilityRole="button"
          onPress={() => setExpanded((e) => !e)}
          style={styles.jsonToggle}
        >
          <Text style={[type.label, { color: c.accent }]}>
            {expanded ? 'Show less' : `Show all ${lines.length} lines`}
          </Text>
        </Pressable>
      ) : null}
    </View>
  );
}

// The latest result of an action: a status pill, timing, and the raw JSON.
export function OutcomeView({
  title,
  outcome,
  testID,
}: {
  title: string;
  outcome: Outcome;
  testID?: string;
}) {
  const c = useColors();
  return (
    <View style={styles.outcome} testID={testID}>
      <View style={styles.outcomeHead}>
        <Text style={[type.label, styles.flex, { color: c.ink }]}>{title}</Text>
        <Text style={[type.caption, { color: c.inkMuted }]}>
          {outcome.ms} ms
        </Text>
        <Pill
          status={outcome.ok ? 'pass' : 'fail'}
          label={outcome.ok ? 'Resolved' : outcome.code}
        />
      </View>
      <JsonView value={outcomeJson(outcome)} />
    </View>
  );
}

const styles = StyleSheet.create({
  screen: {
    paddingHorizontal: space.lg,
    paddingBottom: space.xxl,
    gap: space.lg,
  },
  card: {
    borderRadius: radius.lg,
    borderWidth: StyleSheet.hairlineWidth,
    padding: space.lg,
    gap: space.md,
  },
  button: {
    minHeight: 44,
    paddingHorizontal: space.lg,
    borderRadius: radius.md,
    borderWidth: StyleSheet.hairlineWidth,
    borderColor: 'transparent',
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: space.sm,
  },
  dimmed: { opacity: 0.55 },
  buttonRow: { flexDirection: 'row', flexWrap: 'wrap', gap: space.sm },
  pill: {
    borderRadius: radius.pill,
    paddingHorizontal: space.sm,
    paddingVertical: 2,
    alignSelf: 'flex-start',
  },
  pillText: { fontWeight: '600' },
  json: {
    borderRadius: radius.md,
    borderWidth: StyleSheet.hairlineWidth,
    padding: space.md,
  },
  jsonToggle: { paddingTop: space.sm },
  outcome: { gap: space.sm },
  outcomeHead: { flexDirection: 'row', alignItems: 'center', gap: space.sm },
  flex: { flex: 1 },
});

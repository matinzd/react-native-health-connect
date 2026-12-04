import * as React from 'react';
import { StyleSheet, Text, View } from 'react-native';
import { initialize } from 'react-native-health-connect';
import { call } from '../call';
import { Body, Button, ButtonRow, Card, Pill, Screen } from '../components/ui';
import { RECORD_TYPES } from '../samples/records';
import { STEPS, idleRows, runType, type Row, type StepResult } from '../runAll';
import { space, type, useColors, type Colors } from '../theme';

export function RunAllScreen() {
  const c = useColors();
  const [rows, setRows] = React.useState<Row[]>(idleRows);
  const [running, setRunning] = React.useState(false);
  const [failedOnly, setFailedOnly] = React.useState(false);
  const [setupError, setSetupError] = React.useState<string>();
  const [totalMs, setTotalMs] = React.useState<number>();

  const start = async () => {
    setRunning(true);
    setSetupError(undefined);
    setTotalMs(undefined);
    setRows(idleRows());
    const started = Date.now();
    const init = await call(() => initialize());
    if (!init.ok) {
      setSetupError(`initialize failed: ${init.code} ${init.message}`);
      setRunning(false);
      return;
    }
    console.log(`[RunAll] start ${RECORD_TYPES.length} types`);
    for (const [i, recordType] of RECORD_TYPES.entries()) {
      setRows((r) =>
        r.map((row, j) => (j === i ? { ...row, status: 'running' } : row))
      );
      const result = await runType(recordType);
      console.log(
        `[RunAll] ${recordType} ${result.status.toUpperCase()} ${result.ms}ms ${
          result.error?.replace(/\n/g, ' | ') ?? ''
        }`
      );
      setRows((r) => r.map((row, j) => (j === i ? result : row)));
    }
    const ms = Date.now() - started;
    console.log(`[RunAll] done ${ms}ms`);
    setTotalMs(ms);
    setRunning(false);
  };

  const done = rows.filter((r) => r.status === 'pass' || r.status === 'fail');
  const passed = done.filter((r) => r.status === 'pass').length;
  const failed = done.length - passed;
  const summary = `Passed ${passed}, failed ${failed}, total ${rows.length}`;
  const state = running
    ? `Running ${done.length + 1} of ${rows.length}`
    : totalMs !== undefined
    ? `Done in ${(totalMs / 1000).toFixed(1)} s`
    : 'Not run';
  // Failures first, then the original order.
  const shown = (failedOnly ? rows.filter((r) => r.status === 'fail') : rows)
    .slice()
    .sort((a, b) => Number(b.status === 'fail') - Number(a.status === 'fail'));

  return (
    <Screen
      title="Run all"
      subtitle="Insert, read, read by id, aggregate and delete a sample of every record type, one after another."
      testID="screen-runall"
    >
      <Card>
        <View
          style={styles.summary}
          testID="runall-summary"
          accessibilityLabel={`${state}. ${summary}`}
        >
          <Text style={[type.heading, styles.flex, { color: c.ink }]}>
            {summary}
          </Text>
          <Pill
            testID="runall-state"
            status={
              running
                ? 'running'
                : failed > 0
                ? 'fail'
                : done.length
                ? 'pass'
                : 'idle'
            }
            label={state}
          />
        </View>
        {setupError ? <Body>{setupError}</Body> : null}
        <ButtonRow>
          <Button
            label={running ? 'Running' : 'Run all'}
            testID="runall-start"
            busy={running}
            onPress={start}
          />
          <Button
            label={failedOnly ? 'Show all rows' : 'Show failures only'}
            variant="secondary"
            testID="runall-filter-failed"
            onPress={() => setFailedOnly((f) => !f)}
          />
        </ButtonRow>
        <Text style={[type.caption, { color: c.inkMuted }]}>
          Grant all permissions on the Status screen first. A dash means the
          step did not run or does not apply: insert failed, so the steps that
          need the inserted record were skipped, or the type does not aggregate
          and the native side rejected it correctly. Each line is also logged to
          logcat with the prefix [RunAll].
        </Text>
      </Card>

      <Card style={styles.table}>
        <View style={[styles.tr, { borderColor: c.line }]}>
          <Text style={[type.caption, styles.name, { color: c.inkMuted }]}>
            Type
          </Text>
          {STEPS.map((s) => (
            <Text
              key={s.key}
              style={[type.caption, styles.cell, { color: c.inkMuted }]}
            >
              {s.short}
            </Text>
          ))}
          <Text style={[type.caption, styles.ms, { color: c.inkMuted }]}>
            ms
          </Text>
        </View>
        {shown.map((row) => (
          <ResultRow key={row.recordType} row={row} c={c} />
        ))}
      </Card>
    </Screen>
  );
}

function ResultRow({ row, c }: { row: Row; c: Colors }) {
  const glyph = (s?: StepResult) =>
    s === 'pass'
      ? { t: '✓', color: c.pass }
      : s === 'fail'
      ? { t: '✗', color: c.fail }
      : s === 'na'
      ? { t: '–', color: c.warn }
      : { t: '·', color: c.inkMuted };
  const failedSteps = STEPS.filter((s) => row.steps[s.key] === 'fail')
    .map((s) => s.key)
    .join(', ');
  return (
    <View
      testID={`runall-row-${row.recordType}`}
      accessibilityLabel={`${row.recordType}: ${row.status}${
        failedSteps ? ` at ${failedSteps}` : ''
      }`}
      style={[
        styles.trWrap,
        { borderColor: c.line },
        row.status === 'fail' && { backgroundColor: c.failSoft },
      ]}
    >
      <View style={styles.trInner}>
        <Text
          numberOfLines={1}
          style={[
            type.caption,
            styles.name,
            styles.nameText,
            { color: row.status === 'fail' ? c.fail : c.ink },
          ]}
        >
          {row.status === 'running' ? '▸ ' : ''}
          {row.recordType}
        </Text>
        {STEPS.map((s) => {
          const g = glyph(row.steps[s.key]);
          return (
            <Text
              key={s.key}
              style={[type.label, styles.cell, { color: g.color }]}
            >
              {g.t}
            </Text>
          );
        })}
        <Text style={[type.caption, styles.ms, { color: c.inkMuted }]}>
          {row.ms ?? ''}
        </Text>
      </View>
      {row.error ? (
        <Text
          testID={`runall-error-${row.recordType}`}
          selectable
          style={[type.mono, styles.error, { color: c.fail }]}
        >
          {row.error}
        </Text>
      ) : null}
    </View>
  );
}

const styles = StyleSheet.create({
  summary: { flexDirection: 'row', alignItems: 'center', gap: space.sm },
  flex: { flex: 1 },
  table: { paddingHorizontal: space.sm, paddingVertical: space.xs, gap: 0 },
  tr: {
    flexDirection: 'row',
    paddingVertical: 6,
    paddingHorizontal: space.xs,
    borderBottomWidth: StyleSheet.hairlineWidth,
  },
  trWrap: {
    paddingVertical: 6,
    paddingHorizontal: space.xs,
    borderBottomWidth: StyleSheet.hairlineWidth,
  },
  trInner: { flexDirection: 'row', alignItems: 'center' },
  name: { flex: 1, paddingRight: space.xs },
  nameText: { fontWeight: '600' },
  error: { fontSize: 11, lineHeight: 15, marginTop: 2 },
  cell: { width: 22, textAlign: 'center' },
  ms: { width: 40, textAlign: 'right', fontVariant: ['tabular-nums'] },
});

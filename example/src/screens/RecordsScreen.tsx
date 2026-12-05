import * as React from 'react';
import { BackHandler, Pressable, StyleSheet, Text } from 'react-native';
import {
  deleteRecordsByTimeRange,
  deleteRecordsByUuids,
  insertRecords,
  readRecord,
  readRecords,
  requestExerciseRoute,
  type HealthConnectRecord,
  type RecordType,
} from 'react-native-health-connect';
import { aggregate, groupByDuration, groupByPeriod } from '../actions';
import { call, type Outcome } from '../call';
import {
  Body,
  Button,
  ButtonRow,
  Card,
  JsonView,
  OutcomeView,
  Screen,
} from '../components/ui';
import {
  CATEGORIES,
  RECORD_TYPES,
  RECORDS,
  isAggregable,
  lastDays,
  makeSample,
  windowFor,
} from '../samples/records';
import { space, type, useColors } from '../theme';

export function RecordsScreen() {
  const [selected, setSelected] = React.useState<RecordType>();
  // Ids and samples inserted in this session, per type, so readRecord and
  // the deletes have something to work on.
  const [inserted, setInserted] = React.useState<
    Partial<Record<RecordType, { id: string; record: HealthConnectRecord }[]>>
  >({});

  React.useEffect(() => {
    if (!selected) return;
    const sub = BackHandler.addEventListener('hardwareBackPress', () => {
      setSelected(undefined);
      return true;
    });
    return () => sub.remove();
  }, [selected]);

  if (selected) {
    return (
      <RecordDetail
        recordType={selected}
        inserted={inserted[selected] ?? []}
        onInserted={(id, record) =>
          setInserted((all) => ({
            ...all,
            [selected]: [...(all[selected] ?? []), { id, record }],
          }))
        }
        onDeleted={(ids) =>
          setInserted((all) => ({
            ...all,
            [selected]: (all[selected] ?? []).filter(
              (r) => !ids.includes(r.id)
            ),
          }))
        }
        onBack={() => setSelected(undefined)}
      />
    );
  }

  return (
    <Screen
      title="Record types"
      subtitle={`All ${RECORD_TYPES.length} types in the RecordType union. Open one to insert, read, aggregate and delete a sample.`}
      testID="screen-records"
    >
      {CATEGORIES.map((category) => (
        <Card key={category} title={category}>
          {RECORD_TYPES.filter((t) => RECORDS[t].category === category).map(
            (t) => (
              <CatalogueRow
                key={t}
                recordType={t}
                count={inserted[t]?.length ?? 0}
                onPress={() => setSelected(t)}
              />
            )
          )}
        </Card>
      ))}
    </Screen>
  );
}

function CatalogueRow({
  recordType,
  count,
  onPress,
}: {
  recordType: RecordType;
  count: number;
  onPress: () => void;
}) {
  const c = useColors();
  return (
    <Pressable
      testID={`record-${recordType}`}
      accessibilityRole="button"
      accessibilityLabel={recordType}
      onPress={onPress}
      style={({ pressed }) => [
        styles.row,
        { borderColor: c.line },
        pressed && { backgroundColor: c.surfaceMuted },
      ]}
    >
      <Text style={[type.body, styles.flex, { color: c.ink }]}>
        {recordType}
      </Text>
      {count > 0 ? (
        <Text style={[type.caption, { color: c.inkMuted }]}>
          {count} inserted
        </Text>
      ) : null}
      <Text style={[type.caption, { color: c.inkMuted }]}>
        {isAggregable(recordType) ? 'Aggregates' : 'No aggregation'}
      </Text>
      <Text style={[type.heading, { color: c.inkMuted }]}>›</Text>
    </Pressable>
  );
}

type Results = { title: string; outcome: Outcome }[];

function RecordDetail({
  recordType,
  inserted,
  onInserted,
  onDeleted,
  onBack,
}: {
  recordType: RecordType;
  inserted: { id: string; record: HealthConnectRecord }[];
  onInserted: (id: string, record: HealthConnectRecord) => void;
  onDeleted: (ids: string[]) => void;
  onBack: () => void;
}) {
  const c = useColors();
  const [results, setResults] = React.useState<Results>([]);
  const [pending, setPending] = React.useState<string>();
  const preview = React.useMemo(() => makeSample(recordType), [recordType]);
  const latest = inserted[inserted.length - 1];
  const aggregable = isAggregable(recordType);

  const run = async (title: string, fn: () => unknown) => {
    const outcome = await call(fn);
    // Newest result first.
    setResults((r) => [{ title, outcome }, ...r].slice(0, 12));
    return outcome;
  };

  const actions: {
    id: string;
    label: string;
    fn: () => Promise<unknown>;
    needsId?: boolean;
  }[] = [
    {
      id: 'insert',
      label: 'Insert sample',
      fn: async () => {
        const record = makeSample(recordType);
        const outcome = await run('insertRecords', () =>
          insertRecords([record])
        );
        const id = outcome.ok ? (outcome.value as string[])[0] : undefined;
        if (id) onInserted(id, record);
      },
    },
    {
      id: 'read',
      label: 'Read last 7 days',
      fn: () =>
        run('readRecords', () =>
          readRecords(recordType, {
            timeRangeFilter: lastDays(7),
            pageSize: 20,
          })
        ),
    },
    {
      id: 'read-one',
      label: 'Read latest by id',
      needsId: true,
      fn: () => run('readRecord', () => readRecord(recordType, latest!.id)),
    },
    {
      id: 'aggregate',
      label: 'Aggregate',
      fn: () =>
        run('aggregateRecord', () => aggregate(recordType, lastDays(7))),
    },
    {
      id: 'by-duration',
      label: 'Group by duration',
      fn: () =>
        run('aggregateGroupByDuration (1 day)', () =>
          groupByDuration(recordType, lastDays(7))
        ),
    },
    {
      id: 'by-period',
      label: 'Group by period',
      fn: () =>
        run('aggregateGroupByPeriod (1 day)', () =>
          groupByPeriod(recordType, lastDays(7))
        ),
    },
    {
      id: 'delete-id',
      label: 'Delete latest by id',
      needsId: true,
      fn: async () => {
        const id = latest!.id;
        const outcome = await run('deleteRecordsByUuids', () =>
          deleteRecordsByUuids(recordType, [id], [])
        );
        if (outcome.ok) onDeleted([id]);
      },
    },
    {
      id: 'delete-range',
      label: 'Delete latest by time range',
      needsId: true,
      fn: async () => {
        const outcome = await run('deleteRecordsByTimeRange', () =>
          deleteRecordsByTimeRange(recordType, windowFor(latest!.record))
        );
        if (outcome.ok) onDeleted([latest!.id]);
      },
    },
  ];

  if (recordType === 'ExerciseSession') {
    actions.push(
      {
        id: 'route',
        label: 'Request exercise route',
        needsId: true,
        fn: () =>
          run('requestExerciseRoute', () => requestExerciseRoute(latest!.id)),
      },
      {
        id: 'linked-plan',
        label: 'Insert linked to plan',
        fn: async () => {
          const plan = makeSample('PlannedExerciseSession');
          const session = makeSample('ExerciseSession');
          let planId: string | undefined;
          let sessionId: string | undefined;
          const outcome = await run(
            'insertRecords (linked to plan)',
            async () => {
              [planId] = await insertRecords([plan]);
              [sessionId] = await insertRecords([
                { ...session, plannedExerciseSessionId: planId },
              ]);
              const [readSession, readPlan] = await Promise.all([
                readRecord('ExerciseSession', sessionId!),
                readRecord('PlannedExerciseSession', planId!),
              ]);
              return {
                planId,
                sessionId,
                plannedExerciseSessionId: readSession.plannedExerciseSessionId,
                completedExerciseSessionId: readPlan.completedExerciseSessionId,
              };
            }
          );
          if (outcome.ok && sessionId) {
            onInserted(sessionId, {
              ...session,
              plannedExerciseSessionId: planId,
            });
          }
        },
      }
    );
  }

  return (
    <Screen
      title={recordType}
      subtitle={`${RECORDS[recordType].category}. ${
        aggregable
          ? 'Supports aggregation.'
          : 'Does not support aggregation. The aggregate actions should fail with AGGREGATION_NOT_SUPPORTED.'
      }`}
      testID={`screen-record-${recordType}`}
    >
      <Pressable
        testID="records-back"
        accessibilityRole="button"
        accessibilityLabel="All record types"
        onPress={onBack}
        style={styles.back}
      >
        <Text style={[type.label, { color: c.accent }]}>
          ‹ All record types
        </Text>
      </Pressable>

      <Card title="Actions">
        <Body muted>
          {latest
            ? `Latest inserted id: ${latest.id}`
            : 'Insert a sample to enable the actions that need an id.'}
        </Body>
        <ButtonRow>
          {actions.map((a) => (
            <Button
              key={a.id}
              testID={`action-${a.id}`}
              label={a.label}
              variant={a.id === 'insert' ? 'primary' : 'secondary'}
              disabled={(a.needsId && !latest) || pending !== undefined}
              busy={pending === a.id}
              onPress={async () => {
                setPending(a.id);
                await a.fn();
                setPending(undefined);
              }}
            />
          ))}
        </ButtonRow>
      </Card>

      {results.length > 0 ? (
        <Card title="Results">
          {results.map((r, i) => (
            <OutcomeView
              key={`${results.length - i}`}
              title={r.title}
              outcome={r.outcome}
              testID={i === 0 ? 'record-result-latest' : undefined}
            />
          ))}
        </Card>
      ) : null}

      <Card title="Sample record">
        <Body muted>
          A fresh copy of this record is inserted each time. It is typed against
          the library's record interface.
        </Body>
        <JsonView value={preview} />
      </Card>
    </Screen>
  );
}

const styles = StyleSheet.create({
  row: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: space.sm,
    minHeight: 44,
    borderTopWidth: StyleSheet.hairlineWidth,
  },
  flex: { flex: 1 },
  back: { paddingVertical: space.xs },
});

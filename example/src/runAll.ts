import {
  deleteRecordsByUuids,
  insertRecords,
  readRecord,
  readRecords,
  type RecordType,
} from 'react-native-health-connect';
import { aggregate, groupByDuration, groupByPeriod } from './actions';
import { call, type Outcome } from './call';
import {
  RECORD_TYPES,
  isAggregable,
  makeSample,
  windowFor,
} from './samples/records';

// The smoke test for one record type: insert, read, read by id, the three
// aggregate calls and delete. Kept free of UI so it can be unit tested.
export const STEPS = [
  { key: 'insert', short: 'Ins' },
  { key: 'read', short: 'Read' },
  { key: 'readOne', short: 'Id' },
  { key: 'aggregate', short: 'Agg' },
  { key: 'duration', short: 'Dur' },
  { key: 'period', short: 'Per' },
  { key: 'delete', short: 'Del' },
] as const;

export type StepKey = (typeof STEPS)[number]['key'];
// 'na' means the step does not apply: aggregation on a non-aggregable type
// that was correctly rejected, or a step skipped because insert failed
// (every step after insert needs the inserted record).
export type StepResult = 'pass' | 'fail' | 'na';

export type Row = {
  recordType: RecordType;
  status: 'pass' | 'fail' | 'running' | 'idle';
  steps: Partial<Record<StepKey, StepResult>>;
  ms?: number;
  error?: string;
};

export const idleRows = (): Row[] =>
  RECORD_TYPES.map((recordType) => ({ recordType, status: 'idle', steps: {} }));

export async function runType(recordType: RecordType): Promise<Row> {
  const started = Date.now();
  const steps: Row['steps'] = {};
  const errors: string[] = [];
  const note = (step: StepKey, outcome: Outcome) => {
    steps[step] = outcome.ok ? 'pass' : 'fail';
    if (!outcome.ok) errors.push(`${step}: ${outcome.code} ${outcome.message}`);
  };

  const record = makeSample(recordType);
  const inserted = await call(() => insertRecords([record]));
  note('insert', inserted);
  const id = inserted.ok ? (inserted.value as string[])[0] : undefined;

  try {
    // Every step below checks the inserted record. Without it they would
    // pass on empty data and prove nothing, so they stay 'na'.
    if (id) {
      const read = await call(async () => {
        const res = await readRecords(recordType, {
          timeRangeFilter: windowFor(record),
        });
        if (!res.records.some((r) => r.metadata?.id === id)) {
          throw new Error(
            `Inserted id is not in the ${res.records.length} records read`
          );
        }
        return res;
      });
      note('read', read);
      note('readOne', await call(() => readRecord(recordType, id)));

      const filter = windowFor(record);
      const aggregations: [StepKey, () => Promise<unknown>][] = [
        ['aggregate', () => aggregate(recordType, filter)],
        ['duration', () => groupByDuration(recordType, filter)],
        ['period', () => groupByPeriod(recordType, filter)],
      ];
      for (const [step, fn] of aggregations) {
        const outcome = await call(fn);
        if (isAggregable(recordType)) {
          note(step, outcome);
        } else if (
          !outcome.ok &&
          outcome.code === 'AGGREGATION_NOT_SUPPORTED'
        ) {
          steps[step] = 'na';
        } else {
          steps[step] = 'fail';
          errors.push(
            `${step}: expected AGGREGATION_NOT_SUPPORTED, got ${
              outcome.ok ? 'a result' : outcome.code
            }`
          );
        }
      }
    }
  } finally {
    // Always clean up what was inserted, even when a step above failed.
    if (id)
      note(
        'delete',
        await call(() => deleteRecordsByUuids(recordType, [id], []))
      );
  }

  for (const s of STEPS) steps[s.key] ??= 'na';
  return {
    recordType,
    steps,
    status: errors.length === 0 ? 'pass' : 'fail',
    ms: Date.now() - started,
    error: errors.join('\n') || undefined,
  };
}

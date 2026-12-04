import * as React from 'react';
import {
  deleteRecordsByUuids,
  getGrantedPermissions,
  insertRecords,
  readRecord,
  readRecords,
  type HealthConnectRecord,
  type RecordType,
  type WeightRecord,
} from 'react-native-health-connect';
import { aggregate } from '../actions';
import { call, type Outcome } from '../call';
import {
  Body,
  Button,
  ButtonRow,
  Card,
  OutcomeView,
  Pill,
  Screen,
} from '../components/ui';
import { RECORD_TYPES, lastDays, makeSample } from '../samples/records';

const SKIPPED = 'SKIPPED';

// A record type name the library does not know. Casts are on purpose here.
const UNKNOWN = 'Unicorn' as RecordType;

type Case = {
  id: string;
  title: string;
  explain: string;
  // The error code the call should reject with, or the JSON of the value it
  // should resolve with.
  expected: string | { resolves: string };
  run: () => Promise<unknown> | unknown;
};

const CASES: Case[] = [
  {
    id: 'unknown-type',
    title: 'Unknown record type',
    explain: `readRecords('${UNKNOWN}', ...)`,
    expected: 'INVALID_RECORD_TYPE',
    run: () => readRecords(UNKNOWN, { timeRangeFilter: lastDays(1) }),
  },
  {
    id: 'unknown-type-delete',
    title: 'Unknown record type on delete',
    explain:
      'deleteRecordsByUuids with an unknown type. The native side rejects before it calls Health Connect.',
    expected: 'INVALID_RECORD_TYPE',
    run: () => deleteRecordsByUuids(UNKNOWN, ['x'], []),
  },
  {
    id: 'missing-permission',
    title: 'Missing permission',
    explain:
      'Reads the first record type without a read grant. If every type is granted, revoke one in Health Connect settings first.',
    expected: 'PERMISSION_ERROR',
    run: async () => {
      const granted = await getGrantedPermissions();
      const readable = new Set(
        granted.filter((p) => p.accessType === 'read').map((p) => p.recordType)
      );
      const target = RECORD_TYPES.find((t) => !readable.has(t));
      if (!target) {
        throw Object.assign(
          new Error(
            'Every read permission is granted, so this case is skipped. Revoke one in Health Connect settings to test it.'
          ),
          { code: SKIPPED }
        );
      }
      return readRecords(target, { timeRangeFilter: lastDays(1) });
    },
  },
  {
    id: 'invalid-value',
    title: 'Value out of range',
    explain: 'Inserts a Weight of -5 kg. Health Connect validates the range.',
    expected: 'ARGUMENT_VALIDATION_ERROR',
    run: () =>
      insertRecords([
        { ...makeSample('Weight'), weight: { value: -5, unit: 'kilograms' } },
      ]),
  },
  {
    id: 'missing-field',
    title: 'Missing required field',
    explain: 'Inserts a Weight without its weight field.',
    expected: 'INVALID_MASS',
    run: () => {
      const record: Partial<WeightRecord> = makeSample('Weight');
      delete record.weight;
      return insertRecords([record as HealthConnectRecord]);
    },
  },
  {
    id: 'not-aggregable',
    title: 'Aggregate a type without aggregation',
    explain: 'aggregateRecord for BodyFat.',
    expected: 'AGGREGATION_NOT_SUPPORTED',
    run: () => aggregate('BodyFat', lastDays(1)),
  },
  {
    id: 'unknown-id',
    title: 'Read by an id that does not exist',
    explain:
      'readRecord for Steps with a random id. connect-client throws RemoteException("No records").',
    expected: 'UNDERLYING_ERROR',
    run: () => readRecord('Steps', '00000000-0000-0000-0000-000000000000'),
  },
  {
    id: 'empty-insert',
    title: 'Insert an empty list',
    explain:
      'insertRecords([]) has nothing to write. It is not an error: the call resolves with an empty list of ids.',
    expected: { resolves: '[]' },
    run: () => insertRecords([]),
  },
];

export function ErrorsScreen() {
  const [results, setResults] = React.useState<Record<string, Outcome>>({});
  const [pending, setPending] = React.useState<string>();

  const runCase = async (c: Case) => {
    setPending(c.id);
    const outcome = await call(c.run);
    setResults((r) => ({ ...r, [c.id]: outcome }));
    setPending(undefined);
  };

  const runAll = async () => {
    for (const c of CASES) await runCase(c);
  };

  // A skipped case (nothing to test on this device) does not count.
  const ran = CASES.filter(
    (c) => results[c.id] && codeOf(results[c.id]) !== SKIPPED
  );
  const matched = ran.filter((c) => matches(c, results[c.id]!));

  return (
    <Screen
      title="Errors"
      subtitle="Edge cases, and what the library returns for each. Most should fail with an error code from ExceptionsUtils.kt, in error.code."
      testID="screen-errors"
    >
      <Card>
        <Body testID="errors-summary">
          {ran.length === 0
            ? 'No cases run yet.'
            : `${matched.length} of ${ran.length} cases returned the expected result.`}
        </Body>
        <ButtonRow>
          <Button
            label="Run every case"
            testID="errors-run-all"
            busy={pending !== undefined}
            onPress={runAll}
          />
        </ButtonRow>
      </Card>
      {CASES.map((c) => {
        const outcome = results[c.id];
        const match = outcome && matches(c, outcome);
        const expected = expectedLabel(c);
        const skipped = codeOf(outcome) === SKIPPED;
        return (
          <Card key={c.id} title={c.title}>
            <Body muted>{c.explain}</Body>
            <ButtonRow>
              <Button
                label="Run"
                variant="secondary"
                testID={`error-run-${c.id}`}
                busy={pending === c.id}
                disabled={pending !== undefined}
                onPress={() => runCase(c)}
              />
              <Pill
                testID={`error-match-${c.id}`}
                status={!outcome || skipped ? 'idle' : match ? 'pass' : 'fail'}
                label={
                  !outcome
                    ? `Expects ${expected}`
                    : skipped
                    ? 'Skipped'
                    : match
                    ? `Got ${expected}`
                    : `Expected ${expected}`
                }
              />
            </ButtonRow>
            {outcome ? (
              <OutcomeView
                title="Result"
                outcome={outcome}
                testID={`error-result-${c.id}`}
              />
            ) : null}
          </Card>
        );
      })}
    </Screen>
  );
}

const codeOf = (o: Outcome | undefined) =>
  o ? (o.ok ? 'RESOLVED' : o.code) : undefined;

const expectedLabel = ({ expected }: Case) =>
  typeof expected === 'string' ? expected : `resolves ${expected.resolves}`;

const matches = ({ expected }: Case, o: Outcome) =>
  typeof expected === 'string'
    ? !o.ok && o.code === expected
    : o.ok && JSON.stringify(o.value) === expected.resolves;

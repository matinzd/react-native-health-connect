// Checks the smoke-test logic against a fake library, so the device run only
// has to check the native side.

const nativeError = (code: string) =>
  Object.assign(new Error(code.toLowerCase()), { code });

const mockLib = {
  insertRecords: jest.fn(),
  readRecords: jest.fn(),
  readRecord: jest.fn(),
  aggregateRecord: jest.fn(),
  aggregateGroupByDuration: jest.fn(),
  aggregateGroupByPeriod: jest.fn(),
  deleteRecordsByUuids: jest.fn(),
};

jest.mock(
  'react-native-health-connect',
  () => ({
    ...jest.requireActual('../../../src/constants'),
    ...jest.requireActual('../../../src/types/metadata.types'),
    // Imports are hoisted above `mockLib`, so look the mocks up per call.
    ...Object.fromEntries(
      [
        'insertRecords',
        'readRecords',
        'readRecord',
        'aggregateRecord',
        'aggregateGroupByDuration',
        'aggregateGroupByPeriod',
        'deleteRecordsByUuids',
      ].map((name) => [
        name,
        (...args: unknown[]) => mockLib[name as keyof typeof mockLib](...args),
      ])
    ),
  }),
  { virtual: true }
);

import type { HealthConnectRecord } from 'react-native-health-connect';
import { runType } from '../runAll';
import { makeSample, windowFor } from '../samples/records';

beforeEach(() => {
  jest.resetAllMocks();
  mockLib.insertRecords.mockResolvedValue(['id-1']);
  mockLib.readRecords.mockResolvedValue({
    records: [{ metadata: { id: 'id-1' } }],
  });
  mockLib.readRecord.mockResolvedValue({ metadata: { id: 'id-1' } });
  mockLib.aggregateRecord.mockResolvedValue({});
  mockLib.aggregateGroupByDuration.mockResolvedValue([]);
  mockLib.aggregateGroupByPeriod.mockResolvedValue([]);
  mockLib.deleteRecordsByUuids.mockResolvedValue(undefined);
});

it('passes an aggregable type when every call resolves', async () => {
  const row = await runType('Steps');
  expect(row.status).toBe('pass');
  expect(Object.values(row.steps)).toEqual(Array(7).fill('pass'));
});

it('treats AGGREGATION_NOT_SUPPORTED as expected for other types', async () => {
  const reject = () => Promise.reject(nativeError('AGGREGATION_NOT_SUPPORTED'));
  mockLib.aggregateRecord.mockImplementation(reject);
  mockLib.aggregateGroupByDuration.mockImplementation(reject);
  mockLib.aggregateGroupByPeriod.mockImplementation(reject);
  const row = await runType('BodyFat');
  expect(row.status).toBe('pass');
  expect(row.steps).toMatchObject({
    aggregate: 'na',
    duration: 'na',
    period: 'na',
  });
});

it('fails a non-aggregable type that aggregates anyway', async () => {
  const row = await runType('BodyFat');
  expect(row.status).toBe('fail');
  expect(row.error).toContain('expected AGGREGATION_NOT_SUPPORTED');
});

it('fails when the inserted id is missing from readRecords', async () => {
  mockLib.readRecords.mockResolvedValue({ records: [] });
  const row = await runType('Steps');
  expect(row.steps.read).toBe('fail');
  expect(row.error).toContain('Inserted id is not in the 0 records read');
});

it('still deletes the record when a step fails', async () => {
  mockLib.readRecord.mockRejectedValue(nativeError('PERMISSION_ERROR'));
  const row = await runType('Steps');
  expect(row.error).toContain('readOne: PERMISSION_ERROR');
  expect(mockLib.deleteRecordsByUuids).toHaveBeenCalledWith(
    'Steps',
    ['id-1'],
    []
  );
  expect(row.steps.delete).toBe('pass');
});

it('reports the insert error and skips the id steps', async () => {
  mockLib.insertRecords.mockRejectedValue(nativeError('UNKNOWN_ERROR'));
  const row = await runType('Steps');
  expect(row.status).toBe('fail');
  expect(row.steps).toMatchObject({
    insert: 'fail',
    read: 'na',
    readOne: 'na',
    delete: 'na',
  });
  expect(mockLib.deleteRecordsByUuids).not.toHaveBeenCalled();
});

it('skips the aggregate steps when insert fails', async () => {
  mockLib.insertRecords.mockRejectedValue(nativeError('UNKNOWN_ERROR'));
  const row = await runType('StepsCadence');
  expect(row.status).toBe('fail');
  expect(row.steps).toEqual({
    insert: 'fail',
    read: 'na',
    readOne: 'na',
    aggregate: 'na',
    duration: 'na',
    period: 'na',
    delete: 'na',
  });
  expect(row.error).toBe('insert: UNKNOWN_ERROR unknown_error');
  expect(mockLib.readRecords).not.toHaveBeenCalled();
  expect(mockLib.readRecord).not.toHaveBeenCalled();
  expect(mockLib.aggregateRecord).not.toHaveBeenCalled();
  expect(mockLib.aggregateGroupByDuration).not.toHaveBeenCalled();
  expect(mockLib.aggregateGroupByPeriod).not.toHaveBeenCalled();
});

describe('windowFor', () => {
  const minute = 60_000;
  const shift = (iso: string, ms: number) =>
    new Date(Date.parse(iso) + ms).toISOString();

  it('uses time for an instantaneous record', () => {
    const record = makeSample('Weight');
    expect(windowFor(record)).toEqual({
      operator: 'between',
      startTime: shift(record.time, -minute),
      endTime: shift(record.time, minute),
    });
  });

  it('prefers startTime and endTime over time', () => {
    // An interval record that also carries `time`, as the MenstruationPeriod
    // sample once did. Reading around `time` alone misses the record.
    const sample = makeSample('Steps');
    const record = {
      ...sample,
      time: sample.endTime,
    } as HealthConnectRecord;
    expect(windowFor(record)).toEqual({
      operator: 'between',
      startTime: shift(sample.startTime, -minute),
      endTime: shift(sample.endTime, minute),
    });
  });
});

// MenstruationPeriod is an interval record whose sample also sends `time`.
// Reading around `time` failed this step on a Pixel 7a.
it('reads an interval record by its start and end time', async () => {
  const row = await runType('MenstruationPeriod');
  expect(row.steps.read).toBe('pass');
  const [record] = mockLib.insertRecords.mock.calls[0][0];
  expect(mockLib.readRecords).toHaveBeenCalledWith('MenstruationPeriod', {
    timeRangeFilter: windowFor(record),
  });
  const { startTime, endTime } =
    mockLib.readRecords.mock.calls[0][1].timeRangeFilter;
  expect(Date.parse(startTime)).toBeLessThan(Date.parse(record.startTime));
  expect(Date.parse(endTime)).toBeGreaterThan(Date.parse(record.endTime));
});

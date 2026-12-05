import type { getChanges, insertRecords, readRecord } from '../index';
import type { Device, MetadataResult } from '../types/metadata.types';
import type { HealthConnectRecord } from '../types/records.types';
import type { ReadRecordsResult, RecordResult } from '../types/results.types';

type StepsResult = ReadRecordsResult<'Steps'>['records'][number];
type WeightResult = Awaited<ReturnType<typeof readRecord<'Weight'>>>;
type Upserted = Awaited<
  ReturnType<typeof getChanges>
>['upsertionChanges'][number]['record'];

// The shape native `convertMetadataToJSMap` returns (HealthConnectUtils.kt).
const metadata: MetadataResult = {
  id: '17bcb645-288d-3b8a-a1c1-2b2f5e1e0f00',
  dataOrigin: 'com.healthconnectexample',
  lastModifiedTime: '2026-01-01T00:00:00Z',
  clientRecordVersion: 0,
  recordingMethod: 3,
};

// The type assertions in this file run in `yarn typecheck` (#136).
describe('read result metadata', () => {
  it('needs no optional chaining on the fields Health Connect always sets', () => {
    const steps: StepsResult = {
      startTime: '2026-01-01T00:00:00Z',
      endTime: '2026-01-01T01:00:00Z',
      count: 100,
      metadata,
    };
    const weight: WeightResult = {
      time: '2026-01-01T00:00:00Z',
      weight: {
        inGrams: 70000,
        inKilograms: 70,
        inMilligrams: 70000000,
        inMicrograms: 70000000000,
        inOunces: 2469.18,
        inPounds: 154.32,
      },
      metadata,
    };
    const upserted: Upserted = { ...steps, recordType: 'Steps' };

    const id: string = steps.metadata.id;
    const dataOrigin: string = weight.metadata.dataOrigin;
    const lastModifiedTime: string = upserted.metadata.lastModifiedTime;
    const version: number = steps.metadata.clientRecordVersion;
    const method: number = weight.metadata.recordingMethod;

    expect([id, dataOrigin, lastModifiedTime, version, method]).toEqual([
      metadata.id,
      'com.healthconnectexample',
      '2026-01-01T00:00:00Z',
      0,
      3,
    ]);
  });
});

// @ts-expect-error a read result always has metadata
export const missingMetadata: RecordResult<'Steps'> = {
  startTime: '2026-01-01T00:00:00Z',
  endTime: '2026-01-01T01:00:00Z',
  count: 100,
};

// The writing app may leave these unset, so native can return null for them.
// @ts-expect-error clientRecordId stays optional on read
export const clientRecordId: string = metadata.clientRecordId;
// @ts-expect-error device stays optional on read
export const device: Device = metadata.device;

// Write records still accept a record without metadata.
export const write: Parameters<typeof insertRecords>[0] = [
  {
    recordType: 'Steps',
    startTime: '2026-01-01T00:00:00Z',
    endTime: '2026-01-01T01:00:00Z',
    count: 100,
  },
];
export const writeRecord: HealthConnectRecord = {
  recordType: 'Weight',
  time: '2026-01-01T00:00:00Z',
  weight: { value: 70, unit: 'kilograms' },
};

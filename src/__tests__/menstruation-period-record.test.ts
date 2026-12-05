import type { MenstruationPeriodRecord } from '../types/records.types';
import type { RecordResult } from '../types/results.types';

// The SDK MenstruationPeriodRecord is an interval record. Native code reads
// startTime, endTime and the optional zone offsets on write, and returns them on read.
// The type assertions in this file run in `yarn typecheck`.
describe('MenstruationPeriod types', () => {
  it('uses startTime and endTime on write and read', () => {
    const write: MenstruationPeriodRecord = {
      recordType: 'MenstruationPeriod',
      startTime: '2026-01-01T00:00:00Z',
      endTime: '2026-01-05T00:00:00Z',
    };
    // The shape of ReactMenstruationPeriodRecord.parseRecord.
    const read: RecordResult<'MenstruationPeriod'> = {
      startTime: '2026-01-01T00:00:00Z',
      endTime: '2026-01-05T00:00:00Z',
      startZoneOffset: { id: '-05:00', totalSeconds: -18000 },
      endZoneOffset: { id: '-05:00', totalSeconds: -18000 },
      metadata: {
        id: 'id',
        dataOrigin: 'com.example',
        lastModifiedTime: '2026-01-05T00:00:00Z',
        clientRecordVersion: 0,
        recordingMethod: 0,
      },
    };

    expect(write.endTime).toBe('2026-01-05T00:00:00Z');
    expect(read.startZoneOffset?.totalSeconds).toBe(-18000);
  });
});

export const instantWrite: MenstruationPeriodRecord = {
  recordType: 'MenstruationPeriod',
  // @ts-expect-error native code ignores `time`, so a record with only `time` fails on insert
  time: '2026-01-01T00:00:00Z',
};

export const offsetWrite: MenstruationPeriodRecord = {
  recordType: 'MenstruationPeriod',
  startTime: '2026-01-01T00:00:00Z',
  endTime: '2026-01-05T00:00:00Z',
  // Native write passes zone offsets to Health Connect (#268).
  startZoneOffset: { id: '-05:00', totalSeconds: -18000 },
  endZoneOffset: { id: '-05:00', totalSeconds: -18000 },
};

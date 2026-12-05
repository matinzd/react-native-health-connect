---
title: insertRecords
---

# `insertRecords`

Inserts one or more record and returns newly generated records' uuids. Insertion of multiple records is executed in a transaction - if one fails, none is inserted.

All records in one call must have the same `recordType`. If they do not, the promise rejects with the code `ARGUMENT_VALIDATION_ERROR` and nothing is inserted. To insert records of different types, call `insertRecords` once for each type. An empty array resolves with `[]` and does not call Health Connect.

# Method

```ts
insertRecords(records: HealthConnectRecord[]): Promise<string[]>;
```

# Example

```ts
import { insertRecords } from 'react-native-health-connect';

const insertSampleData = () => {
  insertRecords([
    {
      recordType: 'ActiveCaloriesBurned',
      energy: { unit: 'kilocalories', value: 10000 },
      startTime: '2023-01-09T10:00:00.405Z',
      endTime: '2023-01-09T11:53:15.405Z',
      metadata: {
        recordingMethod:
          RecordingMethod.RECORDING_METHOD_AUTOMATICALLY_RECORDED,
        device: {
          manufacturer: 'Google',
          model: 'Pixel 4',
          type: DeviceType.TYPE_PHONE,
        },
      },
    },
    {
      recordType: 'ActiveCaloriesBurned',
      energy: { unit: 'kilocalories', value: 15000 },
      startTime: '2023-01-09T12:00:00.405Z',
      endTime: '2023-01-09T23:53:15.405Z',
    },
  ]).then((ids) => {
    console.log('Records inserted ', { ids }); // Records inserted  {"ids": ["06bef46e-9383-4cc1-94b6-07a5045b764a", "a7bdea65-86ce-4eb2-a9ef-a87e6a7d9df2"]}
  });
};
```

# Zone offsets

Each record can carry the UTC offset of the place where it was recorded. Instantaneous records
(such as `Weight`) take `zoneOffset`. Interval records (such as `Steps`) take `startZoneOffset`
and `endZoneOffset`. An offset has the same shape that the read methods return:
`{ id: '+09:00', totalSeconds: 32400 }`. If both fields are set, `totalSeconds` is used.

If you leave an offset out, Health Connect uses the device's current offset. Set it when the
record comes from another time zone, for example data recorded while travelling or imported from
another source.

```ts
insertRecords([
  {
    recordType: 'Steps',
    count: 1200,
    startTime: '2026-01-09T01:00:00.000Z',
    endTime: '2026-01-09T02:00:00.000Z',
    startZoneOffset: { id: '+09:00', totalSeconds: 32400 },
    endZoneOffset: { id: '+09:00', totalSeconds: 32400 },
  },
]);
```

# Planned exercise sessions

A `PlannedExerciseSession` is a training plan: blocks of steps, each with a completion goal and
optional performance targets. Goals and targets are objects with a `type` field. Units use the
usual `{ value, unit }` shape, and durations use `{ inSeconds }`. On read, units come back in the
`{ inMeters, ... }` result shape, and `completedExerciseSessionId` links the plan to the
`ExerciseSession` that completed it. To record that link when inserting a workout, set
`plannedExerciseSessionId` on the `ExerciseSession` record.

```ts
import {
  insertRecords,
  ExercisePhase,
  ExerciseType,
} from 'react-native-health-connect';

insertRecords([
  {
    recordType: 'PlannedExerciseSession',
    startTime: '2026-01-09T07:00:00.000Z',
    endTime: '2026-01-09T08:00:00.000Z',
    exerciseType: ExerciseType.RUNNING,
    title: 'Intervals',
    blocks: [
      {
        repetitions: 4,
        steps: [
          {
            exerciseType: ExerciseType.RUNNING,
            exercisePhase: ExercisePhase.ACTIVE,
            completionGoal: {
              type: 'distance',
              distance: { value: 400, unit: 'meters' },
            },
            performanceTargets: [
              { type: 'heartRate', minHeartRate: 150, maxHeartRate: 170 },
            ],
          },
          {
            exerciseType: ExerciseType.RUNNING,
            exercisePhase: ExercisePhase.REST,
            completionGoal: { type: 'duration', duration: { inSeconds: 90 } },
          },
        ],
      },
    ],
  },
]);
```

Goal types: `distance`, `distanceAndDuration`, `steps`, `duration`, `repetitions`,
`totalCaloriesBurned`, `activeCaloriesBurned`, `manualCompletion`, `unknown`. Target types:
`power`, `speed`, `cadence`, `heartRate`, `weight`, `rateOfPerceivedExertion`, `amrap`,
`unknown`. Set `hasExplicitTime: false` for a plan with a day but no time: Health Connect stores
it at noon of that day, and ignores `startZoneOffset` and `endZoneOffset`. Planned exercise works only on devices whose Health Connect version
supports it.

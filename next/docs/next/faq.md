# FAQ

> Answers to common questions: empty results, missing calories, exercise details, step totals, getChanges, grouped aggregation and constants.

Most "missing data" reports are not bugs in this library. This library reads and writes what is
stored in Health Connect. It does not record data, and it cannot read data that another app did
not write. Before you open an issue, check the data in the Health Connect app
(**Settings > Health Connect > Data and access**) or in the
[Health Connect Toolbox](https://developer.android.com/health-and-fitness/guides/health-connect/test/health-connect-toolbox).
If the data is not there, or the Toolbox shows the same result, the cause is in the app that writes
the data or in Health Connect.

## Why do I get an empty array? {#empty-results}

Check these items in order:

1. **Some app must write the data.** Health Connect is a store, not a tracker. Installing Health
   Connect does not record steps or anything else. A source app (Google Fit, Samsung Health,
   Fitbit, a watch app, or your own app with `insertRecords`) must write the records. In the source
   app, turn on the sync to Health Connect.
2. **Declare the permission.** Each record type needs a read permission in `AndroidManifest.xml`.
   In Expo apps, add it to `android.permissions` in `app.json`. The config plugin does **not** add
   health permissions for you. See [Permissions](https://matinzd.github.io/react-native-health-connect/next/docs/next/permissions.md).
3. **Request and grant the permission.** Call `requestPermission` and check the result with
   `getGrantedPermissions`.
4. **Data older than 30 days.** By default, Health Connect only returns data from up to 30 days
   before the permission was first granted. To read older data, request
   `{ accessType: 'read', recordType: 'ReadHealthDataHistory' }`.
5. **Check the time range.** `startTime` and `endTime` are ISO 8601 strings, for example
   `2024-08-01T12:24:56.004Z`.

## Why is `ActiveCaloriesBurned` empty or 0? {#active-calories}

Many source apps do not write `ActiveCaloriesBurned` for normal daily activity:

- Google Fit writes calories as `TotalCaloriesBurned`.
- Samsung Health writes `ActiveCaloriesBurned` only for exercise sessions that the user records.
  The activity calories shown in the Samsung Health app are not written as active calories.

The library returns what is stored. If the Toolbox also shows no active calories, the source app did
not write them.

A common workaround is to calculate active calories from two aggregates:

```ts
import { aggregateRecord } from 'react-native-health-connect';

const timeRangeFilter = {
  operator: 'between',
  startTime: '2024-09-08T00:00:00Z',
  endTime: '2024-09-09T00:00:00Z',
} as const;

const total = await aggregateRecord({ recordType: 'TotalCaloriesBurned', timeRangeFilter });
const basal = await aggregateRecord({ recordType: 'BasalMetabolicRate', timeRangeFilter });

const active =
  total.ENERGY_TOTAL.inKilocalories - basal.BASAL_CALORIES_TOTAL.inKilocalories;
```

The result is only as good as the data that the source app writes.

When you write energy values yourself, check the unit. `{ value: 100, unit: 'calories' }` is
0.1 kcal, and the Health Connect app shows it as 0.

## Why does an exercise session not include distance, calories, heart rate or elevation? {#exercise-session-details}

In Health Connect, an `ExerciseSession` record only holds the session itself: type, times, title,
notes, laps, segments and route. Distance, calories, heart rate, elevation, power and speed are
separate record types. Health Connect does not link them to the session and does not calculate
them from the session.

To get the values for a session, read or aggregate each record type over the time range of the
session:

```ts
import { aggregateRecord, readRecords } from 'react-native-health-connect';

const { records: sessions } = await readRecords('ExerciseSession', { timeRangeFilter });

for (const session of sessions) {
  const sessionRange = {
    operator: 'between',
    startTime: session.startTime,
    endTime: session.endTime,
  } as const;

  const distance = await aggregateRecord({
    recordType: 'Distance',
    timeRangeFilter: sessionRange,
  });
  const heartRate = await readRecords('HeartRate', { timeRangeFilter: sessionRange });
}
```

To match only the data from the app that recorded the session, pass
`dataOriginFilter: [session.metadata?.dataOrigin]`.

Records such as `ElevationGained` or `Power` are only there if the source app writes them. Many
apps do not.

## Why are step totals wrong or missing for part of a day? {#step-totals}

- **Use `aggregateRecord` for totals.** Do not add up `Steps` records from `readRecords`. When more
  than one app writes steps (for example a phone and a watch), the records overlap. Aggregation
  removes the overlap. Adding up the records counts the same steps two times.
- **Some apps write long records.** Samsung Health can write steps as one record for a large part of
  the day and update that record later. If your query starts in the middle of the day, the record
  may not match your range. Query from the start of the day, or use aggregation.
- **Data can arrive late.** Each source app decides when to sync to Health Connect. Google Fit often
  syncs only when the Fit app is opened. Your app cannot make another app sync faster.

## Why are daily buckets from `aggregateGroupByDuration` split across two days? {#group-by-day}

`aggregateGroupByDuration` cuts the range into fixed lengths of time that start at `startTime`.
If `startTime` is midnight UTC, each bucket runs from midnight UTC to midnight UTC, not from
midnight to midnight on the device. Activity near midnight local time then goes into the wrong
bucket.

For calendar days, weeks or months, use [`aggregateGroupByPeriod`](https://matinzd.github.io/react-native-health-connect/next/docs/next/api/methods/aggregateGroupByPeriod.md).
It takes local date-times (no `Z` and no offset) and makes buckets that follow the local calendar:

```ts
import { aggregateGroupByPeriod } from 'react-native-health-connect';

const days = await aggregateGroupByPeriod({
  recordType: 'Steps',
  timeRangeFilter: {
    operator: 'between',
    startTime: '2025-09-01T00:00',
    endTime: '2025-09-18T00:00',
  },
  timeRangeSlicer: { period: 'DAYS', length: 1 },
});
```

## Why does `getChanges` return no changes? {#get-changes}

A changes token only tracks changes made **after** the token was created. If you call
`getChanges` without a `changesToken`, the library creates a new token at that moment. The first
response is therefore empty, and it gives you a `nextChangesToken`.

Use this flow:

1. Read the existing data with `readRecords`.
2. Call `getChanges` without a token, and save `nextChangesToken`.
3. Later, call `getChanges` with the saved token to get what changed since then. Save the new
   `nextChangesToken` each time, and call again while `hasMore` is `true`.
4. If `changesTokenExpired` is `true` (tokens expire after about 30 days), go back to step 1.

See [`getChanges`](https://matinzd.github.io/react-native-health-connect/next/docs/next/api/methods/getChanges.md).

## Why do the `ExerciseType` values not match the Android documentation? {#exercise-type-values}

There are two Health Connect APIs with different constant values:

- The platform API (`android.health.connect.datatypes.ExerciseSessionType`).
- The Jetpack client (`androidx.health.connect.client.records.ExerciseSessionRecord.EXERCISE_TYPE_*`).

This library uses the Jetpack client, so its `ExerciseType` values match
[`ExerciseSessionRecord`](https://developer.android.com/reference/kotlin/androidx/health/connect/client/records/ExerciseSessionRecord),
not the platform list. Always use the exported constant (for example `ExerciseType.RUNNING`), not
a number.

## What does `getSdkStatus` return? {#sdk-status}

Compare the result with the exported `SdkAvailabilityStatus` constant:

| Value | Name | Meaning |
| --- | --- | --- |
| `1` | `SDK_UNAVAILABLE` | Health Connect is not installed or not supported on this device. |
| `2` | `SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED` | Health Connect must be updated. |
| `3` | `SDK_AVAILABLE` | Health Connect is ready to use. |

## Why are `metadata.recordingMethod` or `metadata.device` empty? {#metadata}

The app that writes a record sets these fields. If it does not set them, `recordingMethod` is `0`
(unknown) and the device fields are empty. Google Fit, for example, does not set
`recordingMethod`. Health Connect has no filter for manually entered data, so to remove manual
entries, filter on `metadata.recordingMethod` in your code.

# Adding or changing a record type

The work is one Kotlin adapter plus the TS unions. The TS unions are not checked at compile time
against the Kotlin side, but `RecordAdapterRegistryTest` fails if a `recordType` in
`src/types/records.types.ts` has no adapter, or the reverse.

Using `Steps` as the reference implementation:

## Kotlin

1. `android/src/main/java/dev/matinzd/healthconnect/records/ReactXxxRecord.kt` — extend
   `ReactHealthRecordImpl<XxxRecord>("Xxx", XxxRecord::class, setOf(...metrics))`. Implement
   `parseWriteRecord` and `parseRecord` (return a plain `Map<String, Any?>`). If aggregable,
   pass the metrics and override `parseAggregationResult`; otherwise omit the metrics.
   `ReactStepsRecord` and `ReactBodyFatRecord` show both cases.
2. Add one instance to `recordAdapters` in `utils/HealthConnectUtils.kt`. Type and SDK-class
   lookups derive from it.
3. Add JVM tests under `android/src/test/.../records`: a write-parse test and a whole-map
   `parseRecord` test, plus `assertAggregateRequests` and a `parseAggregationResult` test if
   aggregable. Tests are grouped by family (`ActivityRecordsTest`, `VitalsRecordsTest`, ...).
   Shared fixtures and helpers (`writeOne`, `testMetadata`, `emptyAggregationResult`, zero unit
   maps) are in `TestFixtures.kt`. In `RecordAdapterRegistryTest`, update the adapter count, and
   the non-aggregable list if the type does not aggregate.

## TypeScript

4. `src/types/records.types.ts` — the record interface with its `recordType` literal, added to the
   `HealthConnectRecord` union.
5. `src/types/results.types.ts` — the `...RecordResult` interface and its union entry.
6. `src/types/aggregate.types.ts` — the aggregate result interface and union entry, if aggregable.

Reusable unit helpers (`massToJsMap`, energy, power, temperature, velocity, length …) already
exist in `utils/HealthConnectUtils.kt`; the corresponding `Invalid*` exceptions are in
`utils/ExceptionsUtils.kt`.

## Verify

`yarn typecheck` catches the TS side. After any TS type change, run `yarn parity:ts` and commit
`android/sdk-parity/ts-api.json`. If the change closes a parity gap, remove its line from
`android/sdk-parity/baseline.json` (the test tells you which). Run the JVM tests with
`cd example/android && ./gradlew :react-native-health-connect:testDebugUnitTest`, then exercise
the type through the example app (insert → read → aggregate → `getChanges`).

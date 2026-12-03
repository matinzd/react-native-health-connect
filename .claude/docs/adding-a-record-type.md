# Adding or changing a record type

The work is spread across parallel registries on both sides of the bridge. Missing one fails at
runtime, not at compile time.

Using `StepsCadence` as the reference implementation:

## Kotlin

1. `android/src/main/java/dev/matinzd/healthconnect/records/ReactXxxRecord.kt` — extend
   `ReactHealthRecordImpl<XxxRecord>("Xxx", XxxRecord::class, setOf(...metrics))`. Implement
   `parseWriteRecord` and `parseRecord` (return a plain `Map<String, Any?>`). If aggregable,
   pass the metrics and override `parseAggregationResult`; otherwise omit the metrics.
   `ReactStepsRecord` and `ReactBodyFatRecord` show both cases.
2. Add one instance to `recordAdapters` in `utils/HealthConnectUtils.kt`. Type and SDK-class
   lookups derive from it.
3. Add a JVM test under `android/src/test` (see `ReactStepsRecordTest`).

## TypeScript

4. `src/types/records.types.ts` — the record interface with its `recordType` literal, added to the
   `HealthConnectRecord` union.
5. `src/types/results.types.ts` — the `...RecordResult` interface and its union entry.
6. `src/types/aggregate.types.ts` — the aggregate result interface and union entry, if aggregable.

Reusable unit helpers (`massToJsMap`, energy, power, temperature, velocity, length …) already
exist in `utils/HealthConnectUtils.kt`; the corresponding `Invalid*` exceptions are in
`utils/ExceptionsUtils.kt`.

## Verify

`yarn typecheck` catches the TS side. Run the JVM tests with
`cd example/android && ./gradlew :react-native-health-connect:testDebugUnitTest`, then exercise
the type through the example app (insert → read → aggregate → `getChanges`).

# Adding or changing a record type

## Without Kotlin: the reflective fallback

A record type that exists in connect-client but has no hand-written adapter is handled by
`ReflectiveRecordAdapter` (see [architecture.md](architecture.md#reflective-fallback)). To expose
a new SDK type that way you still need:

1. a connect-client version in `android/build.gradle` that has `XxxRecord`;
2. the TS types (steps 4–6 below), written in the SDK shape: property names as in the SDK,
   units as `{ value, unit }` on write and `in*` maps on read, `Percentage` as a number,
   sealed/abstract SDK classes as objects with a `type` key;
3. a library release, because the SDK bump ships in the library;
4. the `android.permission.health.READ_XXX` / `WRITE_XXX` entries in the consumer app's
   manifest (the Expo config plugin does not add record permissions; Expo apps list them in
   `android.permissions`).

After a bump, `SdkParityTest` fails on every new SDK record type, field, metric, permission or
constant that the library does not cover. See
[architecture.md](architecture.md#sdk-parity-check).

Write a hand-written adapter instead when:

- the JS shape must differ from the SDK shape, or must match an existing type's shape;
- a field needs special handling: feature-gated or `@Experimental*Api` types, special
  permissions (exercise route), types whose values the SDK does not round-trip;
- the fallback throws `UNSUPPORTED_RECORD_FIELD` for one of the type's fields;
- the aggregate result must use a different shape or a subset of the SDK metrics.

A hand-written adapter always wins over the fallback, so adding one later changes that type's
JS shape. Treat it as a breaking change for that type.

## With a hand-written adapter

The work is one Kotlin adapter plus the TS unions. The TS unions are not checked at compile time
against the Kotlin side, but `RecordAdapterRegistryTest` fails if a `recordType` in
`src/types/records.types.ts` resolves to no adapter (hand-written or fallback), or a hand-written
adapter has no `recordType`.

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

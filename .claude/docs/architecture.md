# Architecture

Android-only React Native library wrapping `androidx.health.connect:connect-client`. There is no
iOS implementation — `src/index.tsx` swaps in a proxy that throws
`PLATFORM_NOT_SUPPORTED_ERROR` on non-Android platforms.

## Layers

```
src/index.tsx            public JS API (thin; mostly re-exports the native module)
src/NativeHealthConnect.ts  TurboModule spec — codegen source of truth (codegenConfig.jsSrcsDir = src)
src/types/               all record / aggregate / result / changes typings
   ↓ codegen (NativeHealthConnectSpec, generated at build time)
android/.../HealthConnectModule.kt   TurboModule surface; every method just delegates
android/.../HealthConnectManager.kt  all real logic: client lifecycle, coroutines, promises
android/.../records/                 per-record-type adapters
android/.../permissions/             permission + exercise route dialogs
android/.../utils/                   registries, unit conversion, exception → error-code mapping
```

`HealthConnectModule` is deliberately empty of logic — it exists to satisfy the codegen'd spec.
Put behaviour in `HealthConnectManager`.

The library supports only the New Architecture. `HealthConnectModule` extends the generated
`NativeHealthConnectSpec`, so adding a native method means updating `src/NativeHealthConnect.ts`
and `HealthConnectModule.kt`.

## Record adapter pattern

Every Health Connect record type has a `ReactXxxRecord` class in `android/.../records/`
extending the abstract class `ReactHealthRecordImpl<T : Record>(recordType, recordClass,
aggregateMetrics)`. A subclass implements `parseWriteRecord` and `parseRecord`, and overrides
`parseAggregationResult` if it is aggregable. The base class builds the three aggregate requests
and parses the grouped results from `aggregateMetrics`; empty metrics mean `AggregationNotSupported`.

Read-side methods return plain Kotlin `Map<String, Any?>` / `List<...>`, so they are unit
testable on the JVM. `ReactHealthRecord` converts them to native values once, with
`Arguments.makeNativeMap` / `makeNativeArray`. Put `Long` values as `Double`.

Dispatch uses one list, `recordAdapters` in `utils/HealthConnectUtils.kt`, with the lookups
`recordAdaptersByType` and `recordAdaptersBySdkClass` (the change feed knows only the SDK class).

**Temporary:** adapters not yet migrated implement `LegacyReactHealthRecordImpl` and are wrapped
by `LegacyRecordAdapter` in the registry (`records/LegacyReactHealthRecordImpl.kt`).

## Error handling

`Promise.rejectWithException` in `utils/ExceptionsUtils.kt` maps exception types to stable string
error codes consumed by `src/errors.ts`. New library-specific exceptions go in that file **and**
in the `when` block, otherwise they surface as `UNKNOWN_ERROR`.

## Permissions

Permission and exercise-route dialogs need an `ActivityResultRegistry`, which a native module does
not have. The library registers its contracts with `ReactContext.registerForActivityResult`
(React Native 0.89+), which binds them to the host `ReactActivity`'s registry. No `MainActivity`
changes are required from consumers. See
[../plans/activity-result-without-main-activity.md](../plans/activity-result-without-main-activity.md); it also
documents the approach that looks obvious but crashes on Android 14+.

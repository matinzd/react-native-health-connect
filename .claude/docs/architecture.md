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
android/.../utils/                   adapter registry, unit conversion, exception → error-code mapping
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
`RecordAdapterRegistryTest` reads the `recordType` literals from `src/types/records.types.ts` and
fails if a hand-written adapter has no JS type, or a JS type resolves to no adapter.

### Reflective fallback

`records/ReflectiveRecordAdapter.kt` is a generic adapter for record types that have **no**
hand-written adapter. It is never used for the 40 hand-written types. Every lookup goes through
`resolveRecordAdapter` in `utils/HealthConnectUtils.kt`, in this order:

1. the hand-written adapter (`recordAdaptersByType` / `recordAdaptersBySdkClass`);
2. the fallback for `androidx.health.connect.client.records.<type>Record`, if that class exists
   and is a concrete `Record` (interfaces such as `IntervalRecord` and non-Record classes are
   rejected; the type string must match `[A-Za-z0-9]+`);
3. the old unknown-type behaviour: `InvalidRecordType` in the dispatcher and permissions, a
   silent drop in `convertJsToRecordTypeSet`, and no action in the two delete methods.

The sites that use it: both `adapterFor` overloads in `ReactHealthRecord` (the change feed
resolves by SDK class), `convertJsToRecordTypeSet`, `PermissionUtils.parsePermissions`, and the
delete methods in `HealthConnectManager`. `PermissionUtils.mapPermissionResult` lists fallback
types from the granted permission names (`READ_PLANNED_EXERCISE` -> `PlannedExercise` or
`PlannedExerciseSession`, kept only if the SDK maps that class back to the same permission) and
from the fallback adapters already built in the process. Fallback adapters are cached per class.

How it converts (kotlin-reflect):

- **Write.** JS keys map to constructor parameter names. It uses the primary constructor if it
  is public, otherwise the public constructor whose required parameters are all present. Missing
  optional parameters keep their defaults; unknown JS keys are ignored. `metadata` goes through
  `convertMetadataFromJSMap`. Units are `{ value, unit }`, and `unit` names a companion factory
  (`Mass.kilograms`). `Percentage` is a bare number. `ZoneOffset` is an id string or
  `{ id, totalSeconds }`. Sealed or abstract SDK classes (`ExerciseCompletionGoal`) are objects
  with a `type` key that names the subclass. Lists and nested SDK classes are recursive.
- **Read.** Public member properties, recursive, with the shared converters: `metadata` ->
  `convertMetadataToJSMap`, `ZoneOffset` -> `zoneOffsetToJsMap`, Mass / Length / Energy /
  Velocity / Power / Volume -> their `*ToJsMap`, other units -> every public `in*` property,
  `Percentage` -> number, `Instant` -> ISO string, `Long` -> Double, `ExerciseRouteResult` -> the
  same `{ type, route }` as `ReactExerciseSessionRecord`, subclasses of sealed or abstract SDK
  classes get a `type` key. A null unit is `null` (hand-written adapters return a zero map).
- **Aggregate.** The metrics are the static `AggregateMetric` fields of the record class, keyed
  by field name in the result, plus `dataOrigins`. Null values stay null.

The JS shape follows SDK names, so it can differ from a hand-written adapter for the same type
(for example `exerciseRouteResult` instead of `exerciseRoute`, `notes` instead of
`description`). `ReflectiveRecordAdapterTest` lists the known differences.

Errors: bad JS input is `InvalidRecordField` (`INVALID_RECORD_FIELD`), a type or field the
adapter cannot handle, or any other reflection failure, is `UnsupportedRecordField`
(`UNSUPPORTED_RECORD_FIELD`). Both name the record type and field path. SDK constructor
validation keeps its `IllegalArgumentException` (`ARGUMENT_VALIDATION_ERROR`).

R8: `android/proguard-rules.pro` is the consumer file (`consumerProguardFiles`). It keeps
`androidx.health.connect.client.records.**` and `units.**` with all members, `kotlin.Metadata`,
and the `RuntimeVisibleAnnotations`, `Signature`, `InnerClasses` and `EnclosingMethod`
attributes, because kotlin-reflect reads them. Remove a rule only after a minified release build
still writes and reads a fallback type on a device.

## SDK parity check

`SdkParityTest` (`android/src/test/.../utils/`) makes sure the library does not silently miss
SDK surface. It reads connect-client from the test classpath with reflection and compares it to:

- the TS snapshot `android/sdk-parity/ts-api.json`, written by `scripts/extract-ts-api.js` with
  the TypeScript compiler API (`yarn parity:ts`; CI runs it with `--check` and fails if stale);
- the hand-written adapters (`recordAdapters`, their `aggregateMetrics`, and the keys of
  `parseRecord` for a minimal SDK instance and of `parseAggregationResult`).

Dimensions (the `dimension` in the baseline):

| Dimension | SDK item | Covered when |
| --- | --- | --- |
| `recordAdapter` | concrete `Record` class | hand-written or reflective adapter resolves it |
| `recordTs` | concrete `Record` class | type is in the TS `RecordType` union |
| `recordField` | public constructor parameter | field of the TS record interface |
| `resultField` | public property | field of the TS result interface |
| `adapterRead` | public property (hand-written types) | key of the adapter's `parseRecord` map |
| `aggregateAdapter` | static `AggregateMetric` field | hand-written adapter requests it and returns it under the SDK name |
| `aggregateTs` | static `AggregateMetric` field | key of the TS aggregate result |
| `permission` | `HealthPermission` string | maps to a JS `accessType:recordType` (record class or special permission) |
| `permissionRequest` / `permissionGranted` | same | accepted by `requestPermission` / in the `getGrantedPermissions` type |
| `constant` | public static int on record, metadata, client and features classes | same value in a `src/constants.ts` object or TS enum (`constantGroups` maps prefixes) |
| `clientMethod` | `HealthConnectClient`, `PermissionController`, `HealthConnectFeatures` methods, `contracts` classes | mapped native method exists in `NativeHealthConnect.ts` (`clientMethods`) |

Not covered: the write side of hand-written adapters (for example, most interval adapters write
`startZoneOffset = null` even where TS declares it), nested object fields (samples, laps), and
the Kotlin permission mapping in `PermissionUtils` (the test mirrors it in `specialPermissions`).

Every gap must have an entry `{ dimension, key, reason }` in `android/sdk-parity/baseline.json`.
The test fails on a gap with no entry, on an entry that is no longer a gap (stale), and on an
entry whose reason is empty or `TODO`. The failure message prints the exact lines to add or
remove. The report is written to `android/build/reports/sdk-parity.md` (CI uploads it as the
`sdk-parity-report` artifact): a summary table per dimension, then every gap with its reason.

To regenerate the baseline on purpose (keeps existing reasons, drops stale entries, adds new
ones with reason `TODO` that you must replace):

```sh
cd example/android && ./gradlew :react-native-health-connect:testDebugUnitTest -PupdateParityBaseline
```

When Dependabot bumps connect-client, the `android-unit-tests` CI job fails with the new gaps.
For each one: support it (adapter, TS types, constants), or add a baseline line with an honest
reason. A new SDK record type already works through the reflective fallback, so its first gap is
usually `recordTs`. A new constant prefix or client method needs a row in `constantGroups` or
`clientMethods` once the library exposes it.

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

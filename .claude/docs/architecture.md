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
fails if the JS types and the registry differ.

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
| `recordAdapter` | concrete `Record` class | a hand-written adapter in `recordAdapters` handles it |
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

Not covered: the write side of hand-written adapters (a TS field that `parseWriteRecord` ignores
is not caught), nested object fields (samples, laps), and
the Kotlin permission mapping in `PermissionUtils` (the test mirrors it in `specialPermissions`).

Every gap must have an entry `{ dimension, key, reason }` in `android/sdk-parity/baseline.json`.
The test fails on a gap with no entry, on an entry that is no longer a gap (stale), and on an
entry whose reason is empty or `TODO`. The failure message prints the exact lines to add or
remove. The report is written to `android/build/reports/sdk-parity.md` (CI uploads it as the
`sdk-parity-report` artifact and adds it to the job summary): a summary table per dimension, then
any new or stale gaps, then every gap with its reason in a collapsed `<details>` block.

To regenerate the baseline on purpose (keeps existing reasons, drops stale entries, adds new
ones with reason `TODO` that you must replace):

```sh
cd example/android && ./gradlew :react-native-health-connect:testDebugUnitTest -PupdateParityBaseline
```

When Dependabot bumps connect-client, the `android-unit-tests` CI job fails with the new gaps.
For each one: support it (adapter, TS types, constants), or add a baseline line with an honest
reason. A new SDK record type shows up as a `recordAdapter` and a `recordTs` gap (plus its
permissions) until it has a hand-written adapter and TS types. A new constant prefix or client method needs a row in `constantGroups` or
`clientMethods` once the library exposes it.

## Error handling

`Promise.rejectWithException` in `utils/ExceptionsUtils.kt` turns an exception into a stable string
error code plus `userInfo` (`nativeErrorCode`, `nativeExceptionType`, `nativeMessage`):

- On Android 14+ the Jetpack client wraps the framework's `HealthConnectException` (as the
  exception itself or its cause). Its `errorCode` picks the code first (`codeForHealthConnectError`),
  for example `ERROR_RATE_LIMIT_EXCEEDED` → `RATE_LIMIT_EXCEEDED`. The class is matched by name, so
  it is never loaded on Android 13 and below.
- Otherwise an exception with "quota has been exceeded" in its message becomes `RATE_LIMIT_EXCEEDED`
  (how Android 13 and below report the quota, as a `RemoteException` in practice), and anything else
  gets its code from the exception type (`codeForException`).

The `HealthConnectErrorCode` union in `src/errors.ts` lists every code. New library-specific
exceptions go in `ExceptionsUtils.kt`, in the `when` block (otherwise they surface as
`UNKNOWN_ERROR`) **and** in that union; `ExceptionsUtilsTest` fails when the Kotlin codes and the
union differ.

## Permissions

Permission and exercise-route dialogs need an `ActivityResultRegistry`, which a native module does
not have. The library registers its contracts with `ReactContext.registerForActivityResult`
(React Native 0.89+), which binds them to the host `ReactActivity`'s registry. No `MainActivity`
changes are required from consumers. See
[../plans/activity-result-without-main-activity.md](../plans/activity-result-without-main-activity.md); it also
documents the approach that looks obvious but crashes on Android 14+.

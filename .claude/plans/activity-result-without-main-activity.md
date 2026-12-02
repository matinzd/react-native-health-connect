# Launching Health Connect contracts without touching MainActivity

## Context

Bare React Native consumers used to be required to edit `MainActivity`:

```kotlin
HealthConnectPermissionDelegate.setPermissionDelegate(this)
```

That existed purely because `ComponentActivity.registerForActivityResult` must be called **before
the activity reaches STARTED**. A native module is constructed far too late to do it itself, so the
library had to borrow the host's activity. Expo projects sidestepped this with a
`ReactActivityLifecycleListener` (`android-expo/.../HealthConnectPermissionReactActivityHandler.kt`);
bare RN has no equivalent hook.

Goal: remove the `MainActivity` requirement for both bare and Expo consumers.

## Approach that does NOT work: `startActivityForResult` + `ActivityEventListener`

The obvious idea is that `ActivityResultContract` is a plain object, decoupled from the launcher —
so you could call `contract.createIntent(...)` yourself, fire
`reactContext.startActivityForResult(...)`, and parse the result in an
`ActivityEventListener`.

**This crashes on Android 14+ (API 34+):**

```
android.content.ActivityNotFoundException: No Activity found to handle Intent
  { act=androidx.activity.result.contract.action.REQUEST_PERMISSIONS ... }
```

On U+, `PermissionController.createRequestPermissionResultContract(...)` delegates to
`ActivityResultContracts.RequestMultiplePermissions`, whose `createIntent` returns a **synthetic**
intent. Nothing in the system handles that action — only `ActivityResultRegistry` knows how to
service it. So the contract genuinely requires a registry, and this approach is a dead end.

Verified broken on an API 36 emulator.

## Implemented approach: `ReactContext.registerForActivityResult` (React Native 0.89+)

React Native 0.89 added `ReactContext.registerForActivityResult`
([react/react-native#57798](https://github.com/react/react-native/pull/57798)). A native module
can register a contract at any time. The returned launcher binds to the host `ReactActivity`'s
own `ActivityResultRegistry` when an Activity resumes, and a `launch()` made before that is queued.
This needs no consumer changes, no extra activity and no manifest entry.

This makes the library require React Native 0.89 or higher (breaking change, 5.0.0). Apps on 0.88
or lower stay on 4.x.

### Files

- **`.../permissions/HealthConnectPermissionLauncher.kt`**
  - Owned by `HealthConnectManager`. Registers two launchers in field initializers, with itself
    as the `owner`: `RequestPermissionsContract` and `ExerciseRouteRequestContract`.
  - The registration key is `"<owner class>:<contract class>"`, so the owner must be a named class
    (not an anonymous object) and the names must survive R8. `android/proguard-rules.pro` keeps
    them.
  - One request at a time: an `AtomicReference<CompletableDeferred>` is set with compare-and-set
    (`REQUEST_ALREADY_IN_PROGRESS` otherwise).
  - Throws `ACTIVITY_NOT_AVAILABLE` when there is no current Activity, because the launcher would
    otherwise queue the request until an Activity resumes.
  - Uses the `onLaunchFailure` overload, so a launch that throws (for example an invalid
    permission string in `createIntent`) rejects the promise and does not hang.
  - The callbacks accept a result with nothing pending. After process death AndroidX delivers the
    result again, but the JS promise is gone.
  - A blank exercise route `recordId` is rejected before launch (`ARGUMENT_VALIDATION_ERROR`).

- **`.../permissions/RequestPermissionsContract.kt`**
  - The permission contract takes the provider package name in its constructor, but that name
    comes from JS at `initialize()`, after registration. This wrapper carries it in the launch
    input and creates the real contract in `createIntent`. `parseResult` does not use the provider
    package name (checked in the `connect-client` 1.1.0 source), so it uses the default contract.

### Deprecations / cleanup

- `HealthConnectPermissionDelegate` is a `@Deprecated` no-op, kept so existing `MainActivity`
  code still compiles. Remove in a future major.
- The `android-expo/` Expo module was removed. It existed only to register the delegate.
- Removed in 5.0: the transparent `HealthConnectPermissionActivity` that an earlier version of
  this branch used. It worked, but it went against Google's single-activity guidance.

## Rejected alternatives

- **Library-owned transparent activity.** Works without core support, but adds an activity to
  every consumer app and goes against the single-activity guidance. Replaced by the core API.
- **Auto-registering the delegate** from an `androidx.startup` `Initializer` and
  `registerActivityLifecycleCallbacks`. Never tested. It keeps a global singleton with `lateinit`
  launchers, binds to the most recently created activity (ambiguous and leak-prone in
  multi-activity apps), and pays a cost on every activity.

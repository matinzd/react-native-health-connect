# Background tasks

> Read Health Connect data on a schedule while your app is closed, with expo-background-task and the background read permission.

This library does not schedule background work itself. To read Health Connect data while your app
is closed, use a scheduler library to run a JavaScript task, and call this library from that task.

This guide uses [`expo-background-task`](https://docs.expo.dev/versions/latest/sdk/background-task/).
On Android it uses WorkManager. It also works in apps that are not Expo apps.

:::info What you get
- The task runs approximately every 15 minutes or more. Android decides the exact time and can
  delay it to save battery.
- The task can run when the app is closed. It does not run after the user force-stops the app
  from system settings.
- The task does not run while your app is in the foreground.
:::

## 1. Install the scheduler

```sh
npx expo install expo-background-task expo-task-manager @react-native-async-storage/async-storage
```

The example task in step 3 uses AsyncStorage to keep the changes token between runs. You can use
a different persistent storage instead.

If your app does not use Expo, [install the `expo` package](https://docs.expo.dev/bare/installing-expo-modules/)
first. These packages contain native code, so build the app again after you install them. Expo Go
does not run background tasks. Use a development build or a release build.

:::warning Release builds with R8
WorkManager stores its jobs in a Room database. If R8 minifies your release build, it can remove
the constructor of that database, and the app crashes at launch with
`NoSuchMethodException: androidx.work.impl.WorkDatabase_Impl.<init>`. Add this keep rule:

```proguard title="android/app/proguard-rules.pro"
-keep class * extends androidx.room.RoomDatabase { <init>(); }
```

With Expo, add it with the
[`expo-build-properties`](https://docs.expo.dev/versions/latest/sdk/build-properties/) plugin:

```json title="app.json"
["expo-build-properties", {
  "android": {
    "extraProguardRules": "-keep class * extends androidx.room.RoomDatabase { <init>(); }"
  }
}]
```
:::

## 2. Declare the background read permission

To read data while your app is in the background, the app must have the
`READ_HEALTH_DATA_IN_BACKGROUND` permission. Without it, reads fail with `PERMISSION_ERROR`.

```diff title="android/app/src/main/AndroidManifest.xml"
 <manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <uses-permission android:name="android.permission.health.READ_STEPS"/>
+   <uses-permission android:name="android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND"/>
```

With Expo, add the permission to `app.json` instead:

```json title="app.json"
{
  "expo": {
    "android": {
      "permissions": [
        "android.permission.health.READ_STEPS",
        "android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND"
      ]
    }
  }
}
```

Then request it with your other permissions, while your app is in the foreground. See
[Background Access Permission](https://matinzd.github.io/react-native-health-connect/next/docs/next/api/methods/backgroundAccessPermission.md).

```ts
await requestPermission([
  { accessType: 'read', recordType: 'Steps' },
  { accessType: 'read', recordType: 'BackgroundAccessPermission' },
]);
```

Not all devices support background reads. If a device does not support them, the permission is
not granted. Check support first with
[`getFeatureStatus(HealthConnectFeature.READ_HEALTH_DATA_IN_BACKGROUND)`](https://matinzd.github.io/react-native-health-connect/next/docs/next/api/methods/getFeatureStatus.md),
and check the result of `getGrantedPermissions` before you rely on it.

## 3. Define the task

Define the task at the top level of a file, outside of all components, and import that file from
your app's entry file. Android can start the task when no screen is open, so the task must not
depend on React state.

The task runs in a new JavaScript context when the app is closed, so:

- Call [`initialize`](https://matinzd.github.io/react-native-health-connect/next/docs/next/api/methods/initialize.md) at the start of each run.
- Do not call `requestPermission`. It needs a visible activity and fails in the background.

This example uses [`getChanges`](https://matinzd.github.io/react-native-health-connect/next/docs/next/api/methods/getChanges.md) to read only the records that
changed since the last run. It keeps the changes token in storage between runs.

```ts title="src/healthSyncTask.ts"
import * as BackgroundTask from 'expo-background-task';
import * as TaskManager from 'expo-task-manager';
import AsyncStorage from '@react-native-async-storage/async-storage';
import {
  getChanges,
  getGrantedPermissions,
  initialize,
} from 'react-native-health-connect';

export const HEALTH_SYNC_TASK = 'health-connect-sync';
const TOKEN_KEY = 'health-connect-changes-token';

TaskManager.defineTask(HEALTH_SYNC_TASK, async () => {
  try {
    if (!(await initialize())) {
      return BackgroundTask.BackgroundTaskResult.Failed;
    }

    const granted = await getGrantedPermissions();
    const canReadInBackground = granted.some(
      (p) => p.recordType === 'BackgroundAccessPermission'
    );
    if (!canReadInBackground) {
      return BackgroundTask.BackgroundTaskResult.Failed;
    }

    let changesToken = (await AsyncStorage.getItem(TOKEN_KEY)) ?? undefined;
    let hasMore = true;

    while (hasMore) {
      const result = await getChanges({
        recordTypes: ['Steps'],
        changesToken,
      });

      if (result.changesTokenExpired) {
        // The token is older than 30 days. Start again and do a full read with readRecords.
        await AsyncStorage.removeItem(TOKEN_KEY);
        return BackgroundTask.BackgroundTaskResult.Failed;
      }

      if (result.upsertionChanges.length > 0 || result.deletionChanges.length > 0) {
        await uploadToServer(result.upsertionChanges, result.deletionChanges);
      }

      changesToken = result.nextChangesToken;
      await AsyncStorage.setItem(TOKEN_KEY, changesToken);
      hasMore = result.hasMore;
    }

    return BackgroundTask.BackgroundTaskResult.Success;
  } catch (error) {
    console.error('Health Connect sync failed', error);
    return BackgroundTask.BackgroundTaskResult.Failed;
  }
});
```

Import the file from your entry file, so that the task exists before Android starts it:

```js title="index.js"
import { registerRootComponent } from 'expo';
import './src/healthSyncTask';
import App from './App';

registerRootComponent(App);
```

- In an app without Expo, import the file before `AppRegistry.registerComponent(...)`.
- With Expo Router, import the file at the top of `app/_layout.tsx`.

:::note
If you request `recordTypes` in the first `getChanges` call without a token, you get a token and
no changes. The changes start from the time of that call. Do a first full read with
[`readRecords`](https://matinzd.github.io/react-native-health-connect/next/docs/next/api/methods/readRecords.md) if you need older data.
:::

## 4. Schedule the task

Register the task after the user grants permissions. The registration stays after the app
restarts and after the device reboots, so you only need to do it once.

```ts
import * as BackgroundTask from 'expo-background-task';
import { HEALTH_SYNC_TASK } from './healthSyncTask';

await BackgroundTask.registerTaskAsync(HEALTH_SYNC_TASK, {
  minimumInterval: 60, // minutes, 15 or more
});
```

To stop the task:

```ts
await BackgroundTask.unregisterTaskAsync(HEALTH_SYNC_TASK);
```

If the task is already registered, `registerTaskAsync` does not change its options. To change
`minimumInterval`, unregister the task first, then register it again.

## 5. Test the task

Background tasks are difficult to test because Android decides when they run. You can start them
yourself with `adb`. This works in a release build and tests the real case, where the app is
closed:

1. Open the app and register the task. Then swipe the app away from the recent apps screen.
2. Find the job ID:

   ```sh
   adb shell dumpsys jobscheduler <your.package.name> | grep "JOB "
   ```

   On Android 14 and later, the line looks like this. The job ID is the number after the `/`,
   here `0`:

   ```text
   JOB androidx.work.systemjobscheduler:u0a472/0: ... #BackgroundTaskWork#@androidx.work.systemjobscheduler@<your.package.name>/...
   ```

3. Run the job:

   ```sh
   # Android 14 and later
   adb shell cmd jobscheduler run -f -n androidx.work.systemjobscheduler <your.package.name> <JOB_ID>

   # Android 13 and earlier
   adb shell cmd jobscheduler run -f <your.package.name> <JOB_ID>
   ```

4. Look at the output:

   ```sh
   adb logcat -s ReactNativeJS BackgroundTaskWork BackgroundTaskScheduler TaskService
   ```

:::tip
- Each run schedules a new job with a new job ID. Find the job ID again before each run.
- When the app process is not running, WorkManager can reschedule the job while it starts, and
  the first forced run does nothing. If you see no output, run the same command again.
:::

`BackgroundTask.triggerTaskWorkerForTestingAsync()` is also available in development builds. On
Android it does nothing while the app is in the foreground, so call it when the app goes to the
background, for example from an `AppState` listener. It runs the task in the JavaScript context
that is already open, so it does not test a closed app.

```ts
AppState.addEventListener('change', (state) => {
  if (state === 'background') {
    BackgroundTask.triggerTaskWorkerForTestingAsync();
  }
});
```

## Limits

- **Rate limits.** Health Connect allows fewer calls in the background than in the foreground.
  Use `getChanges` instead of reading full time ranges on each run.
- **Data history.** Without the `READ_HEALTH_DATA_HISTORY` permission
  (`{ accessType: 'read', recordType: 'ReadHealthDataHistory' }` in
  [`requestPermission`](https://matinzd.github.io/react-native-health-connect/next/docs/next/api/methods/requestPermission.md)), you can read only the 30 days of
  data before the user first granted a permission.
- **Changes tokens** expire after 30 days. If the task does not run for 30 days, do a full read
  again.
- **Device makers.** Some device makers stop background work more than standard Android does. See
  [dontkillmyapp.com](https://dontkillmyapp.com).
- **Time limit.** WorkManager stops a task after approximately 10 minutes. Keep each run short.
- **Network.** On Android, `expo-background-task` runs the task only when the device has a network
  connection.

## Other schedulers

You can use other libraries that run a headless JavaScript task, for example
[`react-native-background-fetch`](https://github.com/transistorsoft/react-native-background-fetch).
The steps are the same: declare and request `BackgroundAccessPermission`, call `initialize` in the
task, and do not call `requestPermission` in the task.

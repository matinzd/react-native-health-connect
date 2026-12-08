# Exceptions

> The error codes that React Native Health Connect methods reject with, and what each one means.

The SDK throws exceptions for operations when an issue is encountered and you should make sure that these are appropriately caught and handled. Each exception contains a code and a message that describes the error. In general, the following exceptions may occur:

- `PERMISSION_ERROR` - This exception is thrown when the SDK does not have the required permissions to perform the operation. You need to define nessesary permissions inside your application manifest as described [here](https://matinzd.github.io/react-native-health-connect/next/docs/next/permissions.md).
- `SDK_VERSION_ERROR` - This exception is thrown when the SDK version is incompatible with the service or the operation being performed.
- `IO_EXCEPTION` - This exception is thrown when there is an issue with input/output operations, such as file reading or writing.
- `SERVICE_UNAVAILABLE` - This exception is thrown when the service that the SDK is trying to connect to is unavailable on device or not supported, or for another `IllegalStateException` that none of the codes below covers.
- `ARGUMENT_VALIDATION_ERROR` - This exception is thrown when one or more of the arguments passed to a method is invalid.
- `UNDERLYING_ERROR` - This exception is thrown when there is an error with the underlying service or technology the SDK is using.
- `RATE_LIMIT_EXCEEDED` - This exception is thrown when your app has used up its Health Connect read or write quota. Wait before you retry, and make fewer calls, especially in the background. See [Plan to avoid rate limiting](https://developer.android.com/health-and-fitness/guides/health-connect/plan/rate-limiting).
- `DATA_SYNC_IN_PROGRESS` - This exception is thrown when Health Connect is syncing data and blocks reads and writes (Android 14 and later). Retry later.
- `UNSUPPORTED_OPERATION` - This exception is thrown when Health Connect on this device does not support the operation right now (Android 14 and later). It may work later.
- `INTERNAL_ERROR` - This exception is thrown when Health Connect has an internal error that your app cannot fix (Android 14 and later).
- `INVALID_RECORD_TYPE` - This exception is thrown when the type of record passed to a method is not valid.
- `CLIENT_NOT_INITIALIZED` - This exception is thrown when the SDK client has not been properly initialized.
- `INVALID_TEMPERATURE` - This exception is thrown when an invalid temperature value is passed to a method.
- `INVALID_ENERGY` - This exception is thrown when an invalid energy value is passed to a method.
- `INVALID_BLOOD_GLUCOSE_LEVEL` - This exception is thrown when an invalid blood glucose value is passed to a method.
- `INVALID_BLOOD_PRESSURE` - This exception is thrown when an invalid blood pressure value is passed to a method.
- `INVALID_MASS` - This exception is thrown when an invalid mass value is passed to a method.
- `INVALID_POWER` - This exception is thrown when an invalid power value is passed to a method.
- `INVALID_VELOCITY` - This exception is thrown when an invalid velocity value is passed to a method.
- `INVALID_LENGTH` - This exception is thrown when an invalid length value is passed to a method.
- `INVALID_VOLUME` - This exception is thrown when an invalid volume value is passed to a method.
- `INVALID_TIME_RANGE_FILTER` - This exception is thrown when a time range filter is missing, or does not have the start or end time that its operator needs.
- `EXERCISE_ROUTE_ACCESS_DENIED` - This exception is thrown by `requestExerciseRoute` when the user does not give access to the exercise route.
- `AGGREGATION_NOT_SUPPORTED` - This exception is thrown for some records that does not support aggregation metrics.
- `ACTIVITY_NOT_AVAILABLE` - This exception is thrown by `requestPermission` and `requestExerciseRoute` when no activity is available to show the dialog, for example when the app is in the background.
- `REQUEST_ALREADY_IN_PROGRESS` - This exception is thrown by `requestPermission` and `requestExerciseRoute` when a permission or exercise route dialog is already open. Wait for the first request to finish before you start a new one.
- `UNKNOWN_ERROR` - This exception is thrown when the SDK encounters an error that is not covered by any other specific exception.

## Health Connect error details

When a method rejects, `error.userInfo` carries Health Connect's own details:

| Field | Type | Description |
| --- | --- | --- |
| `nativeErrorCode` | `number \| null` | The [`HealthConnectException` error code](https://developer.android.com/reference/android/health/connect/HealthConnectException#constants), for example `7` for `ERROR_RATE_LIMIT_EXCEEDED`. Only Android 14 and later report one (and not for `ERROR_REMOTE`, which the Jetpack client turns into a `RemoteException`). `null` on Android 13 and below and for errors from this library. |
| `nativeExceptionType` | `string` | Class name of the original exception, for example `android.health.connect.HealthConnectException` or `android.os.RemoteException`. |
| `nativeMessage` | `string \| null` | Message of the original exception (the `HealthConnectException` if there is one). Health Connect's own message can start with its class name, for example `android.health.connect.HealthConnectException: API call quota exceeded, ...`. |

```ts
import type { HealthConnectNativeError } from 'react-native-health-connect';

try {
  await readRecords('Steps', { timeRangeFilter });
} catch (e) {
  const error = e as HealthConnectNativeError;
  if (error.code === 'RATE_LIMIT_EXCEEDED') {
    // Back off and retry later.
  }
  console.log(error.userInfo?.nativeErrorCode, error.userInfo?.nativeMessage);
}
```

Errors thrown in JavaScript before a native call, such as `insertRecords` with mixed record types, do not have `userInfo`, so read it with `?.`.

### How Health Connect errors map to codes

On Android 14 and later, the code comes from `HealthConnectException.errorCode`:

| `HealthConnectException` error | Code |
| --- | --- |
| `ERROR_RATE_LIMIT_EXCEEDED` | `RATE_LIMIT_EXCEEDED` |
| `ERROR_DATA_SYNC_IN_PROGRESS` | `DATA_SYNC_IN_PROGRESS` |
| `ERROR_UNSUPPORTED_OPERATION` | `UNSUPPORTED_OPERATION` |
| `ERROR_INTERNAL` | `INTERNAL_ERROR` |
| `ERROR_IO` | `IO_EXCEPTION` |
| `ERROR_SECURITY` | `PERMISSION_ERROR` |
| `ERROR_INVALID_ARGUMENT` | `ARGUMENT_VALIDATION_ERROR` |
| `ERROR_REMOTE` | `UNDERLYING_ERROR` |
| `ERROR_UNKNOWN` or a newer code | by exception type, as on Android 13 and below |

On Android 13 and below, Health Connect does not report an error code, so the code comes from the exception type. An error whose message says the request quota has been exceeded (a `RemoteException` in practice) is `RATE_LIMIT_EXCEEDED`.

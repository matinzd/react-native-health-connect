export class HealthConnectError extends Error {
  constructor(message: string, method: string, readonly code?: string) {
    super(`HealthConnect.${method}: ${message}`);
  }
}

/** The `code` a rejected native call carries. */
export type HealthConnectErrorCode =
  | 'PERMISSION_ERROR'
  | 'SDK_VERSION_ERROR'
  | 'IO_EXCEPTION'
  | 'SERVICE_UNAVAILABLE'
  | 'ARGUMENT_VALIDATION_ERROR'
  | 'UNDERLYING_ERROR'
  | 'RATE_LIMIT_EXCEEDED'
  | 'DATA_SYNC_IN_PROGRESS'
  | 'UNSUPPORTED_OPERATION'
  | 'INTERNAL_ERROR'
  | 'INVALID_RECORD_TYPE'
  | 'CLIENT_NOT_INITIALIZED'
  | 'INVALID_TEMPERATURE'
  | 'INVALID_ENERGY'
  | 'INVALID_POWER'
  | 'INVALID_BLOOD_GLUCOSE_LEVEL'
  | 'INVALID_BLOOD_PRESSURE'
  | 'INVALID_MASS'
  | 'INVALID_VELOCITY'
  | 'INVALID_LENGTH'
  | 'INVALID_VOLUME'
  | 'INVALID_TIME_RANGE_FILTER'
  | 'EXERCISE_ROUTE_ACCESS_DENIED'
  | 'AGGREGATION_NOT_SUPPORTED'
  | 'ACTIVITY_NOT_AVAILABLE'
  | 'REQUEST_ALREADY_IN_PROGRESS'
  | 'UNKNOWN_ERROR';

/** Health Connect's own details for a rejected native call, in `error.userInfo`. */
export interface HealthConnectErrorUserInfo {
  /**
   * `HealthConnectException.errorCode` (for example `7` for `ERROR_RATE_LIMIT_EXCEEDED`).
   * Only Android 14+ provides one; `null` on Android 13 and below, and for library errors.
   */
  nativeErrorCode: number | null;
  /** Class name of the original exception, for example `android.health.connect.HealthConnectException`. */
  nativeExceptionType: string;
  /** Message of the original exception (the `HealthConnectException` if there is one). */
  nativeMessage: string | null;
}

/** The error a native method rejects with. */
export interface HealthConnectNativeError extends Error {
  code: HealthConnectErrorCode;
  /** Missing for errors thrown in JavaScript, and on iOS. */
  userInfo?: HealthConnectErrorUserInfo;
}

---
description: "The error codes that React Native Health Connect methods reject with, and what each one means."
sidebar_position: 3
title: Exceptions
---

## Exceptions

The SDK throws exceptions for operations when an issue is encountered and you should make sure that these are appropriately caught and handled. Each exception contains a code and a message that describes the error. In general, the following exceptions may occur:

- `PERMISSION_ERROR` - This exception is thrown when the SDK does not have the required permissions to perform the operation. You need to define nessesary permissions inside your application manifest as described [here](../permissions.md).
- `SDK_VERSION_ERROR` - This exception is thrown when the SDK version is incompatible with the service or the operation being performed.
- `IO_EXCEPTION` - This exception is thrown when there is an issue with input/output operations, such as file reading or writing.
- `SERVICE_UNAVAILABLE` - This exception is thrown when the service that the SDK is trying to connect to is unavailable on device or not supported.
- `ARGUMENT_VALIDATION_ERROR` - This exception is thrown when one or more of the arguments passed to a method is invalid.
- `UNDERLYING_ERROR` - This exception is thrown when there is an error with the underlying service or technology the SDK is using.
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
- `INVALID_RECORD_FIELD` - This exception is thrown when a record type without a dedicated adapter gets a missing or invalid field value. The message names the record type and field.
- `UNSUPPORTED_RECORD_FIELD` - This exception is thrown when a record type without a dedicated adapter has a field that the library cannot convert. The message names the record type and field.
- `UNKNOWN_ERROR` - This exception is thrown when the SDK encounters an error that is not covered by any other specific exception.

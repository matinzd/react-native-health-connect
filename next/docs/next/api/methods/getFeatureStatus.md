# getFeatureStatus

> Check whether a Health Connect feature, such as background reads or reading data history, is available on the device before you request its permissions.

# `getFeatureStatus`

Checks whether a Health Connect feature is available on the device. Some features depend on the
version of Health Connect installed on the device, so they are not available everywhere. Check a
feature before you request the permissions it needs; if it is unavailable, the permission dialog
does not grant those permissions.

Call [`initialize`](https://matinzd.github.io/react-native-health-connect/next/docs/next/api/methods/initialize.md) first. The method rejects with `CLIENT_NOT_INITIALIZED`
if the client is not initialized.

# Method

```ts
getFeatureStatus(
  feature: (typeof HealthConnectFeature)[keyof typeof HealthConnectFeature]
): Promise<(typeof FeatureStatus)[keyof typeof FeatureStatus]>;
```

`feature` is one of the `HealthConnectFeature` constants:

| **Constant**                    | **Feature**                                                                                         |
| ------------------------------- | --------------------------------------------------------------------------------------------------- |
| `READ_HEALTH_DATA_IN_BACKGROUND` | Reading data in the background ([Background Access Permission](https://matinzd.github.io/react-native-health-connect/next/docs/next/api/methods/backgroundAccessPermission.md)). |
| `READ_HEALTH_DATA_HISTORY`      | Reading data older than 30 days ([Read Health Data History Permission](https://matinzd.github.io/react-native-health-connect/next/docs/next/api/methods/readHealthDataHistoryPermission.md)). |
| `SKIN_TEMPERATURE`              | `SkinTemperature` records.                                                                          |
| `PLANNED_EXERCISE`              | `PlannedExerciseSession` records.                                                                   |
| `MINDFULNESS_SESSION`           | `MindfulnessSession` records.                                                                       |
| `PERSONAL_HEALTH_RECORD`        | Personal health records (medical data).                                                             |
| `ACTIVITY_INTENSITY`            | `ActivityIntensity` records.                                                                        |

The result is `FeatureStatus.AVAILABLE` or `FeatureStatus.UNAVAILABLE`.

# Example

Check that the device supports background reads before you request the background permission:

```ts
import {
  FeatureStatus,
  getFeatureStatus,
  HealthConnectFeature,
  initialize,
  requestPermission,
} from 'react-native-health-connect';

const requestBackgroundRead = async () => {
  await initialize();

  const status = await getFeatureStatus(
    HealthConnectFeature.READ_HEALTH_DATA_IN_BACKGROUND
  );

  if (status !== FeatureStatus.AVAILABLE) {
    console.log('Background reads are not available on this device');
    return;
  }

  await requestPermission([
    { accessType: 'read', recordType: 'Steps' },
    { accessType: 'read', recordType: 'BackgroundAccessPermission' },
  ]);
};
```

## Android Implementation

Under the hood, this calls `HealthConnectClient.features.getFeatureStatus` with the matching
`HealthConnectFeatures.FEATURE_*` constant. See the
[Android docs](https://developer.android.com/health-and-fitness/guides/health-connect/develop/read-data#background-read).

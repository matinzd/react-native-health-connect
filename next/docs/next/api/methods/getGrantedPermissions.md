# getGrantedPermissions

> Returns a set of all health permissions granted by the user to the calling provider app.

# `getGrantedPermissions`

:::caution Results are stale after calling `revokeAllPermissions`

If your app called [`revokeAllPermissions`](https://matinzd.github.io/react-native-health-connect/next/docs/next/api/methods/revokeAllPermissions.md), this keeps returning the revoked permissions until the app process restarts. That is a Health Connect platform limitation — see [`revokeAllPermissions`](https://matinzd.github.io/react-native-health-connect/next/docs/next/api/methods/revokeAllPermissions.md) for details and for what to do instead.

:::

# Method

```ts
getGrantedPermissions(): Promise<
  (
    | Permission
    | WriteExerciseRoutePermission
    | BackgroundAccessPermission
    | ReadHealthDataHistoryPermission
  )[]
>
```

Special permissions come back in the same shape that [`requestPermission`](https://matinzd.github.io/react-native-health-connect/next/docs/next/api/methods/requestPermission.md) uses for them, for example `{ accessType: 'read', recordType: 'ReadHealthDataHistory' }`.

# Example

```ts
import { getGrantedPermissions } from 'react-native-health-connect';

const readGrantedPermissions = () => {
  getGrantedPermissions().then((permissions) => {
    console.log('Granted permissions ', { permissions });
  });
};
```

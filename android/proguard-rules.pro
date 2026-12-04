-keep class dev.matinzd.healthconnect.records.** { *; }
# ReactContext.registerForActivityResult builds its registration keys from the owner and contract
# class names. Keep them, so a result delivered after process death or an app update finds its
# launcher.
-keepnames class dev.matinzd.healthconnect.permissions.HealthConnectPermissionLauncher
-keepnames class dev.matinzd.healthconnect.permissions.RequestPermissionsContract
-keepnames class androidx.health.connect.client.contracts.ExerciseRouteRequestContract

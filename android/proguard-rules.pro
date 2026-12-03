-keep class dev.matinzd.healthconnect.records.** { *; }

# ReflectiveRecordAdapter builds and reads Health Connect records with kotlin-reflect. Keep the
# record and unit classes with their constructors, properties, companions (unit factories) and
# static AggregateMetric fields, and the Kotlin metadata that kotlin-reflect reads.
-keep class androidx.health.connect.client.records.** { *; }
-keep class androidx.health.connect.client.units.** { *; }
-keep class kotlin.Metadata { *; }
-keepattributes RuntimeVisibleAnnotations,Signature,InnerClasses,EnclosingMethod

# ReactContext.registerForActivityResult builds its registration keys from the owner and contract
# class names. Keep them, so a result delivered after process death or an app update finds its
# launcher.
-keepnames class dev.matinzd.healthconnect.permissions.HealthConnectPermissionLauncher
-keepnames class dev.matinzd.healthconnect.permissions.RequestPermissionsContract
-keepnames class androidx.health.connect.client.contracts.ExerciseRouteRequestContract

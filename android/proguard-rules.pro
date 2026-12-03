-keep class dev.matinzd.healthconnect.records.** { *; }

# ReflectiveRecordAdapter builds and reads Health Connect records with kotlin-reflect. Keep the
# record and unit classes with their constructors, properties, companions (unit factories) and
# static AggregateMetric fields, and the Kotlin metadata that kotlin-reflect reads.
-keep class androidx.health.connect.client.records.** { *; }
-keep class androidx.health.connect.client.units.** { *; }
-keep class kotlin.Metadata { *; }
-keepattributes RuntimeVisibleAnnotations,Signature,InnerClasses,EnclosingMethod

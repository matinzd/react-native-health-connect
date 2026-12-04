package dev.matinzd.healthconnect.permissions

import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.WeightRecord
import com.facebook.react.bridge.JavaOnlyArray
import org.junit.Assert.assertEquals
import org.junit.Test

class PermissionUtilsTest {
  @Test
  fun toReactPermissionsReturnsGrantedSpecialPermissions() {
    val granted = setOf(
      HealthPermission.getReadPermission(WeightRecord::class),
      HealthPermission.PERMISSION_WRITE_EXERCISE_ROUTE,
      HealthPermission.PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND,
      HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY,
    )

    assertEquals(
      listOf(
        ReactPermission(AccessType.READ, "Weight"),
        ReactPermission(AccessType.WRITE, "ExerciseRoute"),
        ReactPermission(AccessType.READ, "BackgroundAccessPermission"),
        ReactPermission(AccessType.READ, "ReadHealthDataHistory"),
      ),
      PermissionUtils.toReactPermissions(granted),
    )
  }

  @Test
  fun toReactPermissionsRoundTripsRequestedSpecialPermissions() {
    // parsePermissions reads the bridged array as a list of HashMaps.
    val requested = JavaOnlyArray.from(
      listOf(
        hashMapOf("accessType" to "write", "recordType" to "ExerciseRoute"),
        hashMapOf("accessType" to "read", "recordType" to "BackgroundAccessPermission"),
        hashMapOf("accessType" to "read", "recordType" to "ReadHealthDataHistory"),
      )
    )

    val granted = PermissionUtils.toReactPermissions(PermissionUtils.parsePermissions(requested))

    assertEquals(
      setOf(
        ReactPermission(AccessType.WRITE, "ExerciseRoute"),
        ReactPermission(AccessType.READ, "BackgroundAccessPermission"),
        ReactPermission(AccessType.READ, "ReadHealthDataHistory"),
      ),
      granted.toSet(),
    )
  }
}

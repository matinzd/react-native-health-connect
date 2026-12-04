package dev.matinzd.healthconnect.permissions

import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import com.facebook.react.bridge.ReadableArray
import com.facebook.react.bridge.WritableNativeArray
import dev.matinzd.healthconnect.utils.InvalidRecordType
import dev.matinzd.healthconnect.utils.recordAdapters
import dev.matinzd.healthconnect.utils.recordAdaptersByType

class PermissionUtils {
  companion object {
    fun parsePermissions(reactPermissions: ReadableArray): Set<String> {
      return reactPermissions.toArrayList().mapNotNull {
        it as HashMap<*, *>
        val recordType = it["recordType"]
        val accessType = it["accessType"]

        if (accessType == "write" && recordType == "ExerciseRoute") {
          return@mapNotNull HealthPermission.PERMISSION_WRITE_EXERCISE_ROUTE
        }

        if (accessType == "read" && recordType == "ReadHealthDataHistory") {
          return@mapNotNull HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY
        }

        if (accessType == "read" && recordType == "BackgroundAccessPermission") {
          return@mapNotNull HealthPermission.PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND
        }

        val recordClass = recordAdaptersByType[recordType]?.recordClass ?: throw InvalidRecordType()

        when (accessType) {
          "write" -> HealthPermission.getWritePermission(recordClass)
          "read" -> HealthPermission.getReadPermission(recordClass)
          else -> null
        }
      }.toSet()
    }

    suspend fun getGrantedPermissions(permissionController: PermissionController): WritableNativeArray {
      return mapPermissionResult(permissionController.getGrantedPermissions())
    }

    fun mapPermissionResult(grantedPermissions: Set<String>): WritableNativeArray {
      return WritableNativeArray().apply {
        for (permission in toReactPermissions(grantedPermissions)) {
          pushMap(permission.toReadableMap())
        }
      }
    }

    fun toReactPermissions(grantedPermissions: Set<String>): List<ReactPermission> {
      return buildList {
        // Handle regular permissions
        for (adapter in recordAdapters) {
          val recordType = adapter.recordType
          val readPermissionForRecord = HealthPermission.getReadPermission(adapter.recordClass)
          val writePermissionForRecord = HealthPermission.getWritePermission(adapter.recordClass)

          if (grantedPermissions.contains(readPermissionForRecord)) {
            add(ReactPermission(AccessType.READ, recordType))
          }

          if (grantedPermissions.contains(writePermissionForRecord)) {
            add(ReactPermission(AccessType.WRITE, recordType))
          }
        }

        // Handle special permissions
        if (grantedPermissions.contains(HealthPermission.PERMISSION_WRITE_EXERCISE_ROUTE)) {
          add(ReactPermission(AccessType.WRITE, "ExerciseRoute"))
        }

        if (grantedPermissions.contains(HealthPermission.PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND)
        ) {
          add(ReactPermission(AccessType.READ, "BackgroundAccessPermission"))
        }

        if (grantedPermissions.contains(HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY)) {
          add(ReactPermission(AccessType.READ, "ReadHealthDataHistory"))
        }
      }
    }
  }
}

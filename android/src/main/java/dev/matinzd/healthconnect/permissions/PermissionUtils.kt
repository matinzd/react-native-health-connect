package dev.matinzd.healthconnect.permissions

import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import com.facebook.react.bridge.ReadableArray
import com.facebook.react.bridge.WritableNativeArray
import dev.matinzd.healthconnect.utils.InvalidRecordType
import dev.matinzd.healthconnect.utils.recordAdapters
import dev.matinzd.healthconnect.records.ReactHealthRecordImpl
import dev.matinzd.healthconnect.records.ReflectiveRecordAdapter
import dev.matinzd.healthconnect.utils.resolveRecordAdapter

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

        val recordClass = resolveRecordAdapter(recordType as? String)?.recordClass ?: throw InvalidRecordType()

        when (accessType) {
          "write" -> HealthPermission.getWritePermission(recordClass)
          "read" -> HealthPermission.getReadPermission(recordClass)
          else -> null
        }
      }.toSet()
    }

    /**
     * Fallback adapters for granted permissions of record types without a hand-written adapter.
     * The record type is derived from the permission name (READ_PLANNED_EXERCISE ->
     * PlannedExercise or PlannedExerciseSession) and kept only if the SDK maps that record class
     * back to the same permission. Fallback adapters already built in this process are included.
     */
    fun fallbackAdaptersFor(grantedPermissions: Set<String>): List<ReactHealthRecordImpl<*>> {
      val derived = grantedPermissions.flatMap { permission ->
        val name = permissionPrefix.find(permission)?.groupValues?.get(1) ?: return@flatMap emptyList()
        val type = name.lowercase().split('_').joinToString("") { part -> part.replaceFirstChar { it.uppercase() } }
        listOf(type, "${type}Session").mapNotNull { ReflectiveRecordAdapter.forType(it) }.filter {
          HealthPermission.getReadPermission(it.recordClass) == permission ||
            HealthPermission.getWritePermission(it.recordClass) == permission
        }
      }
      return (derived + ReflectiveRecordAdapter.cached()).distinctBy { it.recordType }.sortedBy { it.recordType }
    }

    private val permissionPrefix = Regex("^android\\.permission\\.health\\.(?:READ|WRITE)_([A-Z0-9_]+)$")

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
        for (adapter in recordAdapters + fallbackAdaptersFor(grantedPermissions)) {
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

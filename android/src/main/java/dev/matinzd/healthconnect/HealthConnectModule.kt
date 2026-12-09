package dev.matinzd.healthconnect

import com.facebook.react.bridge.*

class HealthConnectModule internal constructor(context: ReactApplicationContext) :
  NativeHealthConnectSpec(context) {

  private val manager = HealthConnectManager(context)

  override fun getSdkStatus(providerPackageName: String, promise: Promise) {
    return manager.getSdkStatus(providerPackageName, promise)
  }

  override fun openHealthConnectSettings() {
    manager.openHealthConnectSettings()
  }

  override fun openHealthConnectDataManagement(providerPackageName: String?) {
    manager.openHealthConnectDataManagement(providerPackageName)
  }

  override fun initialize(providerPackageName: String, promise: Promise) {
    return manager.initialize(providerPackageName, promise)
  }

  override fun getFeatureStatus(feature: Double, promise: Promise) {
    return manager.getFeatureStatus(feature.toInt(), promise)
  }

  override fun requestPermission(
    permissions: ReadableArray,
    promise: Promise
  ) {
    return manager.requestPermission(permissions, promise)
  }

  override fun requestExerciseRoute(
    recordId: String,
    promise: Promise
  ) {
    return manager.requestExerciseRoute(recordId, promise)
  }


  override fun getGrantedPermissions(promise: Promise) {
    return manager.getGrantedPermissions(promise)
  }

  override fun revokeAllPermissions(promise: Promise) {
    return manager.revokeAllPermissions(promise)
  }

  override fun insertRecords(records: ReadableArray, promise: Promise) {
    return manager.insertRecords(records, promise)
  }

  override fun readRecords(recordType: String, options: ReadableMap, promise: Promise) {
    return manager.readRecords(recordType, options, promise)
  }

  override fun readRecord(recordType: String, recordId: String, promise: Promise) {
    return manager.readRecord(recordType, recordId, promise)
  }

  override fun aggregateRecord(record: ReadableMap, promise: Promise) {
    return manager.aggregateRecord(record, promise)
  }

  override fun aggregateGroupByDuration(record: ReadableMap, promise: Promise) {
    return manager.aggregateGroupByDuration(record, promise)
  }

  override fun aggregateGroupByPeriod(record: ReadableMap, promise: Promise) {
    return manager.aggregateGroupByPeriod(record, promise)
  }

  override fun getChanges(options: ReadableMap, promise: Promise) {
    return manager.getChanges(options, promise)
  }

  override fun deleteRecordsByUuids(
    recordType: String,
    recordIdsList: ReadableArray,
    clientRecordIdsList: ReadableArray,
    promise: Promise
  ) {
    return manager.deleteRecordsByUuids(recordType, recordIdsList, clientRecordIdsList, promise)
  }

  override fun deleteRecordsByTimeRange(
    recordType: String,
    timeRangeFilter: ReadableMap,
    promise: Promise
  ) {
    return manager.deleteRecordsByTimeRange(recordType, timeRangeFilter, promise)
  }

  companion object {
    const val NAME = NativeHealthConnectSpec.NAME
  }
}

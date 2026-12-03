package dev.matinzd.healthconnect.permissions

import androidx.health.connect.client.contracts.ExerciseRouteRequestContract
import androidx.health.connect.client.records.ExerciseRoute
import com.facebook.react.bridge.ReactApplicationContext
import dev.matinzd.healthconnect.utils.ActivityNotAvailable
import dev.matinzd.healthconnect.utils.RequestAlreadyInProgress
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CompletableDeferred

/**
 * Launches the Health Connect permission and exercise route dialogs through
 * `ReactContext.registerForActivityResult` (React Native 0.89+). The contracts run on the
 * host ReactActivity's own ActivityResultRegistry, so the app needs no MainActivity code.
 */
class HealthConnectPermissionLauncher(private val reactContext: ReactApplicationContext) {
  private val pending = AtomicReference<CompletableDeferred<Any?>?>(null)

  private val permissionsLauncher = reactContext.registerForActivityResult(
    this, RequestPermissionsContract(), { granted -> complete(granted) }, { error -> fail(error) }
  )

  private val exerciseRouteLauncher = reactContext.registerForActivityResult(
    this, ExerciseRouteRequestContract(), { route -> complete(route) }, { error -> fail(error) }
  )

  @Suppress("UNCHECKED_CAST")
  suspend fun requestPermissions(
    providerPackageName: String, permissions: Set<String>
  ): Set<String> = launch {
    permissionsLauncher.launch(RequestPermissionsContract.Input(providerPackageName, permissions))
  } as Set<String>

  suspend fun requestExerciseRoute(recordId: String): ExerciseRoute? {
    require(recordId.isNotBlank()) { "recordId must not be empty" }
    return launch { exerciseRouteLauncher.launch(recordId) } as ExerciseRoute?
  }

  private suspend fun launch(start: () -> Unit): Any? {
    // The launcher would queue the request until an Activity resumes. Fail fast instead, so a
    // request made while the app is in the background does not wait without end.
    if (reactContext.currentActivity == null) throw ActivityNotAvailable()

    val deferred = CompletableDeferred<Any?>()
    if (!pending.compareAndSet(null, deferred)) throw RequestAlreadyInProgress()

    try {
      start()
      return deferred.await()
    } finally {
      pending.compareAndSet(deferred, null)
    }
  }

  // After process death AndroidX delivers the result again, but the JS promise is gone with the
  // old context. That is why both callbacks accept that nothing is pending.
  private fun complete(result: Any?) {
    pending.getAndSet(null)?.complete(result)
  }

  private fun fail(error: RuntimeException) {
    pending.getAndSet(null)?.completeExceptionally(error)
  }
}

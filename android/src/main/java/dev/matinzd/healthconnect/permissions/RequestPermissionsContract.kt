package dev.matinzd.healthconnect.permissions

import android.content.Context
import android.content.Intent
import androidx.activity.result.contract.ActivityResultContract
import androidx.health.connect.client.PermissionController

/**
 * The Health Connect permission contract, with the provider package name moved into the input.
 *
 * A contract is registered once, but the provider package name comes from JS in `initialize`.
 * So this contract creates the real one for each launch.
 */
internal class RequestPermissionsContract :
  ActivityResultContract<RequestPermissionsContract.Input, Set<String>>() {

  data class Input(val providerPackageName: String, val permissions: Set<String>)

  override fun createIntent(context: Context, input: Input): Intent =
    PermissionController.createRequestPermissionResultContract(input.providerPackageName)
      .createIntent(context, input.permissions)

  // Parsing the result does not use the provider package name, so the default one is correct.
  override fun parseResult(resultCode: Int, intent: Intent?): Set<String> =
    PermissionController.createRequestPermissionResultContract().parseResult(resultCode, intent)
}

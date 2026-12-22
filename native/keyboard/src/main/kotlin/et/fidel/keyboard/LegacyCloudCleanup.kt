package et.fidel.keyboard

import android.content.Context

/**
 * Earlier builds allowed users to paste provider API keys into the app. Remove
 * those credentials (and the old endpoint/model preferences) on upgrade.
 */
object LegacyCloudCleanup {
    fun purge(context: Context) {
        context.deleteSharedPreferences("fidel_cloud")
        runCatching { EncryptedStore.getInstance(context).purgeSecrets() }
    }
}

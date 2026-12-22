package et.fidel.keyboard

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Bundle

/** Invisible activity that requests RECORD_AUDIO on the first mic tap. */
object VoicePermissionBridge {
    var onGranted: (() -> Unit)? = null
    var onDenied: (() -> Unit)? = null

    fun clear() {
        onGranted = null
        onDenied = null
    }
}

class VoicePermissionActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            deliver(true)
            return
        }
        requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), REQUEST_CODE)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQUEST_CODE) return
        deliver(grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED)
    }

    private fun deliver(granted: Boolean) {
        if (granted) VoicePermissionBridge.onGranted?.invoke()
        else VoicePermissionBridge.onDenied?.invoke()
        VoicePermissionBridge.clear()
        finish()
    }

    companion object {
        private const val REQUEST_CODE = 4401
    }
}

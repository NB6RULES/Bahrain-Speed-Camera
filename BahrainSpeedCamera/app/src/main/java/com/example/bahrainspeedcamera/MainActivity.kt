package com.example.bahrainspeedcamera

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.lifecycleScope
import com.example.bahrainspeedcamera.drive.DriveStatus
import com.example.bahrainspeedcamera.service.LocationTrackingService
import com.example.bahrainspeedcamera.theme.BahrainSpeedCameraTheme
import com.example.bahrainspeedcamera.ui.MainScreen
import com.example.bahrainspeedcamera.ui.Tab
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val app get() = application as App
    private val tab = mutableStateOf(Tab.DRIVE)

    private val permissions = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        when {
            result[Manifest.permission.ACCESS_FINE_LOCATION] == true -> startDriving()
            // Android stops showing the prompt after two refusals, so the button has to lead somewhere.
            !shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION) -> startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dark = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(dark, dark)
        savedInstanceState?.getString("tab")?.let { tab.value = Tab.valueOf(it) }
        if (savedInstanceState == null) openRequestedTab(intent)

        lifecycleScope.launch {
            app.session.state.map { it.status == DriveStatus.LIVE || it.status == DriveStatus.TEST }
                .distinctUntilChanged().collect { on ->
                    if (on) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
        }
        setContent {
            BahrainSpeedCameraTheme {
                MainScreen(app, tab.value, onTab = { tab.value = it }, onAllowLocation = ::askForLocation)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openRequestedTab(intent)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("tab", tab.value.name)
    }

    override fun onResume() {
        super.onResume()
        startDriving()
        app.session.voice.applyLanguage()
        app.updates.onAppOpened()
    }

    private fun openRequestedTab(intent: Intent) {
        if (intent.getBooleanExtra(EXTRA_UPDATE, false)) tab.value = Tab.SETTINGS
    }

    private fun startDriving() {
        app.session.start()
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            LocationTrackingService.start(this)
        }
    }

    private fun askForLocation() {
        val wanted = mutableListOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (Build.VERSION.SDK_INT >= 33) wanted += Manifest.permission.POST_NOTIFICATIONS
        permissions.launch(wanted.toTypedArray())
    }

    companion object {
        private const val EXTRA_UPDATE = "show_update"

        fun pendingIntent(context: Context, showUpdate: Boolean = false): PendingIntent = PendingIntent.getActivity(
            context, if (showUpdate) 1 else 0,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra(EXTRA_UPDATE, showUpdate),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

package com.example.bahrainspeedcamera

import android.app.Activity
import android.app.Application
import android.os.Bundle
import com.example.bahrainspeedcamera.data.SettingsManager
import com.example.bahrainspeedcamera.drive.DriveSession
import com.example.bahrainspeedcamera.drive.DriveStatus
import com.example.bahrainspeedcamera.update.UpdateManager
import com.example.bahrainspeedcamera.update.UpdateWorker

class App : Application() {
    val settings by lazy { SettingsManager(this) }
    private val sessionHolder = lazy { DriveSession(this, settings) { isOnScreen } }
    val session by sessionHolder
    val updates by lazy { UpdateManager(this, settings) }

    /** True when it's safe to restart the app for an update: not on screen and not driving. */
    val isIdle: Boolean
        get() = startedActivities == 0 &&
            (!sessionHolder.isInitialized() ||
                session.state.value.status in setOf(DriveStatus.STOPPED, DriveStatus.NEEDS_PERMISSION))

    private var startedActivities = 0
    val isOnScreen: Boolean get() = startedActivities > 0

    override fun onCreate() {
        super.onCreate()
        Notifications.createChannels(this)
        UpdateWorker.schedule(this)
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityStarted(activity: Activity) { startedActivities++ }
            override fun onActivityStopped(activity: Activity) { startedActivities-- }
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
    }
}

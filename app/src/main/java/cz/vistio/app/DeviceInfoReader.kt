package cz.vistio.app

import android.app.ActivityManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import cz.vistio.ui.screens.DeviceInfo

fun readDeviceInfo(context: Context): DeviceInfo {
    val memory = ActivityManager.MemoryInfo()
    context.getSystemService(ActivityManager::class.java).getMemoryInfo(memory)

    val connectivity = context.getSystemService(ConnectivityManager::class.java)
    val capabilities = connectivity.getNetworkCapabilities(connectivity.activeNetwork)
    val metrics = context.resources.displayMetrics
    val megabyte = 1024L * 1024L

    return DeviceInfo(
        appVersion = BuildConfig.VERSION_NAME,
        model = "${Build.MANUFACTURER} ${Build.MODEL}",
        androidVersion = "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
        totalRamMb = memory.totalMem / megabyte,
        freeRamMb = memory.availMem / megabyte,
        screen = "${metrics.widthPixels} × ${metrics.heightPixels}, ${metrics.densityDpi} dpi",
        connected = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true,
    )
}

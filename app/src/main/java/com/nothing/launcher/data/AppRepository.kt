package com.nothing.launcher.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

class AppRepository(private val context: Context) {

    private val iconCache = ConcurrentHashMap<String, ImageBitmap>()
    private val iconSizePx = 128

    fun observeInstalledApps(): Flow<List<AppInfo>> = callbackFlow {
        trySend(loadApps())

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val pkg = intent?.data?.schemeSpecificPart
                if (pkg != null) {
                    iconCache.remove(pkg)
                }
                trySend(loadAppsSync())
            }
        }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }

        awaitClose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }.flowOn(Dispatchers.IO)

    suspend fun loadApps(): List<AppInfo> = withContext(Dispatchers.IO) {
        loadAppsSync()
    }

    private fun loadAppsSync(): List<AppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val selfPkg = context.packageName

        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        return resolveInfos
            .asSequence()
            .filter { it.activityInfo.packageName != selfPkg }
            .map { info ->
                val pkg = info.activityInfo.packageName
                val activity = info.activityInfo.name
                val label = info.loadLabel(pm).toString().trim()
                val cachedIcon = iconCache[pkg] ?: run {
                    val drawable = runCatching { info.loadIcon(pm) }.getOrNull()
                    drawable?.toCachedImageBitmap()?.also { iconCache[pkg] = it }
                }
                AppInfo(
                    packageName = pkg,
                    activityName = activity,
                    label = label,
                    icon = cachedIcon
                )
            }
            .distinctBy { "${it.packageName}/${it.activityName}" }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    private fun Drawable.toCachedImageBitmap(): ImageBitmap {
        if (this is BitmapDrawable && bitmap != null &&
            bitmap.width <= iconSizePx && bitmap.height <= iconSizePx
        ) {
            return bitmap.asImageBitmap()
        }
        val bmp = Bitmap.createBitmap(iconSizePx, iconSizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        setBounds(0, 0, canvas.width, canvas.height)
        draw(canvas)
        return bmp.asImageBitmap()
    }
}

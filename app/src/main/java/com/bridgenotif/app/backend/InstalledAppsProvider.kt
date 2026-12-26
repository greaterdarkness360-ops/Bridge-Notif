package com.bridgenotif.app.backend

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.bridgenotif.app.contract.AppItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

class InstalledAppsProvider(context: Context) {

    private val appContext = context.applicationContext

    suspend fun loadLaunchableApps(selectedPackages: Set<String>): List<AppItem> =
        withContext(Dispatchers.IO) {
            val pm = appContext.packageManager
            val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }

            val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(launcherIntent, 0)
            }

            val selfPackage = appContext.packageName
            val uniqueByPackage = LinkedHashMap<String, AppItem>()

            for (info in resolveInfos) {
                val pkg = info.activityInfo?.packageName ?: continue
                if (pkg == selfPackage || uniqueByPackage.containsKey(pkg)) continue

                val label = runCatching {
                    info.loadLabel(pm).toString().trim()
                }.getOrDefault(pkg).ifEmpty { pkg }

                uniqueByPackage[pkg] = AppItem(
                    packageName = pkg,
                    label = label,
                    isSelected = selectedPackages.contains(pkg)
                )
            }

            uniqueByPackage.values.sortedWith(
                compareByDescending<AppItem> { it.isSelected }
                    .thenBy { it.label.lowercase(Locale.ROOT) }
            )
        }
}

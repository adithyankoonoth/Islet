package com.islet.app.ui

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import com.islet.app.IsletApp

object ExcludedAppsDialog {

    fun show(context: Context, onUpdated: () -> Unit) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.queryIntentActivities(intent, 0)
            .map { info ->
                val pkg = info.activityInfo.packageName
                val label = info.loadLabel(pm).toString()
                pkg to label
            }
            .distinctBy { it.first }
            .filter { it.first != context.packageName }
            .sortedBy { it.second.lowercase() }

        if (apps.isEmpty()) {
            AlertDialog.Builder(context)
                .setTitle("Excluded apps")
                .setMessage("No launchable apps were found.")
                .setPositiveButton("OK", null)
                .show()
            return
        }

        val currentExcluded = IsletApp.instance.settingsRepository.current.excludedPackages.toMutableSet()
        val labels = apps.map { it.second }.toTypedArray()
        val checked = BooleanArray(apps.size) { idx -> currentExcluded.contains(apps[idx].first) }

        AlertDialog.Builder(context)
            .setTitle("Exclude apps from Islet")
            .setMultiChoiceItems(labels, checked) { _, which, isChecked ->
                val pkg = apps[which].first
                if (isChecked) currentExcluded.add(pkg) else currentExcluded.remove(pkg)
            }
            .setPositiveButton("Save") { _, _ ->
                IsletApp.instance.settingsRepository.update {
                    it.copy(excludedPackages = currentExcluded.toSet())
                }
                onUpdated()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}

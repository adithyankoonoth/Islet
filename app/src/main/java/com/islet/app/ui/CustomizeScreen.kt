package com.islet.app.ui

import android.content.Context
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import com.islet.app.IsletApp
import com.islet.app.data.PetMood
import com.islet.app.data.PetType
import com.islet.app.data.ThemeMode
import com.islet.app.pet.PetView
import com.islet.app.ui.theme.IsletPalette
import com.islet.app.ui.theme.ViewBuilders

object CustomizeScreen {

    fun build(
        context: Context,
        palette: IsletPalette,
        onRefresh: () -> Unit
    ): View {
        val repo = IsletApp.instance.settingsRepository
        val s = repo.current

        val scroll = ScrollView(context)
        val page = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(context, 20f), dp(context, 20f), dp(context, 20f), dp(context, 24f))
        }

        page.addView(ViewBuilders.text(context, "Customize", 28f, palette.textPrimary, bold = true))
        page.addView(
            ViewBuilders.text(context, "Changes update your live island immediately.", 14f, palette.textSecondary)
                .apply { setPadding(0, dp(context, 2f), 0, dp(context, 16f)) }
        )

        // Live interactive preview
        val previewCard = ViewBuilders.card(context, palette, 20f).apply {
            gravity = Gravity.CENTER_HORIZONTAL
        }
        val previewRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val pillWidth = dp(context, (156f * s.islandWidthScale).coerceIn(124f, 220f))
        val pill = ViewBuilders.text(context, "●  Islet Preview", 12.5f, palette.islandText, bold = true).apply {
            gravity = Gravity.CENTER
            background = ViewBuilders.roundedBg(palette.islandBg, dp(context, 99f).toFloat(), palette.islandBorder, dp(context, 1f))
        }
        previewRow.addView(pill, LinearLayout.LayoutParams(pillWidth, dp(context, 36f)).apply {
            marginEnd = dp(context, 12f)
        })
        if (s.petEnabled) {
            val petSize = dp(context, s.petSizeDp)
            val petView = PetView(context).apply {
                configure(s.selectedPet, s.themeMode, PetMood.HAPPY, s.animationsEnabled, s.hapticsEnabled)
                onPetTapped = { triggerTapReaction(PetMood.HAPPY) }
            }
            previewRow.addView(petView, LinearLayout.LayoutParams(petSize, petSize))
        }
        previewCard.addView(previewRow)
        previewCard.addView(
            ViewBuilders.text(context, "Tap the pet to test its reaction", 12f, palette.textMuted)
                .apply { setPadding(0, dp(context, 10f), 0, 0) }
        )
        page.addView(previewCard)

        // Theme selector
        page.addView(ViewBuilders.sectionLabel(context, palette, "Theme"))
        val themeRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        ThemeMode.entries.forEachIndexed { idx, mode ->
            val selected = s.themeMode == mode
            val btn = ViewBuilders.text(context, mode.label, 14f, if (selected) palette.accent else palette.textPrimary, bold = true).apply {
                gravity = Gravity.CENTER
                setPadding(dp(context, 12f), dp(context, 12f), dp(context, 12f), dp(context, 12f))
                background = ViewBuilders.roundedBg(
                    color = if (selected) palette.accentSoft else palette.surface,
                    radiusPx = dp(context, 14f).toFloat(),
                    strokeColor = if (selected) palette.accent else palette.surfaceBorder,
                    strokeWidthPx = dp(context, if (selected) 1.5f else 1f).coerceAtLeast(1)
                )
                setOnClickListener {
                    repo.update { it.copy(themeMode = mode) }
                    onRefresh()
                }
            }
            themeRow.addView(btn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                if (idx == 0) marginEnd = dp(context, 8f)
            })
        }
        page.addView(themeRow)

        // Pet selector
        page.addView(ViewBuilders.sectionLabel(context, palette, "Virtual Pet"))
        val petCard = ViewBuilders.card(context, palette, 16f)
        petCard.addView(
            ViewBuilders.toggleRow(context, palette, "Show companion pet", "Sits beside the floating island", s.petEnabled) { enabled ->
                repo.update { it.copy(petEnabled = enabled) }
                onRefresh()
            }
        )
        petCard.addView(ViewBuilders.divider(context, palette))
        val petGrid = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(context, 10f), 0, dp(context, 6f))
        }
        PetType.entries.forEachIndexed { idx, pet ->
            val selected = s.selectedPet == pet
            val btn = ViewBuilders.text(context, pet.displayName, 12.5f, if (selected) palette.accent else palette.textPrimary, bold = selected).apply {
                gravity = Gravity.CENTER
                setPadding(dp(context, 6f), dp(context, 9f), dp(context, 6f), dp(context, 9f))
                background = ViewBuilders.roundedBg(
                    color = if (selected) palette.accentSoft else palette.surfaceElevated,
                    radiusPx = dp(context, 12f).toFloat(),
                    strokeColor = if (selected) palette.accent else palette.surfaceBorder,
                    strokeWidthPx = dp(context, if (selected) 1.5f else 1f).coerceAtLeast(1)
                )
                setOnClickListener {
                    repo.update { it.copy(selectedPet = pet) }
                    onRefresh()
                }
            }
            petGrid.addView(btn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                if (idx < PetType.entries.lastIndex) marginEnd = dp(context, 6f)
            })
        }
        petCard.addView(petGrid)
        petCard.addView(
            sliderRow(
                context, palette, "Pet size",
                "${s.petSizeDp.toInt()} dp",
                progress = ((s.petSizeDp - 36f)).toInt().coerceIn(0, 48),
                max = 48
            ) { p ->
                repo.update { it.copy(petSizeDp = 36f + p) }
            }
        )
        page.addView(petCard)

        // Island size & placement
        page.addView(ViewBuilders.sectionLabel(context, palette, "Island Layout"))
        val layoutCard = ViewBuilders.card(context, palette, 16f)
        layoutCard.addView(
            sliderRow(
                context, palette, "Width scale",
                "${(s.islandWidthScale * 100).toInt()}%",
                progress = ((s.islandWidthScale - 0.8f) * 100).toInt().coerceIn(0, 45),
                max = 45
            ) { p ->
                repo.update { it.copy(islandWidthScale = 0.8f + p / 100f) }
            }
        )
        layoutCard.addView(
            sliderRow(
                context, palette, "Top offset",
                "${s.islandTopOffsetDp} dp",
                progress = s.islandTopOffsetDp.coerceIn(0, 64),
                max = 64
            ) { p ->
                repo.update { it.copy(islandTopOffsetDp = p) }
            }
        )
        layoutCard.addView(
            sliderRow(
                context, palette, "Horizontal offset",
                "${s.islandHorizontalOffsetDp} dp",
                progress = (s.islandHorizontalOffsetDp + 100).coerceIn(0, 200),
                max = 200
            ) { p ->
                repo.update { it.copy(islandHorizontalOffsetDp = p - 100) }
            }
        )
        page.addView(layoutCard)

        // Animation & Activities
        page.addView(ViewBuilders.sectionLabel(context, palette, "Motion & Live Activities"))
        val actCard = ViewBuilders.card(context, palette, 16f)
        actCard.addView(ViewBuilders.toggleRow(context, palette, "Animations", "Smooth transitions & pet motion", s.animationsEnabled) {
            repo.update { cur -> cur.copy(animationsEnabled = it) }
            onRefresh()
        })
        actCard.addView(ViewBuilders.divider(context, palette))
        actCard.addView(ViewBuilders.toggleRow(context, palette, "Music controls", "Media session detection", s.mediaEnabled) {
            repo.update { cur -> cur.copy(mediaEnabled = it) }
        })
        actCard.addView(ViewBuilders.divider(context, palette))
        actCard.addView(ViewBuilders.toggleRow(context, palette, "Timers", "Countdown timers inside the island", s.timerEnabled) {
            repo.update { cur -> cur.copy(timerEnabled = it) }
        })
        actCard.addView(ViewBuilders.divider(context, palette))
        actCard.addView(ViewBuilders.toggleRow(context, palette, "Stopwatch", "Live elapsed time counter", s.stopwatchEnabled) {
            repo.update { cur -> cur.copy(stopwatchEnabled = it) }
        })
        actCard.addView(ViewBuilders.divider(context, palette))
        actCard.addView(ViewBuilders.toggleRow(context, palette, "Battery & charging", "Charging and low-battery alerts", s.batteryEnabled) {
            repo.update { cur -> cur.copy(batteryEnabled = it) }
        })
        actCard.addView(ViewBuilders.divider(context, palette))
        actCard.addView(ViewBuilders.toggleRow(context, palette, "Notifications", "Local notification previews", s.notificationsEnabled) {
            repo.update { cur -> cur.copy(notificationsEnabled = it) }
        })
        page.addView(actCard)

        scroll.addView(page)
        return scroll
    }

    private fun sliderRow(
        context: Context,
        palette: IsletPalette,
        label: String,
        valueText: String,
        progress: Int,
        max: Int,
        onChanged: (Int) -> Unit
    ): LinearLayout {
        val box = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(context, 8f), 0, dp(context, 6f))
        }
        val valueView = ViewBuilders.text(context, valueText, 12.5f, palette.textSecondary)
        val top = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(
                ViewBuilders.text(context, label, 14f, palette.textPrimary, bold = true),
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            )
            addView(valueView)
        }
        val seek = SeekBar(context).apply {
            this.max = max
            this.progress = progress
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, p: Int, fromUser: Boolean) {
                    if (fromUser) onChanged(p)
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        box.addView(top)
        box.addView(seek)
        return box
    }

    private fun dp(context: Context, value: Float): Int = ViewBuilders.dp(context, value)
}

package com.solitaire.freecell.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView

@Stable
class SolitaireHaptics(
    private val view: View,
    val hapticsEnabled: Boolean,
    val isPowerSave: Boolean,
) {
    private val isActive: Boolean
        get() = hapticsEnabled && !isPowerSave

    private fun perform(constant: Int, ignoreEnabledSetting: Boolean = false) {
        if (isPowerSave) return
        if (!isActive && !ignoreEnabledSetting) return
        view.performHapticFeedback(constant)
    }

    fun dropTargetTick() {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        perform(constant)
    }

    fun shuffleTick() {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        perform(constant)
    }

    fun toggle(checked: Boolean, isHapticsMasterToggle: Boolean = false) {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            if (checked) HapticFeedbackConstants.TOGGLE_ON else HapticFeedbackConstants.TOGGLE_OFF
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        perform(constant, ignoreEnabledSetting = isHapticsMasterToggle && checked)
    }

    fun selectionTick() {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            HapticFeedbackConstants.SEGMENT_TICK
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        perform(constant)
    }

    fun actionClick() {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.VIRTUAL_KEY
        }
        perform(constant)
    }

    fun doubleTapMove() {
        perform(HapticFeedbackConstants.CONTEXT_CLICK)
    }

    fun autoMoveTick() {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            HapticFeedbackConstants.SEGMENT_TICK
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        perform(constant)
    }

    fun orbitCardTap() {
        perform(HapticFeedbackConstants.CONTEXT_CLICK)
    }
}

val LocalSolitaireHaptics = staticCompositionLocalOf<SolitaireHaptics?> { null }

@Composable
fun ProvideSolitaireHaptics(
    hapticsEnabled: Boolean,
    isPowerSave: Boolean,
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    val haptics = remember(view, hapticsEnabled, isPowerSave) {
        SolitaireHaptics(
            view = view,
            hapticsEnabled = hapticsEnabled,
            isPowerSave = isPowerSave,
        )
    }
    CompositionLocalProvider(LocalSolitaireHaptics provides haptics, content = content)
}

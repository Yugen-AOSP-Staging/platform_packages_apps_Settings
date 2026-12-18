/*
 * SPDX-FileCopyrightText: 2026 YugenProject
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.system

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import com.android.settings.core.BasePreferenceController
import com.android.settings.system.ShadePanelsPreferenceController.Companion.isDualShadeEnabled
import com.android.settingslib.core.lifecycle.LifecycleObserver
import com.android.settingslib.core.lifecycle.events.OnStart
import com.android.settingslib.core.lifecycle.events.OnStop

/**
 * Keeps the Quick Settings panel style preference disabled while Combined panels (Single Shade)
 * is selected, since modular Quick Settings is only available with Separate panels (Dual Shade).
 */
class AxQsStylePreferenceController(context: Context, key: String) :
    BasePreferenceController(context, key), LifecycleObserver, OnStart, OnStop {

    private var preference: Preference? = null

    private val contentObserver =
        object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                refreshPreference()
            }
        }

    override fun getAvailabilityStatus(): Int = AVAILABLE

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        preference = screen.findPreference(preferenceKey)
        refreshPreference()
    }

    override fun updateState(preference: Preference) {
        super.updateState(preference)
        preference.isEnabled = isModularStyleAvailable()
    }

    private fun refreshPreference() {
        preference?.let { updateState(it) }
    }

    private fun isModularStyleAvailable(): Boolean =
        mContext.contentResolver.isDualShadeEnabled()

    override fun onStart() {
        mContext.contentResolver.registerContentObserver(
            Settings.Secure.getUriFor(Settings.Secure.DUAL_SHADE),
            false,
            contentObserver,
        )
    }

    override fun onStop() {
        mContext.contentResolver.unregisterContentObserver(contentObserver)
    }

    companion object {
        const val PREFERENCE_KEY = "ax_qs_style"

        private const val STYLE_MODULAR = 1

        /** Whether the user has selected the modular Quick Settings style. */
        @JvmStatic
        fun isModularQsSelected(context: Context): Boolean {
            return Settings.Secure.getInt(
                context.contentResolver,
                PREFERENCE_KEY,
                STYLE_MODULAR,
            ) == STYLE_MODULAR
        }
    }
}

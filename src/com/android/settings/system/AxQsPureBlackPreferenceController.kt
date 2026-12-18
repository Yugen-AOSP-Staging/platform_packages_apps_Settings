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
import com.android.settingslib.core.lifecycle.LifecycleObserver
import com.android.settingslib.core.lifecycle.events.OnStart
import com.android.settingslib.core.lifecycle.events.OnStop

/**
 * Shows the Pure black Quick Settings preference only while Quick Settings blur is turned off.
 */
class AxQsPureBlackPreferenceController(context: Context, key: String) :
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
        preference.isVisible = !isQsBlurEnabled()
    }

    private fun refreshPreference() {
        preference?.let { updateState(it) }
    }

    private fun isQsBlurEnabled(): Boolean =
        Settings.System.getInt(
            mContext.contentResolver,
            Settings.System.QS_BLUR_ENABLED,
            1,
        ) != 0

    override fun onStart() {
        mContext.contentResolver.registerContentObserver(
            Settings.System.getUriFor(Settings.System.QS_BLUR_ENABLED),
            false,
            contentObserver,
        )
    }

    override fun onStop() {
        mContext.contentResolver.unregisterContentObserver(contentObserver)
    }

    companion object {
        const val PREFERENCE_KEY = "ax_qs_pure_black"
    }
}

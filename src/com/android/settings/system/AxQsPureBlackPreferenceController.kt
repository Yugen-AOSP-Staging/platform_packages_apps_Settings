/*
 * SPDX-FileCopyrightText: 2026 YugenProject
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import androidx.preference.TwoStatePreference
import com.android.settings.R
import com.android.settings.core.BasePreferenceController
import com.android.settingslib.core.lifecycle.LifecycleObserver
import com.android.settingslib.core.lifecycle.events.OnStart
import com.android.settingslib.core.lifecycle.events.OnStop

/**
 * Shows the Pure black Quick Settings preference only while Quick Settings blur is turned off,
 * and only enables it in dark theme. In light theme the setting is turned off and disabled.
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

    private val configurationReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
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
        val darkTheme = isDarkTheme()
        preference.isVisible = !isQsBlurEnabled()
        preference.isEnabled = darkTheme
        if (!darkTheme) {
            if (isPureBlackEnabled()) {
                Settings.Secure.putInt(mContext.contentResolver, PREFERENCE_KEY, 0)
            }
            (preference as? TwoStatePreference)?.isChecked = false
            preference.summary = mContext.getString(R.string.qs_pure_black_light_theme_summary)
        } else {
            preference.summary = mContext.getString(R.string.qs_pure_black_summary)
            (preference as? TwoStatePreference)?.isChecked = isPureBlackEnabled()
        }
    }

    private fun refreshPreference() {
        preference?.let { updateState(it) }
    }

    private fun isDarkTheme(): Boolean =
        (mContext.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

    private fun isPureBlackEnabled(): Boolean =
        Settings.Secure.getInt(
            mContext.contentResolver,
            PREFERENCE_KEY,
            1,
        ) != 0

    private fun isQsBlurEnabled(): Boolean =
        Settings.System.getInt(
            mContext.contentResolver,
            Settings.System.QS_BLUR_ENABLED,
            1,
        ) != 0

    override fun onStart() {
        val resolver = mContext.contentResolver
        resolver.registerContentObserver(
            Settings.System.getUriFor(Settings.System.QS_BLUR_ENABLED),
            false,
            contentObserver,
        )
        resolver.registerContentObserver(
            Settings.Secure.getUriFor(PREFERENCE_KEY),
            false,
            contentObserver,
        )
        mContext.registerReceiver(
            configurationReceiver,
            IntentFilter(Intent.ACTION_CONFIGURATION_CHANGED),
            Context.RECEIVER_NOT_EXPORTED,
        )
        refreshPreference()
    }

    override fun onStop() {
        mContext.contentResolver.unregisterContentObserver(contentObserver)
        mContext.unregisterReceiver(configurationReceiver)
    }

    companion object {
        const val PREFERENCE_KEY = "ax_qs_pure_black"
    }
}

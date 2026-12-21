/*
 * SPDX-FileCopyrightText: 2026 YugenProject
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.sound

import android.content.Context
import android.os.UserHandle
import android.provider.Settings
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import com.android.settings.core.BasePreferenceController

class VolumePanelStylePreferenceController @JvmOverloads constructor(
    context: Context,
    key: String = PREFERENCE_KEY,
) : BasePreferenceController(context, key), Preference.OnPreferenceChangeListener {

    override fun getAvailabilityStatus(): Int = AVAILABLE

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        val preference = screen.findPreference<ListPreference>(preferenceKey) ?: return
        preference.value = Settings.System.getIntForUser(
            mContext.contentResolver,
            PREFERENCE_KEY,
            DEFAULT_STYLE,
            UserHandle.USER_CURRENT,
        ).toString()
        preference.onPreferenceChangeListener = this
    }

    override fun onPreferenceChange(preference: Preference, newValue: Any): Boolean {
        val value = (newValue as? String)?.toIntOrNull() ?: return false
        Settings.System.putIntForUser(
            mContext.contentResolver,
            PREFERENCE_KEY,
            value,
            UserHandle.USER_CURRENT,
        )
        return true
    }

    companion object {
        const val PREFERENCE_KEY = "volume_panel_style"
        private const val DEFAULT_STYLE = 1
    }
}

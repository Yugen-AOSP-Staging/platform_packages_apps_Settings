/*
 * SPDX-FileCopyrightText: 2026 YugenProject
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.deviceinfo.aboutphone;

import android.content.Context;
import android.os.SystemProperties;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

public class CustomAboutPreferenceController extends BasePreferenceController {

    public static final String KEY_BUILD_TYPE = "custom_build_type";
    public static final String KEY_MAINTAINER = "custom_maintainer";

    private static final String PROP_BUILD_TYPE = "ro.custom.build_type";
    private static final String PROP_MAINTAINER = "ro.custom.maintainer";

    public CustomAboutPreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public CharSequence getSummary() {
        if (KEY_BUILD_TYPE.equals(getPreferenceKey())) {
            return SystemProperties.get(PROP_BUILD_TYPE,
                    mContext.getString(R.string.device_info_default));
        }
        if (KEY_MAINTAINER.equals(getPreferenceKey())) {
            return SystemProperties.get(PROP_MAINTAINER,
                    mContext.getString(R.string.device_info_default));
        }
        return "";
    }
}

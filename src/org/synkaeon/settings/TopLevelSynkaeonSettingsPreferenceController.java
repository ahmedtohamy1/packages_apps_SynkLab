/*
 * SPDX-FileCopyrightText: Evolution X
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings;

import android.content.Context;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

import java.util.Random;

public class TopLevelSynkaeonSettingsPreferenceController extends BasePreferenceController {

    private final String mTagline;

    public TopLevelSynkaeonSettingsPreferenceController(Context context,
            String preferenceKey) {
        super(context, preferenceKey);
        final String[] taglines =
                context.getResources().getStringArray(R.array.synklab_dashboard_taglines);
        mTagline = taglines[new Random().nextInt(taglines.length)];
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public CharSequence getSummary() {
        return mTagline;
    }
}

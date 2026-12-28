/*
 * SPDX-FileCopyrightText: Evolution X
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings.preferences;

import androidx.preference.PreferenceViewHolder;
import android.content.Context;
import android.os.UserHandle;
import android.provider.Settings;
import android.util.AttributeSet;

import androidx.preference.PreferenceDataStore;

import com.android.settingslib.PrimarySwitchPreference;

public class SystemSettingPrimarySwitchPreference extends PrimarySwitchPreference
        implements GridTile {

    private boolean mDefaultValue = false;
    private boolean mWide = true;

    public SystemSettingPrimarySwitchPreference(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setPreferenceDataStore(new DataStore());
        setLayoutResource(FeatureTiles.layout(mWide));
    }

    public SystemSettingPrimarySwitchPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        setPreferenceDataStore(new DataStore());
        setLayoutResource(FeatureTiles.layout(mWide));
    }

    public SystemSettingPrimarySwitchPreference(Context context) {
        super(context);
        setPreferenceDataStore(new DataStore());
        setLayoutResource(FeatureTiles.layout(mWide));
    }

    @Override
    public boolean isWide() {
        return mWide;
    }

    @Override
    public void setWide(boolean wide) {
        mWide = wide;
        setLayoutResource(FeatureTiles.layout(wide));
    }

    @Override
    public void onBindViewHolder(PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        FeatureTiles.bind(this, holder, Boolean.TRUE.equals(getCheckedState()));
    }

    @Override
    public void setChecked(boolean checked) {
        final boolean changed = !Boolean.valueOf(checked).equals(getCheckedState());
        super.setChecked(checked);
        // The tile shows the state with its colour.
        if (changed) notifyChanged();
    }

    @Override
    protected void onSetInitialValue(Object defaultValue) {
        if (defaultValue instanceof Boolean) {
            mDefaultValue = (Boolean) defaultValue;
        }
    }

    @Override
    public void onAttached() {
        super.onAttached();
        setChecked(Settings.System.getIntForUser(getContext().getContentResolver(),
                getKey(), mDefaultValue ? 1 : 0, UserHandle.USER_CURRENT) != 0);
    }

    public void loadValue() {
        setChecked(Settings.System.getIntForUser(getContext().getContentResolver(),
                getKey(), mDefaultValue ? 1 : 0, UserHandle.USER_CURRENT) != 0);
    }

    private class DataStore extends PreferenceDataStore {
        @Override
        public void putBoolean(String key, boolean value) {
            Settings.System.putIntForUser(getContext().getContentResolver(),
                    key, value ? 1 : 0, UserHandle.USER_CURRENT);
        }

        @Override
        public boolean getBoolean(String key, boolean defaultValue) {
            return Settings.System.getIntForUser(getContext().getContentResolver(),
                    key, defaultValue ? 1 : 0, UserHandle.USER_CURRENT) != 0;
        }
    }
}

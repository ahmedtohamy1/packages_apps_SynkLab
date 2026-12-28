/*
 * Copyright (C) 2024-2025 crDroid Android Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.synkaeon.settings.fragments.quicksettings;

import org.synkaeon.settings.preferences.CustomSeekBarPreference;
import org.synkaeon.settings.preferences.PageHeroPreference;
import android.content.ContentResolver;
import android.content.Context;
import android.os.Bundle;
import android.os.UserHandle;
import android.provider.Settings;

import com.android.internal.logging.nano.MetricsProto;
import com.android.settings.R;
import com.android.settings.SettingsPreferenceFragment;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settingslib.search.SearchIndexable;

@SearchIndexable
public class LayoutSettings extends SettingsPreferenceFragment {

    public static final String TAG = "LayoutSettings";

    private static final String KEY_COLUMNS = "qs_tiles_columns";
    private static final String KEY_ROWS = "qs_tiles_rows";

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        addPreferencesFromResource(R.xml.qs_layout_settings);
        final CustomSeekBarPreference columns = findPreference(KEY_COLUMNS);
        final CustomSeekBarPreference rows = findPreference(KEY_ROWS);
        columns.setOnPreferenceChangeListener((preference, value) -> {
            showLayout((Integer) value, rows.getValue());
            return true;
        });
        rows.setOnPreferenceChangeListener((preference, value) -> {
            showLayout(columns.getValue(), (Integer) value);
            return true;
        });
        // The sliders read their values when they are attached to the page.
        showLayout(columns.getValue(), rows.getValue());
    }

    private void showLayout(int columns, int rows) {
        final PageHeroPreference hero = findPreference("qs_layout_hero");
        hero.setValue(getString(R.string.qs_layout_hero_value, columns, rows));
    }

    @Override
    public int getMetricsCategory() {
        return MetricsProto.MetricsEvent.SYNKLAB;
    }

    /**
     * For search
     */
    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider(R.xml.qs_layout_settings);
}

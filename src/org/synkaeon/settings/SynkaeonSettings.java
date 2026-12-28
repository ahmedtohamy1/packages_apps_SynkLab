/*
 * SPDX-FileCopyrightText: Evolution X
 * SPDX-License-Identifier: Apache-2.0
 */

package org.synkaeon.settings;

import android.os.Bundle;
import android.view.View;
import androidx.recyclerview.widget.RecyclerView;
import org.synkaeon.settings.fragments.TilePageFragment.TileGrid;
import org.synkaeon.settings.widget.EntranceMotion;

import com.android.internal.logging.nano.MetricsProto.MetricsEvent;
import com.android.settings.R;
import com.android.settings.dashboard.DashboardFragment;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settingslib.search.SearchIndexable;

@SearchIndexable
public class SynkaeonSettings extends DashboardFragment {

    private static final String TAG = "SynkaeonSettings";

    private boolean mEntrancePlayed;

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.synkaeon_settings;
    }

    @Override
    public int getMetricsCategory() {
        return MetricsEvent.SYNKLAB;
    }

    @Override
    protected String getLogTag() {
        return TAG;
    }

    @Override
    public RecyclerView.LayoutManager onCreateLayoutManager() {
        return TileGrid.createLayoutManager(requireContext(), this::getListView);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // A page that is restored, or come back to, stays where it is.
        if (savedInstanceState == null && !mEntrancePlayed) {
            mEntrancePlayed = true;
            getListView().addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
                @Override
                public void onLayoutChange(View v, int left, int top, int right, int bottom,
                        int oldLeft, int oldTop, int oldRight, int oldBottom) {
                    final View first = getListView().getChildAt(0);
                    if (first == null) return;
                    v.removeOnLayoutChangeListener(this);
                    EntranceMotion.INSTANCE.play(first);
                }
            });
        }
        TileGrid.addSpacing(getListView());
    }

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider(R.xml.synkaeon_settings);
}

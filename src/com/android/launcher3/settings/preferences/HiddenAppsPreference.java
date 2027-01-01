/*
 * Copyright (C) 2026 zrDroid
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.android.launcher3.settings.preferences;

import android.content.Context;
import android.content.pm.LauncherActivityInfo;
import android.content.pm.LauncherApps;
import android.os.Process;
import android.util.AttributeSet;

import androidx.preference.MultiSelectListPreference;

import com.android.launcher3.AppFilter;
import com.android.launcher3.allapps.HiddenApps;
import com.android.launcher3.util.LabelComparator;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Native multi-choice preference listing launchable packages in the current personal profile. */
public class HiddenAppsPreference extends MultiSelectListPreference {
    public HiddenAppsPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        // Unlike a single-choice preference, checkbox changes are committed only by OK.
        setPositiveButtonText(android.R.string.ok);
        setNegativeButtonText(android.R.string.cancel);
        // Import a former selection before AndroidX restores the persisted selection.
        HiddenApps.getPackages(context);
    }

    @Override
    protected void onClick() {
        Context context = getContext();
        LauncherApps launcherApps = context.getSystemService(LauncherApps.class);
        if (launcherApps == null) {
            return;
        }
        AppFilter filter = new AppFilter(context);
        Map<String, String> labels = new HashMap<>();
        for (LauncherActivityInfo app : launcherApps.getActivityList(null, Process.myUserHandle())) {
            String pkg = app.getComponentName().getPackageName();
            if (HiddenApps.isHideablePackage(pkg) && filter.shouldShowApp(app.getComponentName())) {
                labels.putIfAbsent(pkg, app.getLabel().toString());
            }
        }

        // Retain unavailable selections so they can be explicitly cleared, or survive reinstall.
        Set<String> hidden = HiddenApps.getPackages(context);
        for (String pkg : hidden) {
            if (HiddenApps.isHideablePackage(pkg)) {
                labels.putIfAbsent(pkg, pkg);
            }
        }
        List<String> packages = new ArrayList<>(labels.keySet());
        packages.sort(Comparator.<String, String>comparing(labels::get, new LabelComparator())
                .thenComparing(Comparator.naturalOrder()));
        CharSequence[] entries = new CharSequence[packages.size()];
        CharSequence[] values = new CharSequence[packages.size()];
        for (int i = 0; i < packages.size(); i++) {
            String pkg = packages.get(i);
            String label = labels.get(pkg);
            entries[i] = label.equals(pkg) ? label : label + " (" + pkg + ")";
            values[i] = pkg;
        }
        setEntries(entries);
        setEntryValues(values);
        super.onClick();
    }
}

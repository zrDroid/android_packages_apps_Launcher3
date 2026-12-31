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
package com.android.launcher3.allapps;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteException;
import android.os.Process;
import android.os.UserManager;
import android.util.Log;

import com.android.launcher3.LauncherPrefs;
import com.android.launcher3.model.data.ItemInfo;

import java.io.File;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/** Personal app-drawer visibility only; never a package-manager or security policy. */
public final class HiddenApps {
    private static final String TAG = "HiddenApps";
    private static boolean sLegacyReadFailed;

    private HiddenApps() {}

    public static Set<String> getPackages(Context context) {
        migrateLegacySelection(context);
        return LauncherPrefs.HIDDEN_APPS.get(context);
    }

    /** Package identity survives application updates and changed launcher activity aliases. */
    public static boolean isHidden(ItemInfo item, Set<String> packages) {
        String packageName = item.getTargetPackage();
        return Process.myUserHandle().equals(item.user) && isHideablePackage(packageName)
                && packages.contains(packageName);
    }

    public static boolean isHideablePackage(String packageName) {
        return packageName != null && !packageName.isEmpty()
                && !AlphabeticalAppsList.PRIVATE_SPACE_PACKAGE.equals(packageName);
    }

    /**
     * Import only hidden package names from the former LineageOS/crDroid Trust app list.
     * Do not import its protected flags, touch the old database, or overwrite new choices.
     */
    private static synchronized void migrateLegacySelection(Context context) {
        SharedPreferences prefs = LauncherPrefs.getPrefs(context);
        String key = LauncherPrefs.HIDDEN_APPS.getSharedPrefKey();
        if (prefs.contains(key) || sLegacyReadFailed) {
            return;
        }
        UserManager users = context.getSystemService(UserManager.class);
        if (users == null || !users.isUserUnlocked()) {
            return;
        }
        File legacy = context.getDatabasePath("trust_apps_db");
        if (!legacy.isFile()) {
            prefs.edit().putStringSet(key, Collections.emptySet()).apply();
            return;
        }

        Set<String> hidden = new HashSet<>();
        try (SQLiteDatabase db = SQLiteDatabase.openDatabase(legacy.getPath(), null,
                SQLiteDatabase.OPEN_READONLY | SQLiteDatabase.NO_LOCALIZED_COLLATORS);
             Cursor cursor = db.rawQuery("SELECT pkgname FROM trust_apps WHERE hidden = 1", null)) {
            while (cursor.moveToNext()) {
                String name = cursor.getString(0);
                if (isHideablePackage(name)) {
                    hidden.add(name);
                }
            }
        } catch (SQLiteException e) {
            sLegacyReadFailed = true;
            Log.w(TAG, "Unable to import legacy hidden apps", e);
            return;
        }
        prefs.edit().putStringSet(key, hidden).apply();
    }
}

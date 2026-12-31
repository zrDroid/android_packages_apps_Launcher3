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

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.ComponentName;
import android.content.Intent;
import android.os.Process;
import android.os.UserHandle;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.android.launcher3.model.data.AppInfo;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Collections;
import java.util.Set;

@RunWith(AndroidJUnit4.class)
public class HiddenAppsTest {
    private static final String PACKAGE = "com.example.hidden";
    private static final Set<String> HIDDEN = Set.of(PACKAGE);

    private AppInfo app(String pkg, String cls, UserHandle user) {
        AppInfo info = new AppInfo();
        info.user = user;
        info.componentName = new ComponentName(pkg, cls);
        info.intent = new Intent().setComponent(info.componentName);
        return info;
    }

    @Test
    public void personalAppIsHiddenByPackageAcrossActivityChanges() {
        assertTrue(HiddenApps.isHidden(app(PACKAGE, "OldActivity", Process.myUserHandle()), HIDDEN));
        assertTrue(HiddenApps.isHidden(app(PACKAGE, "NewActivity", Process.myUserHandle()), HIDDEN));
    }

    @Test
    public void otherPackagesAndUnhiddenEntriesStayVisible() {
        assertFalse(HiddenApps.isHidden(
                app("com.example.other", "Activity", Process.myUserHandle()), HIDDEN));
        assertFalse(HiddenApps.isHidden(
                app(PACKAGE, "Activity", Process.myUserHandle()), Collections.emptySet()));
    }

    @Test
    public void samePackageInAnotherProfileStaysVisible() {
        assertFalse(HiddenApps.isHidden(app(PACKAGE, "Activity",
                UserHandle.of(Process.myUserHandle().getIdentifier() + 1)), HIDDEN));
    }

    @Test
    public void privateSpaceControlInPersonalProfileStaysVisible() {
        String pkg = AlphabeticalAppsList.PRIVATE_SPACE_PACKAGE;
        assertFalse(HiddenApps.isHidden(app(pkg, "Activity", Process.myUserHandle()), Set.of(pkg)));
    }

    @Test
    public void entryWithoutPackageStaysVisible() {
        assertFalse(HiddenApps.isHidden(new AppInfo(), HIDDEN));
    }
}

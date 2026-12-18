package com.senliast.updatesmanagerextended;

import android.content.Context;
import android.graphics.drawable.Drawable;

import com.senliast.UmeApplication;

import java.util.Objects;

public class InstallationSource {
    private String appName;
    private String packageName;
    private transient Drawable icon;
    private static final String ICON_CATEGORY = "InstallationSources";
    private boolean isEnabled;
    private int parentGroupId;

    public InstallationSource(String appName, String packageName, Drawable icon, boolean isEnabled, int parentGroupId) {
        this.appName = appName;
        this.packageName = packageName;
        this.isEnabled = isEnabled;
        this.parentGroupId = parentGroupId;
        if (icon != null && isEnabled) {
            setIcon(icon);
        } else {
            this.icon = icon;
        }
    }

    // The InstallationSource can be used in UME app and in Xposed part. If using in Xposed part - no actions
    // with icons must be performed, because they are saved in the app-private storage, which is inaccessible
    // for Xposed. An attempt to perform an operation with icons in Xposed part will result in a crash.
    private boolean isCompanionProcess() {
        try {
            Context ctx = UmeApplication.getAppContext();
            if (ctx == null) return false;
            return Constants.COMPANION_PACKAGE.equals(ctx.getPackageName());
        } catch (Throwable t) {
            return false;
        }
    }

    public Drawable getIcon() {
        if (!isCompanionProcess()) {
            return null;
        }
        if (icon == null && packageName != null) {
            int groupId = getParentGroupId();
            Context ctx = UmeApplication.getAppContext();
            icon = new PreferencesManager().getSavedAppIcon(ctx, groupId, ICON_CATEGORY, packageName);
        }
        return icon;
    }

    public void setIcon(Drawable icon) {
        if (!isCompanionProcess()) {
            return;
        }
        if (icon == null || packageName == null) {
            this.icon = null;
            return;
        }

        this.icon = icon;

        int groupId = getParentGroupId();
        Context ctx = UmeApplication.getAppContext();
        new PreferencesManager().saveAppIcon(ctx, icon, groupId, ICON_CATEGORY, packageName);
    }

    public int getParentGroupId() { return parentGroupId; }

    public String getAppName() { return appName; }

    public String getPackageName() { return packageName; }

    public boolean isEnabled() { return isEnabled; }

    public void setEnabled(boolean isEnabled) { this.isEnabled = isEnabled; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        InstallationSource that = (InstallationSource) o;
        return Objects.equals(packageName, that.packageName);
    }

    @Override
    public int hashCode() {
        return Objects.hash(packageName);
    }
}
package com.senliast.updatesmanagerextended;

import android.content.Context;
import android.graphics.drawable.Drawable;
import com.senliast.UmeApplication;

import java.util.Objects;

public class SavedApp {
    private String appName;
    private String packageName;
    private String status;
    private long statusTime;
    private transient Drawable icon;
    private static final String ICON_CATEGORY = "Apps";
    private int parentGroupId;

    public SavedApp(String appName, String packageName, Drawable icon, String status, int parentGroupId) {
        this(appName, packageName, icon, status, 0L, parentGroupId);
    }

    public SavedApp(String appName, String packageName, Drawable icon, String status, long statusTime, int parentGroupId) {
        this.appName = appName;
        this.packageName = packageName;
        this.status = status;
        this.statusTime = statusTime;
        this.parentGroupId = parentGroupId;
        if (icon != null) {
            setIcon(icon);
        }
    }

    // The SavedApp can be used in UME app and in Xposed part. If using in Xposed part - no actions with
    // icons must be performed, because they are saved in the app-private storage, which is inaccessible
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

    public String getAppName() { return appName; }

    public String getPackageName() { return packageName; }

    public String getStatus() { return status; }

    public long getStatusTime() { return statusTime; }

    public void setStatus(String status, long statusTime) {
        this.status = status;
        this.statusTime = statusTime;
    }

    public void setStatus(String status) {
        this.status = status;
        this.statusTime = 0L;
    }

    public int getParentGroupId() { return parentGroupId; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        SavedApp that = (SavedApp) o;
        return Objects.equals(packageName, that.packageName);
    }

    @Override
    public int hashCode() { return Objects.hash(packageName); }
}
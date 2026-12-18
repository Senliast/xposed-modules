package com.senliast.updatesmanagerextended;

import android.graphics.drawable.Drawable;

public class DisplayedApp2 {
    private String appName;
    private String packageName;
    private Drawable appIcon;
    private boolean isEnabled;

    public DisplayedApp2(String appName, String packageName, Drawable appIcon, boolean isEnabled) {
        this.appName = appName;
        this.packageName = packageName;
        this.appIcon = appIcon;
        this.isEnabled = isEnabled;
    }

    public String getAppName() { return appName; }

    public void setAppName(String appName) { this.appName = appName; }

    public String getPackageName() { return packageName; }

    public Drawable getAppIcon() { return appIcon; }

    public void setAppIcon (Drawable appIcon) { this.appIcon = appIcon; }

    public boolean isEnabled() { return isEnabled;}

    public void setEnabled(boolean isEnabled) { this.isEnabled = isEnabled; }
}
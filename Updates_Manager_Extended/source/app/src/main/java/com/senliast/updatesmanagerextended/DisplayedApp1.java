package com.senliast.updatesmanagerextended;

import android.graphics.drawable.Drawable;

public class DisplayedApp1 {
    private String appName;
    private String packageName;
    private Drawable appIcon;
    private String status;
    private long statusTime;

    public DisplayedApp1(String appName, String packageName, Drawable appIcon, String status, long statusTime) {
        this.appName = appName;
        this.packageName = packageName;
        this.appIcon = appIcon;
        this.status = status;
        this.statusTime = statusTime;
    }

    public String getAppName() { return appName; }

    public void setAppName(String appName) { this.appName = appName; }

    public String getPackageName() { return packageName; }

    public Drawable getAppIcon() { return appIcon; }

    public void setAppIcon (Drawable appIcon) { this.appIcon = appIcon; }

    public void setStatus (String status, long statusTime) {
        this.status = status;
        this.statusTime = statusTime;
    }

    public void setStatus (String status) {
        this.status = status;
        this.statusTime = 0L;
    }

    public String getStatus() { return status; }

    public long getStatusTime() { return statusTime; }
}
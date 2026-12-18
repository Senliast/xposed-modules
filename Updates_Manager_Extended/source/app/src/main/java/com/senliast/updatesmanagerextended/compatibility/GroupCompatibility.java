package com.senliast.updatesmanagerextended.compatibility;

import com.senliast.updatesmanagerextended.SavedApp;

import java.util.Set;

public class GroupCompatibility {
    private String name;
    private String status;
    private String installationSources;
    private Set<SavedAppCompatibility> appsToBlockUpdates;
    private boolean blockAllInstallationSources;
    private Long statusTime;

    public GroupCompatibility(String name, String installationSources, Set<SavedAppCompatibility> appsToBlockUpdates, boolean blockAllInstallationSources, String status, Long statusTime) {
        this.name = name;
        this.status = status;
        this.installationSources = installationSources;
        this.appsToBlockUpdates = appsToBlockUpdates;
        this.blockAllInstallationSources = blockAllInstallationSources;
        this.statusTime = statusTime;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Long getStatusTime () { return statusTime; }

    public void setStatusTime(Long statusTime) { this.statusTime = statusTime; }

    public void setInstallationSources(String installationSources) { this.installationSources = installationSources; }

    public String getInstallationSources() { return installationSources;}

    public void setAppsToBlockUpdates(Set<SavedAppCompatibility> appsToBlockUpdates) { this.appsToBlockUpdates = appsToBlockUpdates; }

    public Set<SavedAppCompatibility> getAppsToBlockUpdates() {
        if (appsToBlockUpdates != null) {
            return appsToBlockUpdates;
        } else {
            return null;
        }
    }

    public void setBlockAllInstallationSources(boolean blockAllInstallationSources) { this.blockAllInstallationSources = blockAllInstallationSources; }

    public boolean getBlockAllInstallationSources() { return blockAllInstallationSources; }
}
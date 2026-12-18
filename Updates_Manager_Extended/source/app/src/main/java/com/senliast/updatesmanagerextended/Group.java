package com.senliast.updatesmanagerextended;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class Group {
    private String name;
    private String status;
    private Set<InstallationSource> installationSources;
    private Set<SavedApp> appsToBlockUpdates;
    private boolean blockAllInstallationSources;
    private Long statusTime;
    private int id;

    public Group(String name, Set<InstallationSource> installationSources, Set<SavedApp> appsToBlockUpdates, boolean blockAllInstallationSources, String status, Long statusTime) {
        this.name = name;
        this.status = status;
        this.installationSources = installationSources;
        this.appsToBlockUpdates = appsToBlockUpdates;
        this.blockAllInstallationSources = blockAllInstallationSources;
        this.statusTime = statusTime;
        this.id = generateId();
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

    public void setInstallationSources(Set<InstallationSource> installationSources) { this.installationSources = installationSources; }

    public Set<InstallationSource> getInstallationSources() { return installationSources;}

    public void setAppsToBlockUpdates(Set<SavedApp> appsToBlockUpdates) { this.appsToBlockUpdates = appsToBlockUpdates; }

    public Set<SavedApp> getAppsToBlockUpdates() { return appsToBlockUpdates; }

    public void setBlockAllInstallationSources(boolean blockAllInstallationSources) { this.blockAllInstallationSources = blockAllInstallationSources; }

    public boolean getBlockAllInstallationSources() { return blockAllInstallationSources; }

    private int generateId() {
        Random random = new Random();
        int newId;
        Set<Integer> existingIds = getExistingIds();
        do {
            newId = 10000000 + random.nextInt(90000000);
        } while (existingIds.contains(newId));
        return newId;
    }

    private Set<Integer> getExistingIds() {
        Set<Integer> ids = new HashSet<>();
        try {
            List<Group> groups = new PreferencesManager().getGroups();
            if (groups != null) {
                for (Group g : groups) {
                    ids.add(g.getId());
                }
            }
        } catch (Exception ignored) {

        }
        return ids;
    }

    public int getId() { return id; }
}
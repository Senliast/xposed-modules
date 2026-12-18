// The preferences manager can only handle the settings of current version of the app (except the
// "importAllFromUri...", "upgradePreferencesDatabase()", "testPreferences() and
// "isPreferencesUpgradeNeeded()" methods). Therefore, "upgradePreferencesDatabase()" must be called
// before calling any other methods, otherwise it can lead to unexpected app behaviour or corruption
// of preferences database. The method determines itself, whether an upgrade is needed or not.
//
// The preferences are first read and saved without changes by "importAllFromUri...". This method is
// responsible only for importing of preferences. Then, they will be upgraded by
// "upgradePreferencesDatabase()", if needed. Therefore, all ever created functions that are
// responsible for reading preferences and ever created classes, that are saved, must be preserved,
// and in "importAllFromUri...", in the already created import logic, their versions must remain
// unchanged. Only the names may be changed.
//
// PreferencesManager is responsible for upgrading preferences. It does create new preferences
// only if they are needed for operation of parts, that already created preferences in previous
// versions of app, where this preferences are missing. Each part of the app is responsible for
// initial creating of preferences, which are needed by it. Each app parts gives or retrieves needed
// preferences to PreferencesManager and it only executes requested operations.
//
// When making a new version where classes, that will be saved, will be changed - before making any
// changes, do this to every affected clas:
// 1. Copy the class in the "compatibility" folder
// 2. Add to the name of the copy of the class "Compatibility" and, if more then 1 compatibility
// version of this class, "V(version of the compatibility class, from 1 and up)", refactor only the
// this file (do not change names anywhere else).
// 3. In "importAllFromUri(...)", replace the original class with the compatibility class.
//
// When making a new version where functions in this class, that save or process data, that will be
// saved, will be changed - before making any changes, do this to every affected function:
// 1. Copy function
// 2. Add to the name of the copy of the function "Compatibility" and, if more then 1 compatibility
// version of this function, "V(version of the compatibility class, from 1 and up)", refactor only
// the this function (do not change names anywhere else).
// 3. In "importAllFromUri(...)", replace the original function with the compatibility function.

package com.senliast.updatesmanagerextended;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.net.Uri;

import com.google.gson.Gson;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

import com.senliast.UmeApplication;
import com.senliast.updatesmanagerextended.compatibility.GroupCompatibility;
import com.senliast.updatesmanagerextended.compatibility.GroupInfoCompatibility;
import com.senliast.updatesmanagerextended.compatibility.SavedAppCompatibility;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

import androidx.localbroadcastmanager.content.LocalBroadcastManager;

public class PreferencesManager {
    private Context context = UmeApplication.getAppContext();
    private static final Gson gson = new Gson();

    public SharedPreferences getSharedPreferences() {
        return UmeApplication.getAppContext().getSharedPreferences("Preferences", Context.MODE_WORLD_READABLE);
    }

    // Test if preferences API is available. If not - it means, that Xposed is not installed or module is not enabled
    // or it is an Xposed version, that doesnt support the new XSharedPreferences. Because an attempt to get
    // preferences with "Context.MODE_WORLD_READABLE" in a normal Android will throw a SecurityException.
    public Boolean testPreferences() {
        SharedPreferences preferences;
        try {
            preferences = UmeApplication.getAppContext().getSharedPreferences("Preferences", Context.MODE_WORLD_READABLE);
            return true;
        } catch (SecurityException ignored) {
            return false;
        }
    }

    private void deletePreference(String a ) {
        SharedPreferences.Editor editor = UmeApplication.getAppContext().getSharedPreferences("Preferences", Context.MODE_WORLD_READABLE).edit();
        editor.remove(a);
        editor.apply();
    }

    private void setIntPreference(String a, Integer b) {
        SharedPreferences.Editor editor = UmeApplication.getAppContext().getSharedPreferences("Preferences", Context.MODE_WORLD_READABLE).edit();
        editor.putInt(a, b);
        editor.apply();
    }

    private Integer getIntPreference(String a, Integer b){
        SharedPreferences preferences = UmeApplication.getAppContext().getSharedPreferences("Preferences", Context.MODE_WORLD_READABLE);
        return preferences.getInt(a, b);
    }

    private void setLongPreference(String a, Long b) {
        SharedPreferences.Editor editor = UmeApplication.getAppContext().getSharedPreferences("Preferences", Context.MODE_WORLD_READABLE).edit();
        editor.putLong(a, b);
        editor.apply();
    }

    private Long getLongPreference(String a, Long b) {
        SharedPreferences preferences = UmeApplication.getAppContext().getSharedPreferences("Preferences", Context.MODE_WORLD_READABLE);
        return preferences.getLong(a, b);
    }

    private String getStringPreference(String a, String b) {
        SharedPreferences preferences = UmeApplication.getAppContext().getSharedPreferences("Preferences", Context.MODE_WORLD_READABLE);
        return preferences.getString(a, b);
    }

    private void setStringPreference(String a, String b) {
        SharedPreferences.Editor editor = UmeApplication.getAppContext().getSharedPreferences("Preferences", Context.MODE_WORLD_READABLE).edit();
        editor.putString(a, b);
        editor.apply();
    }

    private Boolean getBooleanPreference(String a, Boolean b) {
        SharedPreferences preferences = UmeApplication.getAppContext().getSharedPreferences("Preferences", Context.MODE_WORLD_READABLE);
        return preferences.getBoolean(a, b);
    }

    private void setBooleanPreference(String a, Boolean b) {
        SharedPreferences.Editor editor = UmeApplication.getAppContext().getSharedPreferences("Preferences", Context.MODE_WORLD_READABLE).edit();
        editor.putBoolean(a, b);
        editor.apply();
    }

    private List<GroupInfoCompatibility> getGroupsCompatibilityV1() {
        Gson gson = new Gson();
        List<GroupInfoCompatibility> groups = new ArrayList<>();
        SharedPreferences preferences = UmeApplication.getAppContext().getSharedPreferences("Groups", Context.MODE_WORLD_READABLE);
        String json = preferences.getString("groups_list", null);

        if (json != null) {
            Type type = new TypeToken<ArrayList<GroupInfoCompatibility>>(){}.getType();
            List<GroupInfoCompatibility> loadedList = gson.fromJson(json, type);

            if (loadedList != null) {
                groups.clear();
                groups.addAll(loadedList);
            } else {
                groups.clear();
            }
        } else {
            groups.clear();
        }

        return groups;
    }

    private <T> T getGroupsCompatibilityV2() {
        SharedPreferences prefs = UmeApplication.getAppContext().getSharedPreferences("Preferences", Context.MODE_WORLD_READABLE);
        String json = prefs.getString("groups", null);
        if (json == null) return null;
        return gson.fromJson(json, new TypeToken<List<GroupCompatibility>>(){}.getType());
    }

    public <T> T getGroups() {
        SharedPreferences prefs = UmeApplication.getAppContext().getSharedPreferences("Preferences", Context.MODE_WORLD_READABLE);
        String json = prefs.getString("groups", null);
        if (json == null) return null;
        return gson.fromJson(json, new TypeToken<List<Group>>(){}.getType());
    }

    private void setGroupsCompatibility(Object groups) {
        SharedPreferences prefs = UmeApplication.getAppContext().getSharedPreferences("Preferences", Context.MODE_WORLD_READABLE);
        String json = gson.toJson(groups);
        prefs.edit().putString("groups", json).apply();
    }

    public void setGroups(Object groups) {
        SharedPreferences prefs = UmeApplication.getAppContext().getSharedPreferences("Preferences", Context.MODE_WORLD_READABLE);
        String json = gson.toJson(groups);
        prefs.edit().putString("groups", json).commit();
        cleanupOrphanedIcons();
    }

    public void setModuleStatus (String status) {
        SharedPreferences.Editor editor = UmeApplication.getAppContext().getSharedPreferences("Preferences", Context.MODE_WORLD_READABLE).edit();
        editor.putString("moduleStatus", status);
        editor.putLong("moduleStatusTime", 0L);
        editor.apply();
    }

    public void setModuleStatus (String status, long statusTime) {
        SharedPreferences.Editor editor = UmeApplication.getAppContext().getSharedPreferences("Preferences", Context.MODE_WORLD_READABLE).edit();
        editor.putString("moduleStatus", status);
        editor.putLong("moduleStatusTime", statusTime);
        editor.apply();
    }

    public String getModuleStatus() {
        SharedPreferences preferences = UmeApplication.getAppContext().getSharedPreferences("Preferences", Context.MODE_WORLD_READABLE);
        return preferences.getString("moduleStatus", Status.ENABLED_IMMEDIATELY);
    }

    public long getModuleStatusTime () {
        SharedPreferences preferences = UmeApplication.getAppContext().getSharedPreferences("Preferences", Context.MODE_WORLD_READABLE);
        return preferences.getLong("moduleStatusTime", 0L);
    }

    public void setPreferencesCreated() {
        SharedPreferences.Editor editor = UmeApplication.getAppContext().getSharedPreferences("Preferences", Context.MODE_WORLD_READABLE).edit();
        editor.putBoolean("preferencesCreated", true);
        editor.apply();
    }

    public boolean getPreferencesCreated() {
        SharedPreferences preferences = UmeApplication.getAppContext().getSharedPreferences("Preferences", Context.MODE_WORLD_READABLE);
        return preferences.getBoolean("preferencesCreated", false);
    }

    public void setAppVersionCode(int version) {
        setIntPreference("APP_VERSION_CODE", version);
    }

    public int getAppVersionCode() {
        return (getIntPreference("APP_VERSION_CODE", 0));
    }

    public void setWelcomeMessageShown() {
        setBooleanPreference("welcomeMessageShown", true);
    }

    public boolean getWelcomeMessageShown() {
        return (getBooleanPreference("welcomeMessageShown", false));
    }

    private void erasePreferences() {
        SharedPreferences.Editor editor = getSharedPreferences().edit();
        editor.clear();
        editor.apply();

        File iconsDir = new File(context.getFilesDir(), "Icons");
        if (iconsDir.exists()) { iconsDir.delete(); }
    }

    public void saveAppIcon(Context context, Drawable icon, int groupId, String category, String packageName) {
        if (icon == null || category == null || packageName == null) return;
        try {
            Bitmap bitmap = Utils.drawableToBitmap(icon);
            File dir = new File(context.getFilesDir(), "Icons/" + groupId + "/" + category);
            if (!dir.exists() && !dir.mkdirs()) return;
            File file = new File(dir, packageName + ".png");
            try (FileOutputStream fos = new FileOutputStream(file)) {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos);
            }
        } catch (Exception ignored) {}
    }

    public Drawable getSavedAppIcon(Context context, int groupId, String category, String packageName) {
        if (category == null || packageName == null) return null;
        File file = new File(context.getFilesDir(), "Icons/" + groupId + "/" + category + "/" + packageName + ".png");
        if (!file.exists()) return null;
        return Drawable.createFromPath(file.getAbsolutePath());
    }

    private void cleanupOrphanedIcons() {
        try {
            List<Group> groups = getGroups();
            if (groups == null) groups = new ArrayList<>();

            Set<String> validAppIcons = new HashSet<>();
            Set<String> validSourceIcons = new HashSet<>();

            for (Group group : groups) {
                int groupId = group.getId();

                if (group.getAppsToBlockUpdates() != null) {
                    for (SavedApp app : group.getAppsToBlockUpdates()) {
                        if (app != null && app.getPackageName() != null) {
                            validAppIcons.add(groupId + "/Apps/" + app.getPackageName());
                        }
                    }
                }

                if (group.getInstallationSources() != null) {
                    for (InstallationSource src : group.getInstallationSources()) {
                        if (src != null && src.getPackageName() != null) {
                            validSourceIcons.add(groupId + "/InstallationSources/" + src.getPackageName());
                        }
                    }
                }
            }

            File iconsRoot = new File(context.getFilesDir(), "Icons");
            if (!iconsRoot.exists()) return;

            File[] groupDirs = iconsRoot.listFiles(File::isDirectory);
            if (groupDirs == null) return;

            for (File groupDir : groupDirs) {
                File appsDir = new File(groupDir, "Apps");
                deleteOrphaned(appsDir, groupDir.getName(), "Apps", validAppIcons);

                File sourcesDir = new File(groupDir, "InstallationSources");
                deleteOrphaned(sourcesDir, groupDir.getName(), "InstallationSources", validSourceIcons);

                if (groupDir.list() != null && groupDir.list().length == 0) {
                    groupDir.delete();
                }
            }
        } catch (Throwable ignored) {}
    }

    private void deleteOrphaned(File dir, String groupDirName, String category, Set<String> validKeys) {
        if (!dir.exists()) return;
        File[] files = dir.listFiles((d, name) -> name.endsWith(".png"));
        if (files == null) return;

        for (File file : files) {
            String packageName = file.getName().replace(".png", "");
            String key = groupDirName + "/" + category + "/" + packageName;
            if (!validKeys.contains(key)) {
                file.delete();
            }
        }
        if (dir.list() != null && dir.list().length == 0) {
            dir.delete();
        }
    }

    public void exportAllToUri(Uri uri) {
        Shared.preferencesState = Constants.EXPORTING_PREFERENCES;
        sendBroadcastPreferencesStateChanged();

        try {
            try (ZipOutputStream zos = new ZipOutputStream(new BufferedOutputStream(context.getContentResolver().openOutputStream(uri)))) {
                SharedPreferences prefs = getSharedPreferences();
                Map<String, ?> allPrefs = prefs.getAll();
                JsonObject prefsJson = new JsonObject();
                for (Map.Entry<String, ?> entry : allPrefs.entrySet()) {
                    String key = entry.getKey();
                    Object value = entry.getValue();

                    if (value instanceof Boolean) {
                        prefsJson.addProperty(key, (Boolean) value);
                    } else if (value instanceof String) {
                        prefsJson.addProperty(key, (String) value);
                    } else if (value instanceof Integer) {
                        prefsJson.addProperty(key, (Integer) value);
                    } else if (value instanceof Float) {
                        prefsJson.addProperty(key, (Float) value);
                    } else if (value instanceof Long) {
                        prefsJson.addProperty(key, (Long) value);
                    }
                }

                List<Group> groups = getGroups();
                Gson gson = new Gson();
                String groupsJsonString = gson.toJson(groups);
                prefsJson.addProperty("groups", groupsJsonString);
                prefsJson.addProperty("isUpdatesManagerExtendedPreferencesFile", true);

                zos.putNextEntry(new ZipEntry("Preferences.json"));
                zos.write(prefsJson.toString().getBytes());
                zos.closeEntry();

                File iconsRoot = new File(context.getFilesDir(), "Icons");
                if (iconsRoot.exists()) {
                    File[] groupDirs = iconsRoot.listFiles(File::isDirectory);
                    if (groupDirs != null) {
                        for (File groupDir : groupDirs) {
                            File[] categories = groupDir.listFiles(File::isDirectory);
                            if (categories == null) continue;
                            for (File categoryDir : categories) {
                                File[] files = categoryDir.listFiles(File::isFile);
                                if (files == null) continue;
                                for (File file : files) {
                                    String entryName = "Icons/" + groupDir.getName() + "/" + categoryDir.getName() + "/" + file.getName();
                                    zos.putNextEntry(new ZipEntry(entryName));
                                    try (FileInputStream fis = new FileInputStream(file)) {
                                        byte[] buffer = new byte[8192];
                                        int len;
                                        while ((len = fis.read(buffer)) > 0) {
                                            zos.write(buffer, 0, len);
                                        }
                                    }
                                    zos.closeEntry();
                                }
                            }
                        }
                    }
                }
            }
            Shared.preferencesImportExportResult = Constants.PREFERENCES_EXPORTED;
            Shared.preferencesImportExportMessage = context.getText(R.string.exported_to_file) + getDisplayPath(uri.getPath());
        } catch (Exception e) {
            Shared.preferencesImportExportResult = Constants.PREFERENCES_EXPORT_FAILED;
            Shared.preferencesImportExportMessage = UmeApplication.getAppContext().getText(R.string.error_while_exporting) + e.getMessage();
        }

        Shared.preferencesState = Constants.PREFERENCES_READY;
        sendBroadcastPreferencesStateChanged();
    }

    public void importAllFromUri(Uri uri, Context context) {
        Shared.preferencesState = Constants.IMPORTING_PREFERENCES;
        sendBroadcastPreferencesStateChanged();

        Integer preferencesCodeVersion = 0;
        boolean validationSuccessfull = true;

        // Determine preferences code version and validate file
        // ========================================
        try {
            if (context.getContentResolver().getType(uri).equals("text/plain")) {
                try (
                        InputStream inputStream = UmeApplication.getAppContext().getContentResolver().openInputStream(uri);
                        BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
                     ) {
                        StringBuilder sb = new StringBuilder();
                        String line;
                        while ((line = reader.readLine()) != null) {
                            sb.append(line);
                        }

                        JsonObject backup = JsonParser.parseString(sb.toString()).getAsJsonObject();
                        if (backup.has("preferences")) {
                            if (backup.has("isUpdatesManagerExtendedPreferencesFile")
                                    && backup.get("isUpdatesManagerExtendedPreferencesFile").getAsJsonPrimitive().getAsBoolean()) {
                                preferencesCodeVersion = backup.getAsJsonObject("preferences").get("APP_VERSION_CODE").getAsJsonPrimitive().getAsInt();
                            } else {
                                throw new Exception(UmeApplication.getAppContext().getString(R.string.not_a_valid_preferences_file).toString());
                            }
                        } else {
                            if (backup.has("isUpdatesManagerExtendedPreferencesFile")
                                    && backup.get("isUpdatesManagerExtendedPreferencesFile").getAsJsonPrimitive().getAsBoolean()) {
                                preferencesCodeVersion = backup.get("APP_VERSION_CODE").getAsJsonPrimitive().getAsInt();
                            } else {
                                throw new Exception(UmeApplication.getAppContext().getString(R.string.not_a_valid_preferences_file).toString());
                            }
                        }
                } catch (com.google.gson.JsonSyntaxException e) {
                    // The converting of preferences file to JSON format failed. It means, that the initial data format
                    // was not JSON, and there are 2 reasons for this. Its either UME version 3.1 and below or its not
                    // a valid UME preferences file. We will check it now.
                    try (
                            InputStreamReader reader = new InputStreamReader(context.getContentResolver().openInputStream(uri));
                            BufferedReader bufferedReader = new BufferedReader(reader);
                    ) {
                        boolean isUpdatesManagerExtendedPreferencesFile = false;

                        String line;
                        while ((line = bufferedReader.readLine()) != null) {
                            String[] parts = line.split(":");
                            if (parts.length == 2) {
                                String key = parts[0].trim();
                                String value = parts[1].trim();
                                if (value.equals("true") || value.equals("false")) {
                                    if (key.equals("isUpdatesManagerExtendedPreferencesFile") && value.equals("true")) {
                                        isUpdatesManagerExtendedPreferencesFile = true;
                                        break;
                                    }
                                }
                            }
                        }

                        // If false - this is not an UME preferences file. If entry is present - the preferences version code is
                        // already correct (0), because versions 1.0 - 3.1 (version code 1 - 8) have the same format and dont have
                        // version code in preferences stored.
                        if (!isUpdatesManagerExtendedPreferencesFile) {
                            throw new Exception(UmeApplication.getAppContext().getString(R.string.not_a_valid_preferences_file).toString());
                        }
                    }
                }
            } else {
                try (ZipInputStream zis = new ZipInputStream(new BufferedInputStream(context.getContentResolver().openInputStream(uri)))) {
                    ZipEntry entry;
                    byte[] buffer = new byte[8192];

                    boolean isUpdatesManagerExtendedPreferencesFile = false;

                    while ((entry = zis.getNextEntry()) != null) {
                        String name = entry.getName();

                        if (name.equals("Preferences.json")) {
                            StringBuilder sb = new StringBuilder();
                            int len;
                            while ((len = zis.read(buffer)) > 0) {
                                sb.append(new String(buffer, 0, len));
                            }

                            JsonObject backup = JsonParser.parseString(sb.toString()).getAsJsonObject();

                            if (backup.has("isUpdatesManagerExtendedPreferencesFile")
                                    && backup.get("isUpdatesManagerExtendedPreferencesFile").getAsBoolean()) {
                                    isUpdatesManagerExtendedPreferencesFile = true;
                            }

                            preferencesCodeVersion = backup.get("APP_VERSION_CODE").getAsInt();
                        }
                        zis.closeEntry();
                    }

                    if (!isUpdatesManagerExtendedPreferencesFile) {
                        throw new Exception(UmeApplication.getAppContext().getText(R.string.not_a_valid_preferences_file).toString());
                    }
                }
            }

            if (preferencesCodeVersion < 0 || preferencesCodeVersion > Constants.APP_VERSION_CODE) {
                throw new Exception(UmeApplication.getAppContext().getText(R.string.preferences_file_is_corrupted).toString());
            }
        } catch (Exception e) {
            // This is an unrecoverable error.
            validationSuccessfull = false;
            Shared.preferencesImportExportResult = Constants.PREFERENCES_IMPORT_FAILED;
            Shared.preferencesImportExportMessage = UmeApplication.getAppContext().getText(R.string.error_while_importing) + e.getMessage();
        }
        // ========================================

        if (validationSuccessfull) {
            erasePreferences();

            // UME 3.1 and below (version code 8 and below)
            // ========================================
            if (preferencesCodeVersion == 0) {
                try (
                        InputStreamReader reader = new InputStreamReader(context.getContentResolver().openInputStream(uri));
                        BufferedReader bufferedReader = new BufferedReader(reader);
                ) {
                    SharedPreferences.Editor editor = getSharedPreferences().edit();

                    String line;
                    while ((line = bufferedReader.readLine()) != null) {
                        String[] parts = line.split(":");
                        if (parts.length == 2) {
                            String key = parts[0].trim();
                            String value = parts[1].trim();
                            if (value.equals("true") || value.equals("false")) {
                                if (!key.equals("isUpdatesManagerExtendedPreferencesFile")) {
                                    editor.putBoolean(key, Boolean.parseBoolean(value));
                                }
                            } else {
                                editor.putString(key, value);
                            }
                        }
                    }

                    editor.commit();

                    Shared.preferencesImportExportResult = Constants.PREFERENCES_IMPORTED;
                    Shared.preferencesImportExportMessage = UmeApplication.getAppContext().getText(R.string.imported_from_file) + getDisplayPath(uri.getPath());
                } catch (Exception e) {
                    Shared.preferencesImportExportResult = Constants.PREFERENCES_IMPORT_FAILED;
                    Shared.preferencesImportExportMessage = UmeApplication.getAppContext().getText(R.string.error_while_importing) + e.getMessage();
                }
            }
            // ========================================

            // UME 4.0 - 4.2 (version code 9 - 11)
            // ========================================
            if (preferencesCodeVersion == 9 || preferencesCodeVersion == 10 || preferencesCodeVersion == 11) {
                try (
                        InputStream inputStream = UmeApplication.getAppContext().getContentResolver().openInputStream(uri);
                        BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
                ) {
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        sb.append(line);
                    }

                    JsonObject backup = JsonParser.parseString(sb.toString()).getAsJsonObject();
                    JsonObject prefsJson = backup.getAsJsonObject("preferences");

                    SharedPreferences.Editor editor = getSharedPreferences().edit();

                    for (String key : prefsJson.keySet()) {
                        if (prefsJson.get(key).isJsonPrimitive()) {
                            JsonPrimitive prim = prefsJson.get(key).getAsJsonPrimitive();

                            if (key.equals("isFirstStart")) {
                                editor.putBoolean(key, prim.getAsBoolean());
                            } else if (key.equals("moduleStatus")) {
                                editor.putString(key, prim.getAsString());
                            } else if (key.equals("preferencesCreated")) {
                                editor.putBoolean(key, prim.getAsBoolean());
                            } else if (key.equals("moduleStatusTime")) {
                                editor.putLong(key, prim.getAsLong());
                            } else if (key.equals("APP_VERSION_CODE")) {
                                editor.putInt(key, prim.getAsInt());
                            } else if (key.equals("groupToEdit")) {
                                editor.putInt(key, prim.getAsInt());
                            } else if (key.equals("appsToBlockUpdates")) {
                                editor.putString(key, prim.getAsString());
                            } else if (key.equals("installationSources")) {
                                editor.putString(key, prim.getAsString());
                            } else if (key.equals("blockAllInstallationSources")) {
                                editor.putBoolean(key, prim.getAsBoolean());
                            } else if (key.equals("status")) {
                                editor.putString(key, prim.getAsString());
                            } else if (key.equals("statusTime")) {
                                editor.putLong(key, prim.getAsLong());
                            } else if (key.equals("isUpdatesManagerExtendedPreferencesFile")) {

                            } else if (key.equals("name")) {
                                editor.putString(key, prim.getAsString());
                            } else {
                                throw new Exception(UmeApplication.getAppContext().getText(R.string.preferences_file_is_corrupted).toString());
                            }
                        }
                    }

                    editor.commit();

                    if (backup.has("groups")) {
                        String groupsJson = backup.get("groups").getAsString();
                        saveGroupsFromJsonCompatibility(groupsJson);
                    }

                    Shared.preferencesImportExportResult = Constants.PREFERENCES_IMPORTED;
                    Shared.preferencesImportExportMessage = UmeApplication.getAppContext().getText(R.string.imported_from_file) + getDisplayPath(uri.getPath());
                } catch (Exception e) {
                    Shared.preferencesImportExportResult = Constants.PREFERENCES_IMPORT_FAILED;
                    Shared.preferencesImportExportMessage = UmeApplication.getAppContext().getText(R.string.error_while_importing) + e.getMessage();
                }
            }
            // ========================================

            // UME 5.0 - 6.0 (version code 12 - 14)
            // ========================================
            if (preferencesCodeVersion == 12 || preferencesCodeVersion == 13 || preferencesCodeVersion == 14) {
                try {
                    File iconsDir = new File(context.getFilesDir(), "Icons");

                    try (ZipInputStream zis = new ZipInputStream(new BufferedInputStream(context.getContentResolver().openInputStream(uri)))) {
                        ZipEntry entry;
                        byte[] buffer = new byte[8192];

                        while ((entry = zis.getNextEntry()) != null) {
                            String name = entry.getName();

                            if (name.equals("Preferences.json")) {
                                StringBuilder sb = new StringBuilder();
                                int len;
                                while ((len = zis.read(buffer)) > 0) {
                                    sb.append(new String(buffer, 0, len));
                                }

                                JsonObject backup = JsonParser.parseString(sb.toString()).getAsJsonObject();

                                SharedPreferences.Editor editor = getSharedPreferences().edit();

                                for (String key : backup.keySet()) {
                                    if (backup.get(key).isJsonPrimitive()) {
                                        JsonPrimitive prim = backup.get(key).getAsJsonPrimitive();

                                        if (key.equals("isFirstStart")) {
                                            editor.putBoolean(key, prim.getAsBoolean());
                                        } else if (key.equals("moduleStatus")) {
                                            editor.putString(key, prim.getAsString());
                                        } else if (key.equals("preferencesCreated")) {
                                            editor.putBoolean(key, prim.getAsBoolean());
                                        } else if (key.equals("moduleStatusTime")) {
                                            editor.putLong(key, prim.getAsLong());
                                        } else if (key.equals("APP_VERSION_CODE")) {
                                            editor.putInt(key, prim.getAsInt());
                                        } else if (key.equals("isUpdatesManagerExtendedPreferencesFile")) {

                                        } else if (key.equals("groups")) {

                                        } else {
                                            throw new Exception(UmeApplication.getAppContext().getText(R.string.preferences_file_is_corrupted).toString());
                                        }
                                    }
                                }

                                editor.commit();

                                if (backup.has("groups")) {
                                    String groupsJson = backup.get("groups").getAsString();
                                    List<GroupCompatibility> groups = gson.fromJson(groupsJson, new TypeToken<List<GroupCompatibility>>() {
                                    }.getType());
                                    setGroupsCompatibility(groups);
                                }

                            }

                            if (name.startsWith("Icons/")) {
                                if (!iconsDir.exists()) iconsDir.mkdirs();
                                File outFile = new File(context.getFilesDir() + "/" + name);

                                try (FileOutputStream fos = new FileOutputStream(outFile)) {
                                    int len;
                                    while ((len = zis.read(buffer)) > 0) {
                                        fos.write(buffer, 0, len);
                                    }
                                }
                            }

                            zis.closeEntry();
                        }
                    }

                    Shared.preferencesImportExportResult = Constants.PREFERENCES_IMPORTED;
                    Shared.preferencesImportExportMessage = UmeApplication.getAppContext().getText(R.string.imported_from_file) + getDisplayPath(uri.getPath());
                } catch (Exception e) {
                    Shared.preferencesImportExportResult = Constants.PREFERENCES_IMPORT_FAILED;
                    Shared.preferencesImportExportMessage = UmeApplication.getAppContext().getText(R.string.error_while_importing) + e.getMessage();
                }
            }
            // ========================================

            // UME 7.0 (version code 15)
            // ========================================
            if (preferencesCodeVersion == 15) {
                try {
                    try (ZipInputStream zis = new ZipInputStream(new BufferedInputStream(context.getContentResolver().openInputStream(uri)))) {
                        ZipEntry entry;
                        byte[] buffer = new byte[8192];

                        while ((entry = zis.getNextEntry()) != null) {
                            String name = entry.getName();

                            if (name.equals("Preferences.json")) {
                                StringBuilder sb = new StringBuilder();
                                int len;
                                while ((len = zis.read(buffer)) > 0) {
                                    sb.append(new String(buffer, 0, len));
                                }

                                JsonObject backup = JsonParser.parseString(sb.toString()).getAsJsonObject();

                                SharedPreferences.Editor editor = getSharedPreferences().edit();

                                for (String key : backup.keySet()) {
                                    if (backup.get(key).isJsonPrimitive()) {
                                        JsonPrimitive prim = backup.get(key).getAsJsonPrimitive();

                                        if (key.equals("welcomeMessageShown")) {
                                            editor.putBoolean(key, prim.getAsBoolean());
                                        } else if (key.equals("moduleStatus")) {
                                            editor.putString(key, prim.getAsString());
                                        } else if (key.equals("preferencesCreated")) {
                                            editor.putBoolean(key, prim.getAsBoolean());
                                        } else if (key.equals("moduleStatusTime")) {
                                            editor.putLong(key, prim.getAsLong());
                                        } else if (key.equals("APP_VERSION_CODE")) {
                                            editor.putInt(key, prim.getAsInt());
                                        } else if (key.equals("isUpdatesManagerExtendedPreferencesFile")) {

                                        } else if (key.equals("groups")) {

                                        } else {
                                            throw new Exception(UmeApplication.getAppContext().getText(R.string.preferences_file_is_corrupted).toString());
                                        }
                                    }
                                }

                                editor.commit();

                                if (backup.has("groups")) {
                                    String groupsJson = backup.get("groups").getAsString();
                                    List<Group> groups = gson.fromJson(groupsJson, new TypeToken<List<Group>>() {
                                    }.getType());
                                    setGroups(groups);
                                }

                            }

                            if (name.startsWith("Icons/")) {
                                File outFile = new File(context.getFilesDir(), name);
                                File parent = outFile.getParentFile();
                                if (parent != null && !parent.exists()) parent.mkdirs();
                                try (FileOutputStream fos = new FileOutputStream(outFile)) {
                                    int len;
                                    while ((len = zis.read(buffer)) > 0) {
                                        fos.write(buffer, 0, len);
                                    }
                                }
                            }

                            zis.closeEntry();
                        }
                    }

                    Shared.preferencesImportExportResult = Constants.PREFERENCES_IMPORTED;
                    Shared.preferencesImportExportMessage = UmeApplication.getAppContext().getText(R.string.imported_from_file) + getDisplayPath(uri.getPath());
                } catch (Exception e) {
                    Shared.preferencesImportExportResult = Constants.PREFERENCES_IMPORT_FAILED;
                    Shared.preferencesImportExportMessage = UmeApplication.getAppContext().getText(R.string.error_while_importing) + e.getMessage();
                }
            }
            // ========================================
        }

        upgradePreferencesDatabase();
        Shared.preferencesState = Constants.PREFERENCES_READY;
        sendBroadcastPreferencesStateChanged();
    }

    private void saveGroupsFromJsonCompatibility(String json) {
        if (json == null || json.isEmpty()) return;
        Gson gson = new Gson();
        Type type = new TypeToken<ArrayList<GroupInfoCompatibility>>(){}.getType();
        List<GroupInfoCompatibility> loadedGroups = gson.fromJson(json, type);
        if (loadedGroups != null) {
            saveGroupsCompatibility(loadedGroups);
        }
    }

    private void saveGroupsCompatibility(List<GroupInfoCompatibility> groups) {
        Gson gson = new Gson();
        String json = gson.toJson(groups);
        SharedPreferences.Editor editor = UmeApplication.getAppContext().getSharedPreferences("Groups", Context.MODE_WORLD_READABLE).edit();
        editor.putString("groups_list", json).apply();
        editor.apply();
    }

    public void saveAppIconCompatibility(Context context, Drawable icon, String packageName) {
        try {
            if (icon == null) {
                return;
            }

            try {
                Bitmap bitmap = Utils.drawableToBitmap(icon);
                File dir = new File(context.getFilesDir(), "Icons");
                if (!dir.exists() && !dir.mkdirs()) {
                    return;
                }
                File file = new File(dir, packageName + ".png");
                FileOutputStream fos = new FileOutputStream(file);
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos);
                fos.flush();
                fos.close();
            } catch (Exception e) {

            }
        } catch (Exception e) {

        }
    }

    public Drawable getSavedAppIconCompatibility(Context context, String packageName) {
        File file = new File(context.getFilesDir(), "Icons/" + packageName + ".png");
        if (!file.exists()) {
            return null;
        }
        return Drawable.createFromPath(file.getAbsolutePath());
    }

    private static String getDisplayPath(String path) {
        if (path.startsWith("/document/")) {
            path = path.substring("/document/".length());
        }

        int colon = path.indexOf(':');
        if (colon != -1) {
            path = path.substring(0, colon) + "/" + path.substring(colon + 1);
        }

        if (path.startsWith("raw/")) {
            path = path.substring("raw/".length());
        }

        return path;
    }

    public void sendBroadcastPreferencesStateChanged() {
        Intent intent = new Intent(Constants.BROADCAST_NAME);
        intent.putExtra(Constants.KEY_TYPE, Constants.TYPE_EVENT);
        intent.putExtra(Constants.KEY_EVENT, Constants.EVENT_PREFERENCES_STATE_CHANGED);
        LocalBroadcastManager.getInstance(UmeApplication.getAppContext()).sendBroadcast(intent);
    }

    public boolean isPreferencesUpgradeNeeded() {
        if (!getBooleanPreference("preferencesCreated", false)) {
            return false;
        } else {
            if (getIntPreference("APP_VERSION_CODE", 0) == Constants.APP_VERSION_CODE) {
                return false;
            } else {
                return true;
            }
        }
    }

    public synchronized void upgradePreferencesDatabase() {
        // Do not do "setIntPreference("APP_VERSION_CODE", Shared.APP_VERSION_CODE)" because it can be forgotten
        // in the next version and will set the "APP_VERSION_CODE" directly to the new version, skipping upgrade
        // for versions in between. Always put version code manually in each
        // "setIntPreference("APP_VERSION_CODE" ...)".
        //
        // "setIntPreference("APP_VERSION_CODE" ...)" must be at the end of each version upgrade procedure in
        // order for the Xposed part to recognize preferences as valid when they are really ready.

        if (!isPreferencesUpgradeNeeded()) { return; }
        Shared.preferencesState = Constants.UPGRADING_PREFERENCES;
        sendBroadcastPreferencesStateChanged();

        // From version code 8 and below (UME 3.1 and below)
        if (getIntPreference("APP_VERSION_CODE", 0) == 0) {
            setBooleanPreference("isFirstStart", !getBooleanPreference("welcomeMessageShown", false));
            deletePreference("welcomeMessageShown");
            List<String> appsToBlockUpdates = Arrays.asList((getStringPreference("appsToBlockUpdates", "")).split(","));
            List<GroupInfoCompatibility> groups = new ArrayList<>();
            groups.add(new GroupInfoCompatibility(UmeApplication.getAppContext().getResources().getString(R.string.default_group_name), "", String.join(",", appsToBlockUpdates), true, "enabled_immediately", 0L));
            saveGroupsCompatibility(groups);
            deletePreference("appsToBlockUpdates");
            if (getBooleanPreference("moduleEnabled", false)) {
                setStringPreference("moduleStatus", "enabled_immediately");
            } else {
                setStringPreference("moduleStatus", "disabled");
            }
            setLongPreference("moduleStatusTime", 0L);
            deletePreference("moduleEnabled");
            setIntPreference("APP_VERSION_CODE", 9);
        }

        // From version code 9 - 10 (UME 4.0 - 4.1)
        if (getIntPreference("APP_VERSION_CODE", 0) == 9 || getIntPreference("APP_VERSION_CODE", 0) == 10) {
            setIntPreference("APP_VERSION_CODE", 11);
        }

        // From version code 11 (UME 4.2)
        if (getIntPreference("APP_VERSION_CODE", 0) == 11) {
            PackageManager pm = context.getPackageManager();
            List<GroupCompatibility> newGroupsCompatibility = new ArrayList<>();
            List<GroupInfoCompatibility> groupInfosCompatibility = getGroupsCompatibilityV1();
            for (GroupInfoCompatibility groupInfoCompatibility : groupInfosCompatibility) {
                Set<SavedAppCompatibility> savedApps = new HashSet<>();
                List<String> appsToBlockUpdates = Arrays.asList(groupInfoCompatibility.getAppsToBlockUpdates().split(","));
                for (String app : appsToBlockUpdates) {
                    try {
                        ApplicationInfo installedApp = pm.getApplicationInfo(app, PackageManager.GET_META_DATA);
                        savedApps.add(new SavedAppCompatibility(installedApp.loadLabel(pm).toString(), app, Status.ENABLED_IMMEDIATELY));
                        saveAppIconCompatibility(context, installedApp.loadIcon(pm), app);
                    } catch (Exception e) {

                    }
                }
                newGroupsCompatibility.add(new GroupCompatibility(groupInfoCompatibility.getName(), groupInfoCompatibility.getInstallationSources(), savedApps, groupInfoCompatibility.getBlockAllInstallationSources(), groupInfoCompatibility.getStatus(), groupInfoCompatibility.getStatusTime()));
            }
            setGroupsCompatibility(newGroupsCompatibility);
            deletePreference("groups_list");
            deletePreference("groupToEdit");
            context.deleteSharedPreferences("Groups");
            setIntPreference("APP_VERSION_CODE", 12);
        }

        // From version code 12 - 13 (UME 5.0 - 5.1)
        if (getIntPreference("APP_VERSION_CODE", 0) == 12 || getIntPreference("APP_VERSION_CODE", 0) == 13) {
            setIntPreference("APP_VERSION_CODE", 14);
        }

        // From version code 14 (UME 6.0)
        if (getIntPreference("APP_VERSION_CODE", 0) == 14) {
            List<Group> newGroups = new ArrayList<>();
            List<GroupCompatibility> oldGroups = getGroupsCompatibilityV2();

            if (oldGroups != null) {
                PackageManager pm = context.getPackageManager();

                for (GroupCompatibility gc : oldGroups) {
                    Group newGroup = new Group(gc.getName(), new HashSet<>(), new HashSet<>(), gc.getBlockAllInstallationSources(), gc.getStatus(), gc.getStatusTime());

                    HashSet<InstallationSource> sources = new HashSet<>();
                    String raw = gc.getInstallationSources();
                    if (raw != null && !raw.trim().isEmpty()) {
                        for (String pkg : raw.split(",")) {
                            pkg = pkg.trim();
                            if (pkg.isEmpty()) continue;
                            try {
                                String label = pm.getApplicationLabel(pm.getApplicationInfo(pkg, PackageManager.GET_META_DATA)).toString();
                                Drawable icon = pm.getApplicationIcon(pkg);
                                sources.add(new InstallationSource(label, pkg, icon, true, newGroup.getId()));
                            } catch (Exception ignored) {
                            }
                        }
                    }
                    newGroup.setInstallationSources(sources);

                    Set<SavedApp> apps = new HashSet<>();
                    if (gc.getAppsToBlockUpdates() != null) {
                        for (SavedAppCompatibility sa : gc.getAppsToBlockUpdates()) {
                            Drawable icon = getSavedAppIconCompatibility(context, sa.packageName);
                            apps.add(new SavedApp(sa.appName, sa.packageName, icon, sa.status, sa.statusTime, newGroup.getId()));
                        }
                    }
                    newGroup.setAppsToBlockUpdates(apps);

                    newGroups.add(newGroup);
                }
            }

            File iconsDir = new File(context.getFilesDir(), "Icons");
            if (iconsDir.exists() && iconsDir.isDirectory()) {
                File[] pngs = iconsDir.listFiles((dir, name) -> name != null && name.toLowerCase().endsWith(".png"));
                if (pngs != null) {
                    for (File f : pngs) {
                        if (f.isFile()) f.delete();
                    }
                }
            }

            deletePreference("groups");
            setGroups(newGroups);
            deletePreference("isFirstStart");
            setIntPreference("APP_VERSION_CODE", 15);
        }

        Shared.preferencesState = Constants.PREFERENCES_READY;
        sendBroadcastPreferencesStateChanged();
    }
}

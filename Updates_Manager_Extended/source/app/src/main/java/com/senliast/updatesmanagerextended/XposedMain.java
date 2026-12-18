package com.senliast.updatesmanagerextended;

import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Binder;
import android.os.Build;
import android.os.Parcel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XSharedPreferences;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

import static de.robv.android.xposed.XposedHelpers.findClass;

public class XposedMain implements IXposedHookLoadPackage {
    private static final String listenPackage = "android";
    private Class<?> packageManagerExceptionClass;
    private static final int INSTALL_FAILED_INVALID_APK = -2;
    private String cachedModuleStatus = Status.DISABLED;
    private Long cachedModuleStatusTime = 0L;
    private List<Group> cachedGroups = new ArrayList<>();
    private boolean isAnythingCached = false;
    private static final long MATCH_ANY_USER = 0x00400000L;
    private static volatile int sCompanionUid = -1;
    private static final ThreadLocal<Boolean> IN_UID_CHECK = ThreadLocal.withInitial(() -> false);
    private static final ThreadLocal<Boolean> IN_MERGE = ThreadLocal.withInitial(() -> false);
    private static volatile int[] sCachedUserIds = null;
    private static volatile long sUserIdsCacheTime = 0;
    private static final long USER_IDS_CACHE_MS = 30_000;
    private static final int XPOSED_PART_VERSION_CODE = 15;

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) throws Throwable {
        if (!lpparam.packageName.equals(listenPackage)) { return; }

        Class<?> PackageInstallerSessionClass = findClass(
                "com.android.server.pm.PackageInstallerSession",
                lpparam.classLoader);

        if (packageManagerExceptionClass == null) {
            try {
                packageManagerExceptionClass = XposedHelpers.findClass(
                        "com.android.server.pm.PackageManagerException",
                        lpparam.classLoader
                );
            } catch (Throwable t) {
                return;
            }
        }

        // Android 8.0
        if (Build.VERSION.SDK_INT == Build.VERSION_CODES.O) {
            hookAndroid8Dot0(PackageInstallerSessionClass, lpparam.classLoader);
        }

        // Android 8.1 - 10
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1 && Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q) {
            hookAndroid8Dot1to10(PackageInstallerSessionClass, lpparam.classLoader);
        }

        // Android 11 and up
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            hookAndroid11AndUp(PackageInstallerSessionClass, lpparam.classLoader);
        }

        hookEnforceCrossUser(lpparam.classLoader);
        hookShouldFilterApplication(lpparam.classLoader);
        hookAppsFilter(lpparam.classLoader);
        hookPermissionChecks(lpparam.classLoader);
        hookInstalledLists(lpparam.classLoader);
        hookApplicationInfoAndIcon(lpparam.classLoader);
        hookService(lpparam.classLoader);
    }

    private Throwable newBlockedInstallException() {
        if (packageManagerExceptionClass == null) { return null; }

        try {
            return (Throwable) XposedHelpers.newInstance(
                    packageManagerExceptionClass,
                    INSTALL_FAILED_INVALID_APK,
                    "Installation blocked by Updates Manager Extended"
            );
        } catch (Throwable t) {
            return null;
        }
    }

    private Class<?> findApkLiteClass(ClassLoader cl) {
        try {
            return XposedHelpers.findClass("android.content.pm.parsing.ApkLite", cl);
        } catch (Throwable ignored) {

        }

        try {
            return XposedHelpers.findClass("android.content.pm.PackageParser$ApkLite", cl);
        } catch (Throwable ignored) {

        }

        return null;
    }

    private void hookAndroid8Dot0(Class<?> sessionClass, ClassLoader cl) {
        Class<?> apkLiteClass = findApkLiteClass(cl);

        if (apkLiteClass == null) { return; }

        XposedHelpers.findAndHookMethod(
                sessionClass,
                "assertApkConsistent",
                String.class,
                apkLiteClass,
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        Object session = param.thisObject;
                        Object apk = param.args[1];

                        String packageName = null;
                        try {
                            packageName = (String) XposedHelpers.getObjectField(apk, "packageName");
                        } catch (Throwable ignored) {

                        }

                        String installerPackageName = null;
                        try {
                            installerPackageName = (String) XposedHelpers.getObjectField(
                                    session,
                                    "mInstallerPackageName");
                        } catch (Throwable ignored) {

                        }

                        if (shouldBlockInstall(packageName, installerPackageName, cl)) {
                            Throwable pme = newBlockedInstallException();
                            if (pme != null) {
                                param.setThrowable(pme);
                            }
                        }
                    }
                }
        );
    }

    private void hookAndroid8Dot1to10(Class<?> sessionClass, ClassLoader cl) {
        Class<?> apkLiteClass = findApkLiteClass(cl);

        if (apkLiteClass == null) { return; }

        XposedHelpers.findAndHookMethod(
                sessionClass,
                "assertApkConsistentLocked",
                String.class,
                apkLiteClass,
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        Object session = param.thisObject;
                        Object apk = param.args[1];

                        String packageName = null;
                        try {
                            packageName = (String) XposedHelpers.getObjectField(
                                    apk,
                                    "packageName");
                        } catch (Throwable ignored) {
                            try {
                                packageName = (String) XposedHelpers.callMethod(
                                        apk,
                                        "getPackageName");
                            } catch (Throwable ignored2) {

                            }
                        }

                        String installerPackageName = null;
                        try {
                            installerPackageName = (String) XposedHelpers.getObjectField(
                                    session,
                                    "mInstallerPackageName");
                        } catch (Throwable ignored) {

                        }

                        if (shouldBlockInstall(packageName, installerPackageName, cl)) {
                            Throwable pme = newBlockedInstallException();
                            if (pme != null) {
                                param.setThrowable(pme);
                            }
                        }
                    }
                }
        );
    }

    private void hookAndroid11AndUp(Class<?> sessionClass, ClassLoader cl) {
        Class<?> apkLiteClass = findApkLiteClass(cl);

        if (apkLiteClass == null) { return; }

        XposedHelpers.findAndHookMethod(
                sessionClass,
                "assertApkConsistentLocked",
                String.class,
                apkLiteClass,
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        Object session = param.thisObject;
                        Object apk = param.args[1];

                        String packageName = null;
                        try {
                            packageName = (String) XposedHelpers.callMethod(
                                    apk,
                                    "getPackageName");
                        } catch (Throwable ignored) {
                            try {
                                packageName = (String) XposedHelpers.getObjectField(
                                        apk,
                                        "packageName");
                            } catch (Throwable ignored2) {

                            }
                        }

                        String installerPackageName = null;
                        try {
                            Object installSource = XposedHelpers.getObjectField(session, "mInstallSource");
                            if (installSource != null) {
                                try {
                                    installerPackageName = (String) XposedHelpers.getObjectField(
                                            installSource,
                                            "mInstallerPackageName");
                                } catch (Throwable ignored) {
                                    installerPackageName = (String) XposedHelpers.getObjectField(
                                            installSource,
                                            "installerPackageName");
                                }
                            }
                        } catch (Throwable ignored) {

                        }

                        if (shouldBlockInstall(packageName, installerPackageName, cl)) {
                            Throwable pme = newBlockedInstallException();
                            if (pme != null) {
                                param.setThrowable(pme);
                            }
                        }
                    }
                }
        );
    }

    public boolean shouldBlockInstall(String app, String source, ClassLoader classLoader) {
        // Do not block installation after the app has been uninstalled.
        if (!isPackageInstalledForAnyUser(app, classLoader)) {
            return false;
        }

        XSharedPreferences globalPreferences = new XSharedPreferences("com.senliast.updatesmanagerextended", "Preferences");


        if (globalPreferences.getInt("APP_VERSION_CODE", 0) == Constants.APP_VERSION_CODE) {
            // App version code from settings was successfully read and it matches the current
            // running UME version (both app and system framework) - settings can be read from it.
            isAnythingCached = true;
            cachedModuleStatus = globalPreferences.getString("moduleStatus", Status.DISABLED);
            cachedModuleStatusTime = globalPreferences.getLong("moduleStatusTime", 0L);
            cachedGroups.clear();
            cachedGroups = getGroups();
        } else {
            // Either the version of settings could not be read or it doesnt match with the UME
            // version, running in system framework.  We will check it now.
            if (globalPreferences.getBoolean("preferencesCreated", false)) {
                // If the value "preferencesCreated" was successfully read - it means that settings are
                // readable but the version doesnt match. This is the case when device has been
                // rebooted but settings were not updated yet (for example, the UME app was not yet
                // started by Android). In this case, we will block every update attempt in order to
                // prevent updates in the time between device reboot and startup of the app. Now,
                // nothing can be cached, because readable settings mean that a reboot has been
                // performed.
                return true;
            } else {
                // Preferences are not readable. If something is cached - it means, the module has been
                // updated and device has not been rebooted yet, if nothing is cached - its a fresh
                // install and the UME app was never opened. In first case we will use cached values to
                // prevent updates according to last cached settings, in order to not to rush the users
                // to reboot their device. In second case we will not prevent any updates, since
                // nothing is configured.
                if (!isAnythingCached) {
                    return false;
                }
            }
        }

        if (cachedModuleStatus.equals(Status.ENABLED_IMMEDIATELY)
                || (cachedModuleStatus.equals(Status.ENABLED_SINCE)
                && System.currentTimeMillis() >= cachedModuleStatusTime)) {
            for (Group group : cachedGroups) {
                if (group.getStatus().equals(Status.ENABLED_IMMEDIATELY)
                        || (group.getStatus().equals(Status.ENABLED_SINCE)
                        && System.currentTimeMillis() >= group.getStatusTime())) {
                    Set<SavedApp> appsToBlockUpdates = group.getAppsToBlockUpdates();
                    Set<InstallationSource> installationSourcesToBlock = group.getInstallationSources();
                    boolean installationSourcesToBlockContainsSource = false;
                    for (InstallationSource installationSource : installationSourcesToBlock) {
                        if (installationSource.getPackageName().equals(source)) {
                            installationSourcesToBlockContainsSource = true;
                            break;
                        }
                    }
                    if (installationSourcesToBlockContainsSource || group.getBlockAllInstallationSources()) {
                        for (SavedApp savedApp : appsToBlockUpdates) {
                            if (savedApp.getPackageName().equals(app)
                                    && (savedApp.getStatus().equals(Status.ENABLED_IMMEDIATELY)
                                    || (savedApp.getStatus().equals(Status.ENABLED_SINCE)
                                    && (System.currentTimeMillis() >= savedApp.getStatusTime())))) {
                                return true;
                            }
                        }
                    }
                }
            }
        }
        return false;
    }

    public List<Group> getGroups() {
        Gson gson = new Gson();
        List<Group> groups = new ArrayList<>();
        XSharedPreferences groupsPreferences = new XSharedPreferences("com.senliast.updatesmanagerextended", "Preferences");
        String json = groupsPreferences.getString("groups", null);

        if (json != null) {
            Type type = new TypeToken<ArrayList<Group>>(){}.getType();
            List<Group> loadedList = gson.fromJson(json, type);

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

    // PackageManager is not available because we dont have a context. But since we are in system_server -
    // we can use reflection and check if an app is installed using Android internal methods.
    public boolean isPackageInstalledForAnyUser(String packageName, ClassLoader classLoader) {
        try {
            Class<?> appGlobalsClass = XposedHelpers.findClass(
                    "android.app.AppGlobals",
                    classLoader
            );

            Object packageManager = XposedHelpers.callStaticMethod(
                    appGlobalsClass,
                    "getPackageManager"
            );

            final long MATCH_ANY_USER = 0x00400000L;
            Object packageInfo;

            if (Build.VERSION.SDK_INT >= 33) {
                packageInfo = XposedHelpers.callMethod(
                        packageManager,
                        "getPackageInfo",
                        packageName,
                        MATCH_ANY_USER,
                        0
                );
            } else {
                packageInfo = XposedHelpers.callMethod(
                        packageManager,
                        "getPackageInfo",
                        packageName,
                        (int) MATCH_ANY_USER,
                        0
                );
            }

            return packageInfo != null;
        } catch (Throwable t) {
            return false;
        }
    }

    private void hookEnforceCrossUser(ClassLoader cl) {
        String[] concreteClasses = {
                "com.android.server.pm.ComputerEngine",
                "com.android.server.pm.PackageManagerService"
        };
        for (String name : concreteClasses) {
            Class<?> clazz = XposedHelpers.findClassIfExists(name, cl);
            if (clazz == null) continue;
            try {
                XposedBridge.hookAllMethods(clazz, "enforceCrossUserPermission", new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        if (IN_MERGE.get()) return;
                        if (isCompanionCalling(cl)) param.setResult(null);
                    }
                });
            } catch (Throwable t) {

            }
        }
    }

    private void hookShouldFilterApplication(ClassLoader cl) {
        String[] concreteClasses = {
                "com.android.server.pm.ComputerEngine",
                "com.android.server.pm.PackageManagerService"
        };
        for (String name : concreteClasses) {
            Class<?> clazz = XposedHelpers.findClassIfExists(name, cl);
            if (clazz == null) continue;
            try {
                XposedBridge.hookAllMethods(clazz, "shouldFilterApplication", new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        if (isCompanionCalling(cl)) param.setResult(false);
                    }
                });
            } catch (Throwable t) {

            }
        }
    }

    private void hookAppsFilter(ClassLoader cl) {
        String[] possibleClasses = {
                "com.android.server.pm.AppsFilterImpl",
                "com.android.server.pm.AppsFilterBase",
                "com.android.server.pm.AppsFilter",
                "com.android.server.pm.AppsFilterLocked",
                "com.android.server.pm.AppsFilterSnapshotImpl"
        };

        for (String name : possibleClasses) {
            Class<?> clazz = XposedHelpers.findClassIfExists(name, cl);
            if (clazz == null) continue;

            String[] methods = {"shouldFilterApplication", "shouldFilterApplicationInternal"};
            for (String method : methods) {
                try {
                    XposedBridge.hookAllMethods(clazz, method, new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            if (isCompanionCalling(cl)) param.setResult(false);
                        }
                    });
                } catch (Throwable ignored) {

                }
            }
        }
    }

    private void hookPermissionChecks(ClassLoader cl) {
        String[] classes = {
                "com.android.server.pm.permission.PermissionManagerService",
                "com.android.server.pm.permission.PermissionManagerServiceImpl",
                "com.android.server.pm.PackageManagerService"
        };
        for (String name : classes) {
            Class<?> clazz = XposedHelpers.findClassIfExists(name, cl);
            if (clazz == null) continue;
            XC_MethodHook grant = new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    String perm = extractPermission(param);
                    if (perm != null && perm.contains("INTERACT_ACROSS_USERS")
                            && isCompanionCalling(cl)) {
                        param.setResult(PackageManager.PERMISSION_GRANTED);
                    }
                }
            };
            try {
                XposedBridge.hookAllMethods(clazz, "checkUidPermission", grant);
                XposedBridge.hookAllMethods(clazz, "checkPermission", grant);
            } catch (Throwable ignored) {

            }
        }
    }

    private String extractPermission(XC_MethodHook.MethodHookParam param) {
        for (Object arg : param.args) {
            if (arg instanceof String && ((String) arg).startsWith("android.permission.")) {
                return (String) arg;
            }
        }
        return null;
    }

    private void hookInstalledLists(ClassLoader cl) {
        String[] concreteClasses = {
                "com.android.server.pm.ComputerEngine",
                "com.android.server.pm.PackageManagerService"
        };
        for (String name : concreteClasses) {
            Class<?> clazz = XposedHelpers.findClassIfExists(name, cl);
            if (clazz == null) continue;

            String[] methods = {
                    "getInstalledPackages",
                    "getInstalledPackagesBody",
                    "getInstalledApplications",
                    "getInstalledApplicationsListInternal"
            };
            for (String method : methods) {
                try {
                    XposedBridge.hookAllMethods(clazz, method, new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            if (IN_MERGE.get()) return;
                            if (!isCompanionCalling(cl)) return;
                            forceMatchAnyUser(param);
                        }

                        @Override
                        protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                            if (IN_MERGE.get()) return;
                            if (!isCompanionCalling(cl)) return;
                            if (param.method.getName().equals("getInstalledPackages")) {
                                mergePackages(param, cl);
                            } else if (param.method.getName().equals("getInstalledApplications")) {
                                mergeApplications(param, cl);
                            }
                        }
                    });
                } catch (Throwable t) {

                }
            }
        }
    }

    private void forceMatchAnyUser(XC_MethodHook.MethodHookParam param) {
        if (param.args == null || param.args.length == 0) return;
        Object flags = param.args[0];
        if (flags instanceof Integer) {
            param.args[0] = ((Integer) flags) | (int) MATCH_ANY_USER;
        } else if (flags instanceof Long) {
            param.args[0] = ((Long) flags) | MATCH_ANY_USER;
        }
    }

    @SuppressWarnings("unchecked")
    private void mergePackages(XC_MethodHook.MethodHookParam param, ClassLoader cl) {
        try {
            IN_MERGE.set(true);
            Object originalResult = param.getResult();
            List<PackageInfo> base = extractList(originalResult);
            if (base == null) {
                return;
            }

            Map<String, PackageInfo> map = new HashMap<>();
            for (PackageInfo pi : base) {
                if (pi != null && pi.packageName != null) map.put(pi.packageName, pi);
            }

            int[] userIds = getUserIds(cl);
            if (userIds != null && userIds.length > 0) {
                int requestedUser = extractUserId(param.args);
                for (int userId : userIds) {
                    if (userId == requestedUser) continue;
                    try {
                        Object other = XposedBridge.invokeOriginalMethod(
                                param.method, param.thisObject,
                                buildArgsForUser(param.args, userId));
                        List<PackageInfo> list = extractList(other);
                        if (list != null) {
                            for (PackageInfo pi : list) {
                                if (pi != null && pi.packageName != null && !map.containsKey(pi.packageName)) {
                                    map.put(pi.packageName, pi);
                                }
                            }
                        }
                    } catch (Throwable t) {

                    }
                }
            }

            Object wrapped = wrapList(originalResult, new ArrayList<>(map.values()));
            if (wrapped != null) {
                param.setResult(wrapped);
            }
        } catch (Throwable t) {

        } finally {
            IN_MERGE.set(false);
        }
    }

    @SuppressWarnings("unchecked")
    private void mergeApplications(XC_MethodHook.MethodHookParam param, ClassLoader cl) {
        try {
            IN_MERGE.set(true);
            Object originalResult = param.getResult();
            List<ApplicationInfo> base = extractList(originalResult);
            if (base == null) {
                return;
            }

            Map<String, ApplicationInfo> map = new HashMap<>();
            for (ApplicationInfo ai : base) {
                if (ai != null && ai.packageName != null) map.put(ai.packageName, ai);
            }

            int[] userIds = getUserIds(cl);
            if (userIds != null && userIds.length > 0) {
                int requestedUser = extractUserId(param.args);
                for (int userId : userIds) {
                    if (userId == requestedUser) continue;
                    try {
                        Object other = XposedBridge.invokeOriginalMethod(
                                param.method, param.thisObject,
                                buildArgsForUser(param.args, userId));
                        List<ApplicationInfo> list = extractList(other);
                        if (list != null) {
                            for (ApplicationInfo ai : list) {
                                if (ai != null && ai.packageName != null && !map.containsKey(ai.packageName)) {
                                    map.put(ai.packageName, ai);
                                }
                            }
                        }
                    } catch (Throwable t) {

                    }
                }
            }

            Object wrapped = wrapList(originalResult, new ArrayList<>(map.values()));
            if (wrapped != null) {
                param.setResult(wrapped);
            }
        } catch (Throwable t) {

        } finally {
            IN_MERGE.set(false);
        }
    }

    private boolean isCompanionCalling(ClassLoader cl) {
        if (IN_UID_CHECK.get()) return false;
        try {
            IN_UID_CHECK.set(true);

            int uid = Binder.getCallingUid();
            if (uid < 10000) return false;

            if (sCompanionUid != -1) {
                int callingAppId = uid % 100000;
                int companionAppId = sCompanionUid % 100000;
                return callingAppId == companionAppId;
            }

            Object pm = XposedHelpers.callStaticMethod(
                    XposedHelpers.findClass("android.app.ActivityThread", cl),
                    "getPackageManager");
            String[] pkgs = (String[]) XposedHelpers.callMethod(pm, "getPackagesForUid", uid);
            if (pkgs != null) {
                for (String p : pkgs) {
                    if (Constants.COMPANION_PACKAGE.equals(p)) {
                        sCompanionUid = uid;
                        return true;
                    }
                }
            }
        } catch (Throwable t) {

        } finally {
            IN_UID_CHECK.set(false);
        }
        return false;
    }

    private int[] getUserIds(ClassLoader cl) {
        long now = System.currentTimeMillis();
        if (sCachedUserIds != null && (now - sUserIdsCacheTime) < USER_IDS_CACHE_MS) {
            return sCachedUserIds;
        }

        try {
            Class<?> ums = XposedHelpers.findClass("com.android.server.pm.UserManagerService", cl);
            Object instance = XposedHelpers.callStaticMethod(ums, "getInstance");
            if (instance != null) {
                int[] ids = (int[]) XposedHelpers.callMethod(instance, "getUserIds");
                if (ids != null && ids.length > 0) {
                    sCachedUserIds = ids;
                    sUserIdsCacheTime = now;
                    return ids;
                }
            }
        } catch (Throwable t) {

        }

        int[] fallback = new int[]{0};
        sCachedUserIds = fallback;
        sUserIdsCacheTime = now;
        return fallback;
    }

    private int extractUserId(Object[] args) {
        if (args == null || args.length == 0) return 0;
        Object last = args[args.length - 1];
        return (last instanceof Integer) ? (Integer) last : 0;
    }

    private Object[] buildArgsForUser(Object[] original, int userId) {
        Object[] args = original.clone();
        if (args.length > 0) {
            Object flags = args[0];
            if (flags instanceof Integer) {
                args[0] = ((Integer) flags) | (int) MATCH_ANY_USER;
            } else if (flags instanceof Long) {
                args[0] = ((Long) flags) | MATCH_ANY_USER;
            }
            args[args.length - 1] = userId;
        }
        return args;
    }

    @SuppressWarnings("unchecked")
    private <T> List<T> extractList(Object sliceOrList) {
        if (sliceOrList == null) return null;
        if (sliceOrList instanceof List) return (List<T>) sliceOrList;
        try {
            return (List<T>) XposedHelpers.callMethod(sliceOrList, "getList");
        } catch (Throwable ignored) {

        }
        try {
            return (List<T>) XposedHelpers.getObjectField(sliceOrList, "mList");
        } catch (Throwable ignored) {

        }
        return null;
    }

    private Object wrapList(Object originalResult, List<?> newList) {
        if (originalResult == null) return newList;
        try {
            return XposedHelpers.newInstance(originalResult.getClass(), newList);
        } catch (Throwable t) {
            return null;
        }
    }

    private void hookApplicationInfoAndIcon(ClassLoader cl) {
        String[] concreteClasses = {
                "com.android.server.pm.ComputerEngine",
                "com.android.server.pm.PackageManagerService"
        };

        for (String name : concreteClasses) {
            Class<?> clazz = XposedHelpers.findClassIfExists(name, cl);
            if (clazz == null) continue;

            String[] infoMethods = {
                    "getApplicationInfo",
                    "getApplicationInfoInternal"
            };
            for (String method : infoMethods) {
                try {
                    XposedBridge.hookAllMethods(clazz, method, new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                            if (IN_MERGE.get()) return;
                            if (!isCompanionCalling(cl)) return;
                            if (param.getResult() != null) return;

                            String packageName = null;
                            if (param.args != null && param.args.length > 0 && param.args[0] instanceof String) {
                                packageName = (String) param.args[0];
                            }
                            if (packageName == null) return;

                            int[] userIds = getUserIds(cl);
                            if (userIds == null) return;

                            int requestedUser = extractUserId(param.args);
                            for (int userId : userIds) {
                                if (userId == requestedUser) continue;
                                try {
                                    IN_MERGE.set(true);
                                    Object other = XposedBridge.invokeOriginalMethod(
                                            param.method, param.thisObject,
                                            buildArgsForUser(param.args, userId));
                                    if (other != null) {
                                        param.setResult(other);
                                        return;
                                    }
                                } catch (Throwable ignored) {

                                } finally {
                                    IN_MERGE.set(false);
                                }
                            }
                        }
                    });
                } catch (Throwable ignored) {

                }
            }
        }
    }

    private void hookService(ClassLoader cl) {
        String[] possibleClasses = {
                "com.android.server.pm.PackageManagerService",
                "com.android.server.pm.PackageManagerService$IPackageManagerImpl",
                "android.content.pm.IPackageManager$Stub",
                "com.android.server.pm.ComputerEngine"
        };

        for (String className : possibleClasses) {
            Class<?> clazz = XposedHelpers.findClassIfExists(className, cl);
            if (clazz == null) continue;

            try {
                XposedHelpers.findAndHookMethod(
                        clazz,
                        "onTransact",
                        int.class, Parcel.class, Parcel.class, int.class,
                        new XC_MethodHook() {
                            @Override
                            protected void beforeHookedMethod(MethodHookParam param) {
                                int code = (int) param.args[0];

                                // Always check if the caller is companion before responding in order to avoid detection
                                // by banking apps, etc.

                                if (code == XposedData.TRANSACTION_CODE_XPOSED_PART_VERSION_CODE) {
                                    if (isCompanionCalling(cl)) {
                                        Parcel data = (Parcel) param.args[1];
                                        Parcel reply = (Parcel) param.args[2];
                                        try {
                                            data.enforceInterface("android.content.pm.IPackageManager");
                                            reply.writeNoException();
                                            reply.writeInt(XPOSED_PART_VERSION_CODE);
                                            param.setResult(true);
                                        } catch (Exception ignored) {

                                        }
                                    }
                                }
                            }
                        }
                );
                return;
            } catch (Throwable t) {

            }
        }
    }
}
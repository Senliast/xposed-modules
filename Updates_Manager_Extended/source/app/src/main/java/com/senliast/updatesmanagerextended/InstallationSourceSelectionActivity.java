package com.senliast.updatesmanagerextended;

import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.color.DynamicColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;

import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import me.zhanghai.android.fastscroll.FastScroller;
import me.zhanghai.android.fastscroll.FastScrollerBuilder;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.appcompat.widget.Toolbar;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class InstallationSourceSelectionActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private InstallationSourceAdapter installationSourceAdapter;
    private List<InstallationSource> appList;
    private List<InstallationSource> finalAppList;
    private Set<InstallationSource> toggledApps;
    private boolean sortToggledFirst = false;
    private SearchView searchView;
    PreferencesManager preferencesManager = new PreferencesManager();
    private MaterialAlertDialogBuilder builder;
    private View viewDialogLoading;
    private AlertDialog alertDialogDialogLoading;
    private Toolbar toolbar;
    private List<Group> groups = new ArrayList<>();
    private MaterialSwitch switchBlockAll;
    PackageManager pm;
    private final ColorMatrix matrix = new ColorMatrix();
    MaterialCardView mcvBlockAll;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        DynamicColors.applyToActivityIfAvailable(this);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_installation_source_selection);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.activityInstallationSourceSelection), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());

            v.setPadding(
                    systemBars.left,
                    0,
                    systemBars.right,
                    systemBars.bottom
            );

            return insets;
        });
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.appBarLayout), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());

            v.setPadding(
                    v.getPaddingLeft(),
                    systemBars.top,
                    v.getPaddingRight(),
                    v.getPaddingBottom()
            );

            return insets;
        });
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        WindowInsetsControllerCompat controller = new WindowInsetsControllerCompat(getWindow(), getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(!Utils.isDarkModeActive());
        controller.setAppearanceLightNavigationBars(!Utils.isDarkModeActive());
        matrix.setSaturation(0f);
        toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayShowTitleEnabled(false);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setHomeButtonEnabled(true);
        toolbar.setNavigationIcon(R.drawable.back_button);
        recyclerView = findViewById(R.id.recyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setHasFixedSize(true);
        recyclerView.setVerticalScrollBarEnabled(true);
        recyclerView.setPadding(0, 0, 0, 0);
        FastScroller fastScroller = new FastScrollerBuilder(recyclerView)
                .setThumbDrawable(getDrawable(R.drawable.fastscroll_thumb))
                .setTrackDrawable(getDrawable(R.drawable.fastscroll_track))
                .setPadding(0, 0, 0, 0)
                .build();

        viewDialogLoading = getLayoutInflater().inflate(R.layout.dialog_loading, null);
        builder = new MaterialAlertDialogBuilder(this);
        alertDialogDialogLoading = builder.create();
        builder.setView(viewDialogLoading);
        alertDialogDialogLoading = builder.create();
        searchView = findViewById(R.id.searchView);
        setupSearchView();
        switchBlockAll = findViewById(R.id.switchBlockAll);
        mcvBlockAll = findViewById(R.id.cardBlockAll);

        appList = new ArrayList<>();
        finalAppList = new ArrayList<>();
        toggledApps = new HashSet<>();

        pm = getPackageManager();

        installationSourceAdapter = new InstallationSourceAdapter(finalAppList, new InstallationSourceAdapter.OnToggleListener() {
            @Override
            public void onToggle(String packageName, boolean isChecked) {
                // Update displayed objects
                for (InstallationSource src : appList) {
                    if (src.getPackageName().equals(packageName)) {
                        src.setEnabled(isChecked);
                        break;
                    }
                }

                // Update saved set
                boolean found = false;
                for (InstallationSource src : toggledApps) {
                    if (src.getPackageName().equals(packageName)) {
                        src.setEnabled(isChecked);
                        found = true;
                        break;
                    }
                }

                if (!found && isChecked) {
                    for (InstallationSource src : appList) {
                        if (src.getPackageName().equals(packageName)) {
                            toggledApps.add(new InstallationSource(
                                    src.getAppName(),
                                    src.getPackageName(),
                                    src.getIcon(),
                                    true,
                                    groups.get(Shared.groupIndexToEdit).getId()
                            ));
                            break;
                        }
                    }
                }

                boolean removed = false;
                if (!isChecked) {
                    toggledApps.removeIf(src -> src.getPackageName().equals(packageName));

                    boolean installed = false;
                    try {
                        pm.getApplicationInfo(packageName, 0);
                        installed = true;
                    } catch (PackageManager.NameNotFoundException ignored) {}

                    if (!installed) {
                        appList.removeIf(src -> src.getPackageName().equals(packageName));
                        removed = true;
                    }
                }

                saveGroups();

                if (removed || sortToggledFirst) {
                    filterApps();
                    sortApps();
                } else {
                    int position = -1;
                    for (int i = 0; i < finalAppList.size(); i++) {
                        if (finalAppList.get(i).getPackageName().equals(packageName)) {
                            position = i;
                            break;
                        }
                    }
                    if (position != -1) {
                        installationSourceAdapter.notifyItemChanged(position);
                    }
                }
            }
        });

        recyclerView.setAdapter(installationSourceAdapter);
        loadGroups();
        loadInstalledApps();

        toolbar.setNavigationOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        switchBlockAll.setOnCheckedChangeListener((buttonView, isChecked) -> {
            groups.get(Shared.groupIndexToEdit).setBlockAllInstallationSources(isChecked);

            if (isChecked) {
                toggledApps.clear();
                groups.get(Shared.groupIndexToEdit).setInstallationSources(new HashSet<>());
                saveGroups();

                for (InstallationSource src : appList) {
                    src.setEnabled(true);
                }
                disableRecyclerView();
                installationSourceAdapter.notifyDataSetChanged();
            } else {
                toggledApps.clear();
                for (InstallationSource src : appList) {
                    src.setEnabled(false);
                }
                saveGroups();
                enableRecyclerView();
                loadInstalledApps();
            }
        });

        mcvBlockAll.setOnClickListener(v ->
                switchBlockAll.setChecked(!switchBlockAll.isChecked())
        );

        if (groups.get(Shared.groupIndexToEdit).getBlockAllInstallationSources()) {
            switchBlockAll.setChecked(true);
            disableRecyclerView();
        } else {
            switchBlockAll.setChecked(false);
            enableRecyclerView();
        }
    }

    private void setupSearchView() {
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                filterApps();
                sortApps();
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                filterApps();
                sortApps();
                return true;
            }
        });

        searchView.setOnCloseListener(() -> {
            filterApps();
            sortApps();
            return false;
        });
    }

    private void filterApps() {
        String query = searchView.getQuery().toString();

        finalAppList.clear();
        if (query == null || query.trim().isEmpty()) {
            finalAppList.addAll(appList);
        } else {
            String lowerQuery = query.toLowerCase();
            for (InstallationSource app : appList) {
                if (app.getAppName().toLowerCase().contains(lowerQuery) ||
                        app.getPackageName().toLowerCase().contains(lowerQuery)) {
                    finalAppList.add(app);
                }
            }
        }
        installationSourceAdapter.notifyDataSetChanged();
    }

    private void loadInstalledApps() {
        alertDialogDialogLoading.show();
        alertDialogDialogLoading.setCancelable(false);
        alertDialogDialogLoading.setCanceledOnTouchOutside(false);
        alertDialogDialogLoading.setOnKeyListener((dialog, keyCode, event) -> true);

        final boolean blockAll = groups.get(Shared.groupIndexToEdit).getBlockAllInstallationSources();
        final List<InstallationSource> toggledSnapshot = new ArrayList<>(toggledApps);
        final int groupId = groups.get(Shared.groupIndexToEdit).getId();

        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(() -> {
            List<InstallationSource> newAppList = new ArrayList<>();
            List<InstallationSource> newToggledApps = new ArrayList<>();

            Set<String> toggledPackageNames = new HashSet<>();
            for (InstallationSource src : toggledSnapshot) {
                if (src.getPackageName() != null) {
                    toggledPackageNames.add(src.getPackageName());
                }
            }

            Set<String> targetPermissions = new HashSet<>();
            targetPermissions.add("android.permission.UPDATE_PACKAGES_WITHOUT_USER_ACTION");
            targetPermissions.add("android.permission.INSTALL_PACKAGES");
            targetPermissions.add("android.permission.USE_INSTALLER_V2");

            List<PackageInfo> packages = pm.getInstalledPackages(PackageManager.GET_PERMISSIONS);

            for (PackageInfo pkg : packages) {
                if (pkg.requestedPermissions == null) continue;

                boolean matches = false;
                for (String perm : pkg.requestedPermissions) {
                    if (targetPermissions.contains(perm)) {
                        matches = true;
                        break;
                    }
                }
                if (!matches) continue;

                String packageName = pkg.packageName;
                String appName = pkg.applicationInfo.loadLabel(pm).toString();
                Drawable appIcon = pkg.applicationInfo.loadIcon(pm);

                boolean isEnabled = !blockAll && toggledPackageNames.contains(packageName);

                InstallationSource item = new InstallationSource(
                        appName, packageName, appIcon, isEnabled, groupId);

                newAppList.add(item);

                if (isEnabled) {
                    newToggledApps.add(new InstallationSource(
                            appName, packageName, appIcon, true, groupId));
                }
            }

            if (!blockAll) {
                for (InstallationSource toggledApp : toggledSnapshot) {
                    boolean stillInstalled = false;
                    try {
                        pm.getApplicationInfo(toggledApp.getPackageName(), 0);
                        stillInstalled = true;
                    } catch (PackageManager.NameNotFoundException ignored) {}

                    if (!stillInstalled && toggledApp.isEnabled()) {
                        Drawable icon = toggledApp.getIcon();
                        if (icon != null) {
                            icon = icon.mutate();
                            icon.setColorFilter(new ColorMatrixColorFilter(matrix));
                        }

                        InstallationSource item = new InstallationSource(
                                toggledApp.getAppName(),
                                toggledApp.getPackageName(),
                                null,
                                true,
                                groupId);
                        item.setIcon(icon);

                        newAppList.add(item);
                        newToggledApps.add(toggledApp);
                    }
                }
            }

            runOnUiThread(() -> {
                appList.clear();
                appList.addAll(newAppList);

                toggledApps.clear();
                toggledApps.addAll(newToggledApps);

                saveGroups();

                filterApps();
                sortApps();

                if (blockAll) {
                    disableRecyclerView();
                } else {
                    enableRecyclerView();
                }

                alertDialogDialogLoading.dismiss();
            });
        });
        executor.shutdown();
    }

    private void sortApps() {
        if (sortToggledFirst && !switchBlockAll.isChecked()) {
            Collections.sort(finalAppList, new Comparator<InstallationSource>() {
                @Override
                public int compare(InstallationSource app1, InstallationSource app2) {
                    boolean isToggled1 = false;
                    boolean isToggled2 = false;
                    for (InstallationSource src : toggledApps) {
                        if (src.getPackageName().equals(app1.getPackageName())) isToggled1 = true;
                        if (src.getPackageName().equals(app2.getPackageName())) isToggled2 = true;
                    }
                    if (isToggled1 && !isToggled2) return -1;
                    if (!isToggled1 && isToggled2) return 1;
                    return app1.getAppName().compareToIgnoreCase(app2.getAppName());
                }
            });
        } else {
            Collections.sort(finalAppList, (app1, app2) -> app1.getAppName().compareToIgnoreCase(app2.getAppName()));
        }
        installationSourceAdapter.notifyItemRangeChanged(0, finalAppList.size());
    }

    private void loadGroups() {
        groups.addAll(preferencesManager.getGroups());
        if (installationSourceAdapter != null) { installationSourceAdapter.notifyDataSetChanged(); }
        toggledApps.clear();
        toggledApps.addAll(groups.get(Shared.groupIndexToEdit).getInstallationSources());
    }

    private void saveGroups() {
        groups.get(Shared.groupIndexToEdit).setInstallationSources(toggledApps);
        preferencesManager.setGroups(groups);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_installation_source_selection, menu);
        menu.findItem(R.id.actionSortToggledFirst).setChecked(sortToggledFirst);
        return true;
    }


    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.actionSortToggledFirst) {
            sortToggledFirst = !sortToggledFirst;
            item.setChecked(sortToggledFirst);
            sortApps();
            return true;
        } else if (id == android.R.id.home) {
            searchView.setQuery("", false);
            searchView.clearFocus();
            filterApps();
            sortApps();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void disableRecyclerView() {
        if (installationSourceAdapter != null) {
            installationSourceAdapter.setEnabled(false);
        }
        recyclerView.setAlpha(0.85f);
    }

    private void enableRecyclerView() {
        if (installationSourceAdapter != null) {
            installationSourceAdapter.setEnabled(true);
        }
        recyclerView.setAlpha(1.0f);
    }
}

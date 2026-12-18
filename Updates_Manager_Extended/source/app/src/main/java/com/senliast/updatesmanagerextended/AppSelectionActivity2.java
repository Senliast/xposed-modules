package com.senliast.updatesmanagerextended;

import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;

import com.google.android.material.color.DynamicColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.appcompat.widget.Toolbar;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import me.zhanghai.android.fastscroll.FastScroller;
import me.zhanghai.android.fastscroll.FastScrollerBuilder;

public class AppSelectionActivity2 extends AppCompatActivity {

    private RecyclerView recyclerView;
    private AppAdapter2 appAdapter;
    private List<DisplayedApp2> appList;
    private List<DisplayedApp2> finalAppList;
    private Set<SavedApp> savedApps;
    private boolean showSystemApps = false;
    private boolean sortToggledFirst = false;
    private SearchView searchView;
    PreferencesManager preferencesManager = new PreferencesManager();
    private MaterialAlertDialogBuilder builder;
    private View viewDialogLoading;
    private AlertDialog alertDialogDialogLoading;
    private Toolbar toolbar;
    private List<Group> groups = new ArrayList<>();
    private ColorMatrix matrix = new ColorMatrix();
    private ExecutorService executor;
    private Future<?> loadingTask;
    private int loadingTaskId = 0;
    private boolean activityResumed = false;

    @RequiresApi(api = Build.VERSION_CODES.TIRAMISU)
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        DynamicColors.applyToActivityIfAvailable(this);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_app_selection_2);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.activityAppSelection2), (v, insets) -> {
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
        FastScroller fastScroller = new FastScrollerBuilder(recyclerView)
                .setThumbDrawable(getDrawable(R.drawable.fastscroll_thumb))
                .setTrackDrawable(getDrawable(R.drawable.fastscroll_track))
                .build();
        viewDialogLoading = getLayoutInflater().inflate(R.layout.dialog_loading, null);
        builder = new MaterialAlertDialogBuilder(this);
        builder.setView(viewDialogLoading);
        alertDialogDialogLoading = builder.create();
        searchView = findViewById(R.id.searchView);
        setupSearchView();
        matrix.setSaturation(0f);

        appList = new ArrayList<>();
        finalAppList = new ArrayList<>();
        savedApps = new HashSet<>();

        appAdapter = new AppAdapter2(finalAppList, new AppAdapter2.OnToggleListener() {
            @Override
            public void onToggle(String appName, String packageName, Drawable appIcon, boolean isChecked) {
                boolean removed = false;

                // Update the displayed object
                for (DisplayedApp2 app : appList) {
                    if (app.getPackageName().equals(packageName)) {
                        app.setEnabled(isChecked);   // ← required
                        break;
                    }
                }
                for (DisplayedApp2 app : finalAppList) {
                    if (app.getPackageName().equals(packageName)) {
                        app.setEnabled(isChecked);   // ← required
                        break;
                    }
                }

                if (isChecked) {
                    savedApps.add(new SavedApp(
                            appName, packageName, appIcon,
                            Status.ENABLED_IMMEDIATELY, 0L,
                            groups.get(Shared.groupIndexToEdit).getId()
                    ));
                } else {
                    savedApps.removeIf(sa -> sa.getPackageName().equals(packageName));

                    boolean installed = false;
                    try {
                        getPackageManager().getApplicationInfo(packageName, 0);
                        installed = true;
                    } catch (PackageManager.NameNotFoundException ignored) {}

                    if (!installed) {
                        appList.removeIf(app -> app.getPackageName().equals(packageName));
                        removed = true;
                    }
                }

                saveToggledApps();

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
                        appAdapter.notifyItemChanged(position);
                    }
                }
            }
        });
        recyclerView.setAdapter(appAdapter);

        toolbar.setNavigationOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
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
            for (DisplayedApp2 app : appList) {
                if (app.getAppName().toLowerCase().contains(lowerQuery) ||
                        app.getPackageName().toLowerCase().contains(lowerQuery)) {
                    finalAppList.add(app);
                }
            }
        }
        appAdapter.notifyDataSetChanged();
    }


    private void loadInstalledApps() {
        if (!activityResumed) {
            return;
        }

        alertDialogDialogLoading.show();
        alertDialogDialogLoading.setCancelable(false);
        alertDialogDialogLoading.setCanceledOnTouchOutside(false);
        alertDialogDialogLoading.setOnKeyListener(
                (dialog, keyCode, event) -> true
        );

        final int currentTaskId = ++loadingTaskId;

        if (loadingTask != null && !loadingTask.isDone()) {
            loadingTask.cancel(true);
        }

        if (executor == null || executor.isShutdown()) {
            executor = Executors.newSingleThreadExecutor();
        }

        final List<SavedApp> savedAppsSnapshot = new ArrayList<>(savedApps);
        final boolean showSystemAppsSnapshot = showSystemApps;

        loadingTask = executor.submit(() -> {
            List<DisplayedApp2> newAppList = new ArrayList<>();
            List<SavedApp> newSavedApps = new ArrayList<>();
            PackageManager pm = getPackageManager();

            Set<String> savedPackageNames = new HashSet<>();
            for (SavedApp sa : savedAppsSnapshot) {
                if (sa.getPackageName() != null) {
                    savedPackageNames.add(sa.getPackageName());
                }
            }

            List<ApplicationInfo> apps = pm.getInstalledApplications(PackageManager.GET_META_DATA);

            try {
                // 1. Installed apps (respect showSystemApps)
                for (ApplicationInfo app : apps) {
                    if (Thread.currentThread().isInterrupted()) return;

                    boolean isSystem = (app.flags & ApplicationInfo.FLAG_SYSTEM) != 0
                            || (app.flags & ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0;

                    if (showSystemAppsSnapshot || !isSystem) {
                        try {
                            String appName = app.loadLabel(pm).toString();
                            Drawable appIcon = app.loadIcon(pm);
                            boolean isSaved = savedPackageNames.contains(app.packageName);

                            newAppList.add(new DisplayedApp2(appName, app.packageName, appIcon, isSaved));
                        } catch (Exception ignored) {}
                    }
                }

                // 2. Always show saved apps that are not installed (grayscale)
                for (SavedApp savedApp : savedAppsSnapshot) {
                    if (Thread.currentThread().isInterrupted()) return;

                    boolean installed = false;
                    try {
                        pm.getApplicationInfo(savedApp.getPackageName(), 0);
                        installed = true;
                    } catch (PackageManager.NameNotFoundException ignored) {}

                    if (!installed) {
                        Drawable icon = savedApp.getIcon();
                        if (icon != null) {
                            icon = icon.mutate();
                            icon.setColorFilter(new ColorMatrixColorFilter(matrix));
                        }
                        newAppList.add(new DisplayedApp2(
                                savedApp.getAppName(),
                                savedApp.getPackageName(),
                                icon,
                                true
                        ));
                    }
                }

                // Do NOT rebuild savedApps here.
                // Keep the original savedApps unchanged.

            } catch (Exception e) {
                if (Thread.currentThread().isInterrupted()) return;
            }

            if (Thread.currentThread().isInterrupted()) return;

            runOnUiThread(() -> {
                if (!activityResumed || isFinishing() || isDestroyed()) return;
                if (currentTaskId != loadingTaskId) return;

                appList.clear();
                appList.addAll(newAppList);
                filterApps();
                sortApps();
                alertDialogDialogLoading.dismiss();
            });
        });
    }


    private void sortApps() {
        if (sortToggledFirst) {
            Collections.sort(finalAppList, new Comparator<DisplayedApp2>() {
                @Override
                public int compare(DisplayedApp2 app1, DisplayedApp2 app2) {
                    boolean isToggled1 = false;
                    for (SavedApp savedApp : savedApps) {
                        if (savedApp.getPackageName().equals(app1.getPackageName())) {
                            isToggled1 = true;
                            break;
                        }
                    }
                    boolean isToggled2 = false;
                    for (SavedApp savedApp : savedApps) {
                        if (savedApp.getPackageName().equals(app2.getPackageName())) {
                            isToggled2 = true;
                            break;
                        }
                    }
                    if (isToggled1 && !isToggled2) return -1;
                    if (!isToggled1 && isToggled2) return 1;
                    return app1.getAppName().compareToIgnoreCase(app2.getAppName());
                }
            });
        } else {
            Collections.sort(finalAppList, (app1, app2) -> app1.getAppName().compareToIgnoreCase(app2.getAppName()));
        }
        appAdapter.notifyDataSetChanged();
    }

    private void loadToggledApps() {
        groups = preferencesManager.getGroups();
        savedApps.clear();
        savedApps.addAll(groups.get(Shared.groupIndexToEdit).getAppsToBlockUpdates());
        if (appAdapter != null) {
            appAdapter.notifyDataSetChanged();
        }
    }

    private void saveToggledApps() {
        groups.get(Shared.groupIndexToEdit).setAppsToBlockUpdates(savedApps);
        preferencesManager.setGroups(groups);
    }

    @Override
    protected void onResume() {
        super.onResume();
        activityResumed = true;
        loadToggledApps();
        loadInstalledApps();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (loadingTask != null) {
            loadingTask.cancel(true);
            loadingTask = null;
        }

        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }

        if (alertDialogDialogLoading != null &&
                alertDialogDialogLoading.isShowing()) {
            alertDialogDialogLoading.dismiss();
        }
    }

    @Override
    protected void onStop() {
        super.onStop();

        activityResumed = false;

        // Invalidate any pending loading result.
        loadingTaskId++;

        // Cancel the loading task.
        if (loadingTask != null) {
            loadingTask.cancel(true);
            loadingTask = null;
        }

        // Dismiss the loading dialog.
        if (alertDialogDialogLoading != null &&
                alertDialogDialogLoading.isShowing()) {
            alertDialogDialogLoading.dismiss();
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_app_selection, menu);
        menu.findItem(R.id.actionShowSystemApps).setChecked(showSystemApps);
        menu.findItem(R.id.actionSortToggledFirst).setChecked(sortToggledFirst);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.actionShowSystemApps) {
            showSystemApps = !showSystemApps;
            item.setChecked(showSystemApps);
            loadInstalledApps();
            return true;
        } else if (id == R.id.actionSortToggledFirst) {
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
}
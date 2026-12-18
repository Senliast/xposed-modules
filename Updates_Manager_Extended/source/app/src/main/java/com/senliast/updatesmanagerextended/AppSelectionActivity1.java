package com.senliast.updatesmanagerextended;

import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.appcompat.widget.Toolbar;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.color.DynamicColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import me.zhanghai.android.fastscroll.FastScroller;
import me.zhanghai.android.fastscroll.FastScrollerBuilder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class AppSelectionActivity1 extends AppCompatActivity implements AppCountdownTimerHelper.OnTimerFinishListener {
    private RecyclerView recyclerView;
    private AppAdapter1 appAdapter1;
    private List<DisplayedApp1> appList;
    private List<DisplayedApp1> finalAppList;
    private Set<SavedApp> savedApps;
    private SearchView searchView;
    PreferencesManager preferencesManager = new PreferencesManager();
    private MaterialAlertDialogBuilder builder;
    private View viewDialogLoading;
    private AlertDialog alertDialogDialogLoading;
    private Toolbar toolbar;
    private List<Group> groups = new ArrayList<>();
    private FloatingActionButton fabEdit;
    private View viewDialogDisable;
    private AlertDialog alertDialogDialogDisable;
    private Button buttonDialogDisablePermanentlyButton;
    private Button buttonDialogDisable15Min;
    private Button buttonDialogDisable30Min;
    private Button buttonDialogDisable45Min;
    private Button buttonDialogDisable60Min;
    private Button buttonDialogDisableCancel;
    private TextView textViewDialogDisableTitle;
    private boolean dialogDisableAnyOptionSelected = false;
    private ColorMatrix matrix = new ColorMatrix();
    private ExecutorService executor;
    private Future<?> loadingTask;
    private int loadingTaskId = 0;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        DynamicColors.applyToActivityIfAvailable(this);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_app_selection_1);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.activityAppSelection1), (v, insets) -> {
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
        fabEdit = findViewById(R.id.fabEdit);
        FastScroller fastScroller = new FastScrollerBuilder(recyclerView)
                .setThumbDrawable(getDrawable(R.drawable.fastscroll_thumb))
                .setTrackDrawable(getDrawable(R.drawable.fastscroll_track))
                .setPadding(0, 0, 0, 0)
                .build();
        viewDialogLoading = getLayoutInflater().inflate(R.layout.dialog_loading, null);
        builder = new MaterialAlertDialogBuilder(this);
        builder.setView(viewDialogLoading);
        alertDialogDialogLoading = builder.create();
        searchView = findViewById(R.id.searchView);
        setupSearchView();
        appList = new ArrayList<>();
        finalAppList = new ArrayList<>();
        savedApps = new HashSet<>();
        groups = preferencesManager.getGroups();
        appAdapter1 = new AppAdapter1(finalAppList, new AppAdapter1.OnToggleListener() {
            @Override
            public void onToggle(int position, boolean desiredState, String packageName) {
                handleSwitchToggle(position, desiredState, packageName);
            }

        }, this);
        recyclerView.setAdapter(appAdapter1);
        recyclerView.setClipToPadding(false);

        toolbar.setNavigationOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        fabEdit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(AppSelectionActivity1.this, AppSelectionActivity2.class));
            }
        });

        fabEdit.post(() -> {
            CoordinatorLayout.LayoutParams fabLayoutParams = (CoordinatorLayout.LayoutParams) fabEdit.getLayoutParams();
            recyclerView.setPadding(0, 0, 0, (fabEdit.getHeight() + fabLayoutParams.topMargin + fabLayoutParams.bottomMargin));
            recyclerView.setClipToPadding(false);
        });
    }

    private void setupSearchView() {
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                filterApps();
                sortApps();
                appAdapter1.notifyDataSetChanged();
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                filterApps();
                sortApps();
                appAdapter1.notifyDataSetChanged();
                return true;
            }
        });

        searchView.setOnCloseListener(() -> {
            filterApps();
            sortApps();
            appAdapter1.notifyDataSetChanged();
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
            for (DisplayedApp1 app : appList) {
                if (app.getAppName().toLowerCase().contains(lowerQuery) ||
                        app.getPackageName().toLowerCase().contains(lowerQuery)) {
                    finalAppList.add(app);
                }
            }
        }
    }

    private void buildList() {
        alertDialogDialogLoading.show();
        alertDialogDialogLoading.setCancelable(false);
        alertDialogDialogLoading.setCanceledOnTouchOutside(false);
        alertDialogDialogLoading.setOnKeyListener((dialog, keyCode, event) -> true);

        final int currentTaskId = ++loadingTaskId;

        if (loadingTask != null && !loadingTask.isDone()) {
            loadingTask.cancel(true);
        }

        if (executor == null || executor.isShutdown()) {
            executor = Executors.newSingleThreadExecutor();
        }

        List<SavedApp> savedAppsSnapshot = new ArrayList<>(savedApps);

        loadingTask = executor.submit(() -> {
            List<DisplayedApp1> newAppList = new ArrayList<>();
            List<SavedApp> newSavedApps = new ArrayList<>();
            PackageManager pm = getPackageManager();

            for (SavedApp item : savedAppsSnapshot) {
                if (Thread.currentThread().isInterrupted()) {
                    return;
                }

                try {
                    Drawable icon = pm.getApplicationIcon(item.getPackageName());
                    String name = pm.getApplicationLabel(pm.getApplicationInfo(item.getPackageName(), PackageManager.GET_META_DATA)).toString();
                    newAppList.add(new DisplayedApp1(name, item.getPackageName(), icon, item.getStatus(), item.getStatusTime()));
                    newSavedApps.add(new SavedApp(name, item.getPackageName(), icon, item.getStatus(), item.getStatusTime(), groups.get(Shared.groupIndexToEdit).getId()));
                } catch (Exception e) {
                    if (Thread.currentThread().isInterrupted()) {
                        return;
                    }

                    Drawable icon = item.getIcon();
                    icon = icon.mutate();
                    icon.setColorFilter(new ColorMatrixColorFilter(matrix));

                    newAppList.add(new DisplayedApp1(item.getAppName(), item.getPackageName(), item.getIcon(), item.getStatus(), item.getStatusTime()));
                    newSavedApps.add(new SavedApp(item.getAppName(), item.getPackageName(), item.getIcon(), item.getStatus(), item.getStatusTime(), groups.get(Shared.groupIndexToEdit).getId()
                    ));
                }
            }

            if (Thread.currentThread().isInterrupted()) {
                return;
            }

            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }

                if (currentTaskId != loadingTaskId) {
                    return;
                }

                appList.clear();
                appList.addAll(newAppList);

                savedApps.clear();
                savedApps.addAll(newSavedApps);

                saveToggledApps();

                filterApps();
                sortApps();

                if (appAdapter1 != null) {
                    appAdapter1.notifyDataSetChanged();
                }

                alertDialogDialogLoading.dismiss();
            });
        });
    }

    private void sortApps() {
        Collections.sort(finalAppList, (app1, app2) -> app1.getAppName().compareToIgnoreCase(app2.getAppName()));
    }

    private void loadSavedApps() {
        groups.clear();
        savedApps.clear();

        groups.addAll(preferencesManager.getGroups());
        savedApps.addAll(groups.get(Shared.groupIndexToEdit).getAppsToBlockUpdates());

        buildList();
    }

    private void saveToggledApps() {
        groups.get(Shared.groupIndexToEdit).setAppsToBlockUpdates(savedApps);
        preferencesManager.setGroups(groups);
    }

    private void reloadSingleApp(String packageName) {
        for (SavedApp savedApp: savedApps) {
            if (savedApp.getPackageName().equals(packageName)) {
                for (DisplayedApp1 displayedApp1 : appList) {
                    if (displayedApp1.getPackageName().equals(packageName)) {
                        displayedApp1.setStatus(savedApp.getStatus(), savedApp.getStatusTime());
                    }
                }
                for (DisplayedApp1 displayedApp1 : finalAppList) {
                    if (displayedApp1.getPackageName().equals(packageName)) {
                        displayedApp1.setStatus(savedApp.getStatus(), savedApp.getStatusTime());
                    }
                }
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();

        // Adapter will loose connection to the list if it will be updated via "groups = new ArrayList<>()",
        // because a new list with a new reference will be created, but adapter will still has the old
        // list - even after "adapter.notifyDataSetChanged()". So its needed to keep the current list
        // at all cost. Therefore, the list will be cleared and filled again. Because, for the inventor of
        // adapter, it was of course not possible to make adapter refresh the reference automatically...
        loadSavedApps();
    }

    @Override
    protected void onDestroy() {
        if (loadingTask != null) {
            loadingTask.cancel(true);
            loadingTask = null;
        }

        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }

        if (alertDialogDialogLoading != null && alertDialogDialogLoading.isShowing()) {
            alertDialogDialogLoading.dismiss();
        }

        super.onDestroy();
    }

    @Override
    protected void onStop() {
        super.onStop();

        loadingTaskId++;

        if (loadingTask != null) {
            loadingTask.cancel(true);
            loadingTask = null;
        }

        if (alertDialogDialogLoading != null && alertDialogDialogLoading.isShowing()) {
            alertDialogDialogLoading.dismiss();
        }
    }

    private void handleSwitchToggle(int position, boolean desiredState, String packageName) {
        if (desiredState) {
            for (SavedApp savedApp: savedApps) {
                if (savedApp.getPackageName().equals(packageName)) {
                    savedApp.setStatus(Status.ENABLED_IMMEDIATELY);
                    saveToggledApps();
                    reloadSingleApp(packageName);
                    appAdapter1.notifyItemChanged(position);
                }
            }
        } else {
            dialogDisableAnyOptionSelected = false;
            viewDialogDisable = getLayoutInflater().inflate(R.layout.dialog_disable, null);
            builder = new MaterialAlertDialogBuilder(this);
            buttonDialogDisablePermanentlyButton = viewDialogDisable.findViewById(R.id.buttonPermanently);
            buttonDialogDisable15Min = viewDialogDisable.findViewById(R.id.button15Min);
            buttonDialogDisable30Min = viewDialogDisable.findViewById(R.id.button30Min);
            buttonDialogDisable45Min = viewDialogDisable.findViewById(R.id.button45Min);
            buttonDialogDisable60Min = viewDialogDisable.findViewById(R.id.button60Min);
            buttonDialogDisableCancel = viewDialogDisable.findViewById(R.id.buttonCancel);
            textViewDialogDisableTitle = viewDialogDisable.findViewById(R.id.textViewTitle);
            textViewDialogDisableTitle.setText(getString(R.string.disable_app));
            buttonDialogDisablePermanentlyButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    for (SavedApp savedApp: savedApps) {
                        if (savedApp.getPackageName().equals(packageName)) {
                            savedApp.setStatus(Status.DISABLED);
                            saveToggledApps();
                        }
                    }
                    dialogDisableAnyOptionSelected = true;
                    alertDialogDialogDisable.dismiss();
                }
            });
            buttonDialogDisable15Min.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    for (SavedApp savedApp: savedApps) {
                        if (savedApp.getPackageName().equals(packageName)) {
                            savedApp.setStatus(Status.ENABLED_SINCE, System.currentTimeMillis() + (15 * 60 * 1000));
                            saveToggledApps();
                        }
                    }
                    dialogDisableAnyOptionSelected = true;
                    alertDialogDialogDisable.dismiss();
                }
            });
            buttonDialogDisable30Min.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    for (SavedApp savedApp: savedApps) {
                        if (savedApp.getPackageName().equals(packageName)) {
                            savedApp.setStatus(Status.ENABLED_SINCE, System.currentTimeMillis() + (30 * 60 * 1000));
                            saveToggledApps();
                        }
                    }
                    dialogDisableAnyOptionSelected = true;
                    alertDialogDialogDisable.dismiss();
                }
            });
            buttonDialogDisable45Min.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    for (SavedApp savedApp: savedApps) {
                        if (savedApp.getPackageName().equals(packageName)) {
                            savedApp.setStatus(Status.ENABLED_SINCE, System.currentTimeMillis() + (45 * 60 * 1000));
                            saveToggledApps();
                        }
                    }
                    dialogDisableAnyOptionSelected = true;
                    alertDialogDialogDisable.dismiss();
                }
            });
            buttonDialogDisable60Min.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    for (SavedApp savedApp: savedApps) {
                        if (savedApp.getPackageName().equals(packageName)) {
                            savedApp.setStatus(Status.ENABLED_SINCE, System.currentTimeMillis() + (60 * 60 * 1000));
                            saveToggledApps();
                        }
                    }
                    dialogDisableAnyOptionSelected = true;
                    alertDialogDialogDisable.dismiss();
                }
            });
            buttonDialogDisableCancel.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    alertDialogDialogDisable.dismiss();
                }
            });
            builder.setView(viewDialogDisable);
            alertDialogDialogDisable = builder.create();
            alertDialogDialogDisable.setCancelable(true);

            // Revert switch as well if dialog has been dismissed not by "Cancel" button, but, for example, by clicking outside.
            alertDialogDialogDisable.setOnDismissListener(new DialogInterface.OnDismissListener() {
                @Override
                public void onDismiss(DialogInterface dialog) {
                    int currentPosition = findDisplayedPosition(packageName);

                    if (!dialogDisableAnyOptionSelected) {
                        if (currentPosition != RecyclerView.NO_POSITION) {
                            appAdapter1.revertSwitch(currentPosition);
                        }
                    } else {
                        reloadSingleApp(packageName);

                        if (currentPosition != RecyclerView.NO_POSITION) {
                            appAdapter1.notifyItemChanged(currentPosition);
                        }
                    }
                }
            });
            alertDialogDialogDisable.show();
        }
    }

    @Override
    public void onTimerFinished(String packageName) {
        if (isFinishing() || isDestroyed() || appAdapter1 == null) {
            return;
        }

        int currentPosition = findDisplayedPosition(packageName);
        if (currentPosition != RecyclerView.NO_POSITION) {
            appAdapter1.notifyItemChanged(currentPosition);
        }
    }

    private int findDisplayedPosition(String packageName) {
        for (int i = 0; i < finalAppList.size(); i++) {
            if (finalAppList.get(i).getPackageName().equals(packageName)) {
                return i;
            }
        }
        return RecyclerView.NO_POSITION;
    }
}

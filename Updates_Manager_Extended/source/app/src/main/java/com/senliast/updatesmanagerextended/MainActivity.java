package com.senliast.updatesmanagerextended;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.content.pm.PackageInfo;
import android.os.SystemClock;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.TextView;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.color.DynamicColors;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;

import com.senliast.UmeApplication;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.view.ContextThemeWrapper;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

public class MainActivity extends AppCompatActivity {
    private MaterialCardView mcvStatus;
    private ImageView imageViewStatusIcon;
    private TextView textViewStatus;
    private MaterialCardView mcvEnableModule;
    private MaterialSwitch switchModuleEnabled;
    private MaterialCardView cardSelectGroups;
    private MaterialCardView mcvImport;
    private MaterialCardView mcvExport;
    private MaterialCardView mcvAbout;
    private PreferencesManager preferencesManager = new PreferencesManager();
    private PreferencesBackupManager preferencesBackupManager = new PreferencesBackupManager(this);
    private MaterialAlertDialogBuilder builder;
    private boolean switchModuleEnabledSwitchedListenerEnabled = true;
    private AlertDialog alertDialogDialogDisable;
    private View viewDialogDisable;
    private Button buttonDialogDisablePermanentlyButton;
    private Button buttonDialogDisable15Min;
    private Button buttonDialogDisable30Min;
    private Button buttonDialogDisable45Min;
    private Button buttonDialogDisable60Min;
    private Button buttonDialogDisableCancel;
    private TextView textViewDialogDisableTitle;
    private long lastUpdateTime;
    private boolean waitingForReboot;
    private View viewDialogWelcome;
    private AlertDialog alertDialogDialogWelcome;
    private Button buttonDialogWelcomeOkButton;
    private View viewDialogPreferencesImportResult;
    private AlertDialog alertDialogDialogPreferencesImportResult;
    private TextView textViewDialogPreferencesImportResultTitle;
    private TextView textViewDialogPreferencesImportResultMessage;
    private Button buttonDialogPreferencesImportResultOkButton;
    private View viewDialogPreferencesExportResult;
    private AlertDialog alertDialogDialogPreferencesExportResult;
    private TextView textViewDialogPreferencesExportResultTitle;
    private TextView textViewDialogPreferencesExportResultMessage;
    private Button buttonDialogPreferencesExportResultOkButton;
    private View viewDialogPreferencesWillBeErased;
    private AlertDialog alertDialogDialogPreferencesWillBeErased;
    private Button buttonDialogPreferencesWillBeErasedOkButton;
    private Button buttonDialogPreferencesWillBeErasedCancelButton;
    private CountdownTimerHelper timerHelper;
    private boolean dialogDisableAnyOptionSelected = false;
    Context contextTheme = new ContextThemeWrapper(UmeApplication.getAppContext(), R.style.Theme_MyApp);
    private final int GREEN = getSemanticColor(contextTheme, Color.rgb(76, 175, 80));
    private final int YELLOW = getSemanticColor(contextTheme, Color.rgb(255, 193, 7));
    private final int RED = getSemanticColor(contextTheme, Color.rgb(244, 67, 54));

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        DynamicColors.applyToActivityIfAvailable(this);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.activityMain), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);

        WindowInsetsControllerCompat controller = new WindowInsetsControllerCompat(getWindow(), getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(!Utils.isDarkModeActive());
        controller.setAppearanceLightNavigationBars(!Utils.isDarkModeActive());

        mcvStatus = findViewById(R.id.cardStatus);
        imageViewStatusIcon = findViewById(R.id.imageStatusIcon);
        textViewStatus = findViewById(R.id.textStatus);

        mcvEnableModule = findViewById(R.id.cardEnableModule);
        switchModuleEnabled = findViewById(R.id.switchEnableModule);

        cardSelectGroups = findViewById(R.id.cardSelectGroups);
        mcvImport = findViewById(R.id.cardImport);
        mcvExport = findViewById(R.id.cardExport);
        mcvAbout = findViewById(R.id.cardAbout);

        switchModuleEnabled.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (!switchModuleEnabledSwitchedListenerEnabled) return;

                if (isChecked) {
                    preferencesManager.setModuleStatus(Status.ENABLED_IMMEDIATELY);
                    timerHelper.stop();
                    updateGui();
                } else {
                    dialogDisableAnyOptionSelected = false;
                    viewDialogDisable = getLayoutInflater().inflate(R.layout.dialog_disable, null);
                    builder = new MaterialAlertDialogBuilder(MainActivity.this);

                    buttonDialogDisablePermanentlyButton = viewDialogDisable.findViewById(R.id.buttonPermanently);
                    buttonDialogDisable15Min = viewDialogDisable.findViewById(R.id.button15Min);
                    buttonDialogDisable30Min = viewDialogDisable.findViewById(R.id.button30Min);
                    buttonDialogDisable45Min = viewDialogDisable.findViewById(R.id.button45Min);
                    buttonDialogDisable60Min = viewDialogDisable.findViewById(R.id.button60Min);
                    buttonDialogDisableCancel = viewDialogDisable.findViewById(R.id.buttonCancel);
                    textViewDialogDisableTitle = viewDialogDisable.findViewById(R.id.textViewTitle);
                    textViewDialogDisableTitle.setText(getString(R.string.disable_module));

                    buttonDialogDisablePermanentlyButton.setOnClickListener(v -> {
                        preferencesManager.setModuleStatus(Status.DISABLED);
                        alertDialogDialogDisable.dismiss();
                        updateGui();
                        dialogDisableAnyOptionSelected = true;
                    });

                    buttonDialogDisable15Min.setOnClickListener(v -> {
                        preferencesManager.setModuleStatus(Status.ENABLED_SINCE, System.currentTimeMillis() + (15 * 60* 1000));
                        alertDialogDialogDisable.dismiss();
                        updateGui();
                        dialogDisableAnyOptionSelected = true;
                    });

                    buttonDialogDisable30Min.setOnClickListener(v -> {
                        preferencesManager.setModuleStatus(Status.ENABLED_SINCE, System.currentTimeMillis() + (30 * 60 * 1000));
                        alertDialogDialogDisable.dismiss();
                        updateGui();
                        dialogDisableAnyOptionSelected = true;
                    });

                    buttonDialogDisable45Min.setOnClickListener(v -> {
                        preferencesManager.setModuleStatus(Status.ENABLED_SINCE, System.currentTimeMillis() + (45 * 60 * 1000));
                        alertDialogDialogDisable.dismiss();
                        updateGui();
                        dialogDisableAnyOptionSelected = true;
                    });

                    buttonDialogDisable60Min.setOnClickListener(v -> {
                        preferencesManager.setModuleStatus(Status.ENABLED_SINCE, System.currentTimeMillis() + (60 * 60 * 1000));
                        alertDialogDialogDisable.dismiss();
                        updateGui();
                        dialogDisableAnyOptionSelected = true;
                    });

                    buttonDialogDisableCancel.setOnClickListener(v -> {
                        switchModuleEnabledSwitchedListenerEnabled = false;
                        switchModuleEnabled.setChecked(true);
                        switchModuleEnabledSwitchedListenerEnabled = true;
                        alertDialogDialogDisable.dismiss();
                        dialogDisableAnyOptionSelected = true;
                    });

                    builder.setView(viewDialogDisable);
                    alertDialogDialogDisable = builder.create();
                    alertDialogDialogDisable.setCancelable(true);
                    alertDialogDialogDisable.setOnDismissListener(dialog -> {
                        if (!dialogDisableAnyOptionSelected) {
                            switchModuleEnabledSwitchedListenerEnabled = false;
                            switchModuleEnabled.setChecked(true);
                            switchModuleEnabledSwitchedListenerEnabled = true;
                        }
                    });
                    alertDialogDialogDisable.show();
                }
            }
        });

        mcvEnableModule.setOnClickListener(v -> {
            switchModuleEnabled.setChecked(!switchModuleEnabled.isChecked());
        });

        cardSelectGroups.setOnClickListener(v -> {
            startActivity(new Intent(MainActivity.this, GroupSelectionActivity.class));
        });

        mcvImport.setOnClickListener(v -> showPreferencesWillBeErasedDialog());

        mcvExport.setOnClickListener(v -> preferencesBackupManager.exportSettingsToFile());

        mcvAbout.setOnClickListener(v -> {
            startActivity(new Intent(MainActivity.this, AboutActivity.class));
        });

        try {
            PackageInfo packageInfo = getPackageManager().getPackageInfo(getPackageName(), 0);
            lastUpdateTime = packageInfo.lastUpdateTime;
            waitingForReboot = ((System.currentTimeMillis() - SystemClock.uptimeMillis()) < lastUpdateTime);
        } catch (Exception e) {
            waitingForReboot = false;
        }

        timerHelper = new CountdownTimerHelper();
    }

    private synchronized void updateGui() {
        switchModuleEnabledSwitchedListenerEnabled = false;

        if (preferencesManager.testPreferences()) {
            createPreferences();

            if (waitingForReboot) {
                Integer xposedPartVersionCode = XposedData.getIntValueFromXposed(XposedData.TRANSACTION_CODE_XPOSED_PART_VERSION_CODE);
                if (xposedPartVersionCode == null) {
                    setStatus(R.string.app_status_waiting_for_reboot_old, YELLOW, R.drawable.yellow_exclamation_mark_icon);
                    switchModuleEnabled.setChecked(false);
                    setControlsEnabled(false);
                } else {
                    if (preferencesManager.getModuleStatus().equals(Status.ENABLED_IMMEDIATELY)
                            || (preferencesManager.getModuleStatus().equals(Status.ENABLED_SINCE)
                            && System.currentTimeMillis() >= preferencesManager.getModuleStatusTime())) {
                        switchModuleEnabled.setChecked(true);
                    } else {
                        switchModuleEnabled.setChecked(false);
                    }
                    setStatus(R.string.app_status_waiting_for_reboot_new, YELLOW, R.drawable.yellow_exclamation_mark_icon);
                    setControlsEnabled(false);
                }
            } else {
                if (preferencesManager.getModuleStatus().equals(Status.ENABLED_IMMEDIATELY)
                        || (preferencesManager.getModuleStatus().equals(Status.ENABLED_SINCE)
                        && System.currentTimeMillis() >= preferencesManager.getModuleStatusTime())) {
                    setStatus(R.string.app_status_loaded_setup_complete_enabled, GREEN, R.drawable.green_check_icon);
                    switchModuleEnabled.setChecked(true);
                    timerHelper.stop();
                } else if (preferencesManager.getModuleStatus().equals(Status.ENABLED_SINCE) && System.currentTimeMillis() < preferencesManager.getModuleStatusTime()) {
                    setStatus(R.string.app_status_paused, YELLOW, R.drawable.yellow_exclamation_mark_icon);
                    switchModuleEnabled.setChecked(false);
                    bindTimer();
                } else {
                    setStatus(R.string.app_status_loaded_setup_complete_disabled, YELLOW, R.drawable.yellow_exclamation_mark_icon);
                    switchModuleEnabled.setChecked(false);
                }

                setControlsEnabled(true);
            }

            if (!preferencesManager.getWelcomeMessageShown()) {
                preferencesManager.setWelcomeMessageShown();
                showWelcomeDialog();
            }
        } else {
            setStatus(R.string.app_status_not_loaded, RED, R.drawable.red_cross_icon);
            switchModuleEnabled.setChecked(false);
            setControlsEnabled(false);
        }

        switchModuleEnabledSwitchedListenerEnabled = true;
    }

    public static int getSemanticColor(Context context, int color) {
        return MaterialColors.harmonizeWithPrimary(context, color);
    }

    private void setStatus(int textRes, int color, int iconRes) {
        textViewStatus.setText(textRes);
        mcvStatus.setCardBackgroundColor(color);
        imageViewStatusIcon.setImageResource(iconRes);
        textViewStatus.setTextColor(Color.WHITE);
    }

    private void setControlsEnabled(boolean isEnabled) {
        switchModuleEnabled.setEnabled(isEnabled);
        mcvEnableModule.setEnabled(isEnabled);
        mcvEnableModule.setClickable(isEnabled);
        cardSelectGroups.setEnabled(isEnabled);
        cardSelectGroups.setClickable(isEnabled);
        mcvImport.setEnabled(isEnabled);
        mcvImport.setClickable(isEnabled);
        mcvExport.setEnabled(isEnabled);
        mcvExport.setClickable(isEnabled);

        float alpha = isEnabled ? 1.0f : 0.5f;
        mcvEnableModule.setAlpha(alpha);
        cardSelectGroups.setAlpha(alpha);
        mcvImport.setAlpha(alpha);
        mcvExport.setAlpha(alpha);
    }

    private void bindTimer() {
        timerHelper.stop();

        long endTime = preferencesManager.getModuleStatusTime();

        timerHelper.startCountdown(endTime,
                timeLeft -> textViewStatus.setText(UmeApplication.getAppContext().getString(R.string.app_status_paused) + timeLeft),
                () -> {
                    updateGui();
                });
    }

    private void createPreferences() {
        if (!preferencesManager.getPreferencesCreated()) {
            preferencesManager.setPreferencesCreated();
            preferencesManager.setModuleStatus(Status.ENABLED_IMMEDIATELY);
            preferencesManager.setAppVersionCode(Constants.APP_VERSION_CODE);
        }
    }

    private void showWelcomeDialog() {
        viewDialogWelcome = getLayoutInflater().inflate(R.layout.dialog_welcome, null);
        builder = new MaterialAlertDialogBuilder(this);
        buttonDialogWelcomeOkButton = viewDialogWelcome.findViewById(R.id.buttonOk);
        buttonDialogWelcomeOkButton.setOnClickListener(v -> alertDialogDialogWelcome.dismiss());
        builder.setView(viewDialogWelcome);
        alertDialogDialogWelcome = builder.create();
        alertDialogDialogWelcome.setCancelable(true);
        alertDialogDialogWelcome.show();
    }

    private void showPreferencesImportResultDialog(String title, String message) {
        if (isFinishing() || isDestroyed()) return;
        viewDialogPreferencesImportResult = getLayoutInflater().inflate(R.layout.dialog_preferences_import_result, null);
        builder = new MaterialAlertDialogBuilder(this);
        textViewDialogPreferencesImportResultTitle = viewDialogPreferencesImportResult.findViewById(R.id.textViewTitle);
        textViewDialogPreferencesImportResultMessage = viewDialogPreferencesImportResult.findViewById(R.id.textViewMessage);
        buttonDialogPreferencesImportResultOkButton = viewDialogPreferencesImportResult.findViewById(R.id.buttonOk);
        buttonDialogPreferencesImportResultOkButton.setOnClickListener(v -> {
            alertDialogDialogPreferencesImportResult.dismiss();
        });
        builder.setView(viewDialogPreferencesImportResult);
        alertDialogDialogPreferencesImportResult = builder.create();
        textViewDialogPreferencesImportResultTitle.setText(title);
        textViewDialogPreferencesImportResultMessage.setText(message);
        alertDialogDialogPreferencesImportResult.setCancelable(true);
        alertDialogDialogPreferencesImportResult.show();
    }

    private void showPreferencesExportResultDialog(String title, String message) {
        if (isFinishing() || isDestroyed()) return;
        viewDialogPreferencesExportResult = getLayoutInflater().inflate(R.layout.dialog_preferences_export_result, null);
        builder = new MaterialAlertDialogBuilder(this);
        textViewDialogPreferencesExportResultTitle = viewDialogPreferencesExportResult.findViewById(R.id.textViewTitle);
        textViewDialogPreferencesExportResultMessage = viewDialogPreferencesExportResult.findViewById(R.id.textViewMessage);
        buttonDialogPreferencesExportResultOkButton = viewDialogPreferencesExportResult.findViewById(R.id.buttonOk);
        buttonDialogPreferencesExportResultOkButton.setOnClickListener(v -> {
            alertDialogDialogPreferencesExportResult.dismiss();
        });
        builder.setView(viewDialogPreferencesExportResult);
        alertDialogDialogPreferencesExportResult = builder.create();
        textViewDialogPreferencesExportResultTitle.setText(title);
        textViewDialogPreferencesExportResultMessage.setText(message);
        alertDialogDialogPreferencesExportResult.setCancelable(true);
        alertDialogDialogPreferencesExportResult.show();
    }

    private void showPreferencesWillBeErasedDialog() {
        viewDialogPreferencesWillBeErased = getLayoutInflater().inflate(R.layout.dialog_preferences_will_be_erased, null);
        builder = new MaterialAlertDialogBuilder(this);
        buttonDialogPreferencesWillBeErasedOkButton = viewDialogPreferencesWillBeErased.findViewById(R.id.buttonOk);
        buttonDialogPreferencesWillBeErasedOkButton.setOnClickListener(v -> {
            alertDialogDialogPreferencesWillBeErased.dismiss();
            preferencesBackupManager.importSettingsFromFile();
        });
        buttonDialogPreferencesWillBeErasedCancelButton = viewDialogPreferencesWillBeErased.findViewById(R.id.buttonCancel);
        buttonDialogPreferencesWillBeErasedCancelButton.setOnClickListener(v -> alertDialogDialogPreferencesWillBeErased.dismiss());
        builder.setView(viewDialogPreferencesWillBeErased);
        alertDialogDialogPreferencesWillBeErased = builder.create();
        alertDialogDialogPreferencesWillBeErased.setCancelable(true);
        alertDialogDialogPreferencesWillBeErased.show();
    }

    @Override
    protected void onResume() {
        super.onResume();

        updateGui();

        if (Shared.preferencesImportExportResult.equals(Constants.PREFERENCES_EXPORTED)) {
            showPreferencesExportResultDialog(getText(R.string.preferences_successfully_exported).toString(), Shared.preferencesImportExportMessage);
        }

        if (Shared.preferencesImportExportResult.equals(Constants.PREFERENCES_EXPORT_FAILED)) {
            showPreferencesExportResultDialog(getText(R.string.error_exporting_preferences).toString(), Shared.preferencesImportExportMessage);
        }

        if (Shared.preferencesImportExportResult.equals(Constants.PREFERENCES_IMPORTED)) {
            showPreferencesImportResultDialog(getText(R.string.preferences_successfully_imported).toString(), Shared.preferencesImportExportMessage);
        }

        if (Shared.preferencesImportExportResult.equals(Constants.PREFERENCES_IMPORT_FAILED)) {
            showPreferencesImportResultDialog(getText(R.string.error_importing_preferences).toString(), Shared.preferencesImportExportMessage);
        }

        Shared.preferencesImportExportResult = "";
        Shared.preferencesImportExportMessage = "";
    }
}
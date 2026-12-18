package com.senliast.updatesmanagerextended;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.TextView;

import com.google.android.material.color.DynamicColors;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

public class PreferencesAreInWorkActivity extends AppCompatActivity {
    private final IntentFilter mFilter = new IntentFilter(Constants.BROADCAST_NAME);
    private TextView textView;
    private BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String type = intent.getStringExtra(Constants.KEY_TYPE);
            String event = intent.getStringExtra(Constants.KEY_EVENT);

            if (type.equals(Constants.TYPE_EVENT) && (event.equals(Constants.EVENT_PREFERENCES_STATE_CHANGED))) {
                update();
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        DynamicColors.applyToActivityIfAvailable(this);
        setContentView(R.layout.activity_preferences_are_in_work);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.activityPreferencesAreInWork), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);

        WindowInsetsControllerCompat controller = new WindowInsetsControllerCompat(getWindow(), getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(!Utils.isDarkModeActive());
        controller.setAppearanceLightNavigationBars(!Utils.isDarkModeActive());

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {

            }
        });

        textView = findViewById(R.id.textViewPleaseWait);
    }

    @Override
    protected void onDestroy() {
        LocalBroadcastManager.getInstance(this).unregisterReceiver(receiver);
        super.onDestroy();
    }

    @Override
    protected void onResume() {
        super.onResume();
        LocalBroadcastManager.getInstance(this).registerReceiver(receiver, mFilter);
        update();
    }

    private synchronized void update() {
        if (Shared.preferencesState.equals(Constants.PREFERENCES_READY)) {
            finish();
        }

        if (Shared.preferencesState.equals(Constants.UPGRADING_PREFERENCES)) {
            textView.setText(getText(R.string.upgrading_preferences_please_wait));
        }

        if (Shared.preferencesState.equals(Constants.EXPORTING_PREFERENCES)) {
            textView.setText(getText(R.string.exporting_preferences_please_wait));
        }

        if (Shared.preferencesState.equals(Constants.IMPORTING_PREFERENCES)) {
            textView.setText(getText(R.string.importing_preferences_please_wait));
        }
    }
}

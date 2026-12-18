package com.senliast.updatesmanagerextended;

import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.TextView;
import android.widget.VideoView;

import com.google.android.material.color.DynamicColors;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

public class SplashActivity extends AppCompatActivity {
    PreferencesManager preferencesManager = new PreferencesManager();
    String videoPath;
    VideoView videoView;
    Uri uri;
    TextView textView;
    Animation fadeIn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        DynamicColors.applyToActivityIfAvailable(this);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_splash);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.activitySplash), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());

            v.setPadding(
                    systemBars.left,
                    systemBars.top,
                    systemBars.right,
                    systemBars.bottom
            );

            return insets;
        });
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        WindowInsetsControllerCompat controller = new WindowInsetsControllerCompat(getWindow(), getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(!Utils.isDarkModeActive());
        controller.setAppearanceLightNavigationBars(!Utils.isDarkModeActive());

        videoPath = "";
        videoView = findViewById(R.id.videoView);
        if (Utils.isDarkModeActive()) {
            videoPath = "android.resource://" + getPackageName() + "/" + R.raw.start_animation_dark;
        } else {
            videoPath = "android.resource://" + getPackageName() + "/" + R.raw.start_animation_light;
        }
        uri = Uri.parse(videoPath);
        videoView.setVideoURI(uri);
        textView = findViewById(R.id.textAppTitle);
        fadeIn = AnimationUtils.loadAnimation(this, R.anim.fade_in);
    }

    @Override
    protected void onResume(){
        super.onResume();

        if (preferencesManager.testPreferences()) {
            if (!Shared.preferencesState.equals(Constants.PREFERENCES_READY)) {
                startActivity(new Intent(SplashActivity.this, PreferencesAreInWorkActivity.class));
            } else {
                if (preferencesManager.isPreferencesUpgradeNeeded()) {
                    Shared.preferencesState = Constants.UPGRADING_PREFERENCES;
                    preferencesManager.sendBroadcastPreferencesStateChanged();
                    startActivity(new Intent(SplashActivity.this, PreferencesAreInWorkActivity.class));
                    new Thread(() -> {
                        preferencesManager.upgradePreferencesDatabase();
                    }).start();
                } else {
                    if (!preferencesManager.getPreferencesCreated()) {
                        videoView.setOnCompletionListener(mp -> {
                            new Handler().postDelayed(new Runnable() {
                                @Override
                                public void run() {
                                    startActivity(new Intent(SplashActivity.this, MainActivity.class));
                                    finish();
                                }
                            }, 0);
                        });
                        videoView.start();
                        new Handler().postDelayed(new Runnable() {
                            @Override
                            public void run() {
                                textView.setAlpha(1);
                                textView.startAnimation(fadeIn);
                            }
                        }, 1000);
                    } else {
                        startActivity(new Intent(SplashActivity.this, MainActivity.class));
                        finish();
                    }

                }
            }
        } else {
            videoView.setOnCompletionListener(mp -> {
                new Handler().postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        startActivity(new Intent(SplashActivity.this, MainActivity.class));
                        finish();
                    }
                }, 0);
            });
            videoView.start();
            new Handler().postDelayed(new Runnable() {
                @Override
                public void run() {
                    textView.setAlpha(1);
                    textView.startAnimation(fadeIn);
                }
            }, 1000);
        }
    }
}

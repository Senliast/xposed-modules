package com.senliast.updatesmanagerextended;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.List;

public class AppAdapter1 extends RecyclerView.Adapter<AppAdapter1.AppViewHolder> {
    private List<DisplayedApp1> appList;
    private OnToggleListener toggleListener;
    private PreferencesManager preferencesManager = new PreferencesManager();
    private List<Group> groups;
    private final AppCountdownTimerHelper.OnTimerFinishListener finishListener;

    public interface OnToggleListener {
        void onToggle(int position, boolean isChecked, String packageName);
    }

    public AppAdapter1(List<DisplayedApp1> appList, OnToggleListener toggleListener, AppCountdownTimerHelper.OnTimerFinishListener finishListener) {
        this.groups = preferencesManager.getGroups();
        this.appList = appList;
        this.toggleListener = toggleListener;
        this.finishListener = finishListener;
    }

    @NonNull
    @Override
    public AppViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_app_1, parent, false);
        return new AppViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AppViewHolder holder, int position) {
        DisplayedApp1 app = appList.get(position);
        holder.appName.setText(app.getAppName());
        holder.packageName.setText(app.getPackageName());
        holder.appIcon.setImageDrawable(app.getAppIcon());

        holder.timerHelper.stop();
        holder.timerText.setVisibility(View.GONE);
        holder.timerDivider.setVisibility(View.GONE);

        holder.toggleSwitch.setEnabled(true);
        holder.toggleSwitch.setOnCheckedChangeListener(null);
        holder.itemView.setOnClickListener(null);
        holder.itemView.setClickable(true);

        if (preferencesManager.getModuleStatus().equals(Status.ENABLED_IMMEDIATELY)  || (preferencesManager.getModuleStatus().equals(Status.ENABLED_SINCE) && System.currentTimeMillis() >= preferencesManager.getModuleStatusTime())) {
            if (groups.get(Shared.groupIndexToEdit).getStatus().equals(Status.ENABLED_IMMEDIATELY) || (groups.get(Shared.groupIndexToEdit).getStatus().equals(Status.ENABLED_SINCE) && System.currentTimeMillis() >= groups.get(Shared.groupIndexToEdit).getStatusTime())) {
                if (app.getStatus().equals(Status.ENABLED_IMMEDIATELY) || (app.getStatus().equals(Status.ENABLED_SINCE) && System.currentTimeMillis() >= app.getStatusTime())) {
                    holder.toggleSwitch.setChecked(true);
                    holder.timerHelper.stop();
                    holder.timerText.setVisibility(View.GONE);
                    holder.timerDivider.setVisibility(View.GONE);
                } else if (app.getStatus().equals(Status.ENABLED_SINCE) && System.currentTimeMillis() < app.getStatusTime()) {
                    holder.toggleSwitch.setChecked(false);
                    holder.timerText.setVisibility(View.VISIBLE);
                    holder.timerDivider.setVisibility(View.VISIBLE);
                    holder.timerHelper.stop();
                    long endTime = app.getStatusTime();
                    holder.timerHelper.startCountdown(
                            endTime,
                            timeLeft -> holder.timerText.setText(timeLeft),
                            pos -> {
                                finishListener.onTimerFinished(app.getPackageName());
                            },
                            position
                    );
                } else {
                    holder.toggleSwitch.setChecked(false);
                    holder.timerText.setVisibility(View.GONE);
                    holder.timerDivider.setVisibility(View.GONE);
                }

                holder.toggleSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
                    int currentPosition = holder.getBindingAdapterPosition();
                    if (currentPosition == RecyclerView.NO_POSITION) {
                        return;
                    }
                    DisplayedApp1 currentApp = appList.get(currentPosition);
                    toggleListener.onToggle(currentPosition, isChecked, currentApp.getPackageName());
                });

                holder.itemView.setOnClickListener(v -> {
                    if (holder.toggleSwitch.isEnabled()) {
                        holder.toggleSwitch.performClick();
                    }
                });

            } else {
                holder.toggleSwitch.setChecked(false);
                holder.toggleSwitch.setEnabled(false);
                holder.itemView.setClickable(false);
            }
        } else {
            holder.toggleSwitch.setChecked(false);
            holder.toggleSwitch.setEnabled(false);
            holder.itemView.setClickable(false);
        }
    }

    @Override
    public int getItemCount() {
        return appList.size();
    }

    static class AppViewHolder extends RecyclerView.ViewHolder {
        ImageView appIcon;
        TextView appName;
        TextView packageName;
        TextView timerText;
        MaterialSwitch toggleSwitch;
        CountdownTimerHelper timerHelper = new CountdownTimerHelper();
        View timerDivider;

        public AppViewHolder(@NonNull View itemView) {
            super(itemView);
            appIcon = itemView.findViewById(R.id.imageViewAppIcon);
            appName = itemView.findViewById(R.id.textViewAppName);
            packageName = itemView.findViewById(R.id.textViewPackageName);
            toggleSwitch = itemView.findViewById(R.id.toggleSwitch);
            timerText = itemView.findViewById(R.id.timerText);
            timerDivider = itemView.findViewById(R.id.timerDivider);
        }
    }

    public void revertSwitch(int position) {
        notifyItemChanged(position);
    }

    @Override
    public void onViewRecycled(@NonNull AppAdapter1.AppViewHolder holder) {
        super.onViewRecycled(holder);
        holder.timerHelper.stop();
    }
}

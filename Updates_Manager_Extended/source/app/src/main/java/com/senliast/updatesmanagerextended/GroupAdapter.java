package com.senliast.updatesmanagerextended;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.materialswitch.MaterialSwitch;
import com.senliast.UmeApplication;

import java.util.List;

public class GroupAdapter extends RecyclerView.Adapter<GroupAdapter.ViewHolder> {
    private final List<Group> groups;
    private final GroupActionListener listener;
    private final Context context;
    private final CountdownTimerHelper.OnTimerFinishListener finishListener;
    private PreferencesManager preferencesManager = new PreferencesManager();

    public GroupAdapter(List<Group> groups, GroupActionListener listener, Context context, CountdownTimerHelper.OnTimerFinishListener finishListener) {
        this.groups = groups;
        this.listener = listener;
        this.context = context;
        this.finishListener = finishListener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_group, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Group group = groups.get(position);

        holder.textViewName.setText(group.getName());
        holder.textViewName.setSelected(true);

        holder.buttonSelectInstallationSources.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
                listener.onButtonSelectInstallationSourceClicked(pos);
            }
        });

        holder.buttonSelectBlacklistedApps.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
                listener.onButtonSelectBlacklistedAppsClicked(pos);
            }
        });

        holder.switchToggle.setOnCheckedChangeListener(null);
        holder.cardSwitch.setOnClickListener(null);
        holder.cardSwitch.setClickable(false);
        holder.cardSwitch.setFocusable(false);
        holder.switchToggle.setEnabled(true);
        holder.timerHelper.stop();

        if (preferencesManager.getModuleStatus().equals(Status.ENABLED_IMMEDIATELY)  || (preferencesManager.getModuleStatus().equals(Status.ENABLED_SINCE) && System.currentTimeMillis() >= preferencesManager.getModuleStatusTime())) {
            if (groups.get(position).getStatus().equals(Status.ENABLED_IMMEDIATELY) || (groups.get(position).getStatus().equals(Status.ENABLED_SINCE) && System.currentTimeMillis() >= groups.get(position).getStatusTime())) {
                holder.switchToggle.setChecked(true);
                holder.textViewStatus.setText(UmeApplication.getAppContext().getText(R.string.group_status_enabled));
            } else {
                if (groups.get(position).getStatus().equals(Status.DISABLED)) {
                    holder.switchToggle.setChecked(false);
                    holder.textViewStatus.setText(UmeApplication.getAppContext().getText(R.string.group_status_disabled));
                } else {
                    long endTime = group.getStatusTime();
                    holder.timerHelper.startCountdown(
                            endTime,
                            timeLeft -> holder.textViewStatus.setText(UmeApplication.getAppContext().getString(R.string.group_status_paused) + timeLeft),
                            pos -> finishListener.onTimerFinished(holder.getBindingAdapterPosition()),
                            position
                    );
                }
            }

            holder.switchToggle.setOnCheckedChangeListener((buttonView, isChecked) -> {
                int pos = holder.getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION && listener != null) {
                    listener.onSwitchToggled(pos, isChecked, groups.get(pos));
                }
            });

            holder.cardSwitch.setOnClickListener(v ->
                    holder.switchToggle.setChecked(!holder.switchToggle.isChecked())
            );

            holder.cardSwitch.setFocusable(true);
            holder.cardSwitch.setEnabled(true);
        } else {
            holder.switchToggle.setChecked(false);
            holder.switchToggle.setEnabled(false);
            holder.textViewStatus.setText(UmeApplication.getAppContext().getText(R.string.app_status_disabled_for_groups));
            holder.cardSwitch.setOnClickListener(null);
            holder.cardSwitch.setClickable(false);
            holder.cardSwitch.setFocusable(false);
        }

        holder.buttonRename.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
                listener.onRename(pos);
            }
        });

        holder.buttonRemove.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
                listener.onDelete(pos);
            }
        });
    }

    public void revertSwitch(int position) {
        notifyItemChanged(position);
    }

    @Override
    public int getItemCount() { return
            groups.size();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        TextView textViewName;
        Button buttonSelectInstallationSources, buttonSelectBlacklistedApps, buttonRename, buttonRemove;
        MaterialSwitch switchToggle;
        LinearLayout llCard;
        TextView textViewStatus;
        CountdownTimerHelper timerHelper = new CountdownTimerHelper();
        View cardSwitch;

        ViewHolder(View itemView) {
            super(itemView);
            textViewName = itemView.findViewById(R.id.textViewGroupName);
            buttonSelectInstallationSources = itemView.findViewById(R.id.buttonSelectInstallationSources);
            buttonSelectBlacklistedApps = itemView.findViewById(R.id.buttonSelectBlacklistedApps);
            switchToggle = itemView.findViewById(R.id.switchToggle);
            buttonRename = itemView.findViewById(R.id.buttonRename);
            buttonRemove = itemView.findViewById(R.id.buttonDelete);
            llCard = itemView.findViewById(R.id.llCard);
            textViewStatus = itemView.findViewById(R.id.textViewGroupStatus);
            cardSwitch = itemView.findViewById(R.id.cardSwitch);
        }
    }

    @Override
    public void onViewRecycled(@NonNull ViewHolder holder) {
        super.onViewRecycled(holder);
        holder.timerHelper.stop();
    }
}
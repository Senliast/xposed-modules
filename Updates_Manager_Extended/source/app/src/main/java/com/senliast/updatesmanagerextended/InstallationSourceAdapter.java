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

public class InstallationSourceAdapter extends RecyclerView.Adapter<InstallationSourceAdapter.InstallationSourceViewHolder> {

    private List<InstallationSource> appList;;
    private OnToggleListener toggleListener;
    private boolean isEnabled = true;

    public interface OnToggleListener {
        void onToggle(String packageName, boolean isChecked);
    }

    public InstallationSourceAdapter(List<InstallationSource> appList, OnToggleListener toggleListener) {
        this.appList = appList;
        this.toggleListener = toggleListener;
    }

    public void setEnabled(boolean enabled) {
        this.isEnabled = enabled;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public InstallationSourceViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_installation_source, parent, false);
        return new InstallationSourceViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull InstallationSourceViewHolder holder, int position) {
        InstallationSource app = appList.get(position);
        holder.appName.setText(app.getAppName());
        holder.packageName.setText(app.getPackageName());
        holder.appIcon.setImageDrawable(app.getIcon());
        holder.toggleSwitch.setOnCheckedChangeListener(null);
        if (!isEnabled) {
            holder.toggleSwitch.setChecked(true);
        } else {
            holder.toggleSwitch.setChecked(app.isEnabled());
        }
        holder.toggleSwitch.setEnabled(isEnabled);
        holder.toggleSwitch.setAlpha(isEnabled ? 1.0f : 0.6f);
        holder.itemView.setOnClickListener(null);
        holder.itemView.setClickable(isEnabled);

        if (isEnabled) {
            holder.toggleSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
                int currentPosition = holder.getBindingAdapterPosition();
                if (currentPosition == RecyclerView.NO_POSITION) return;

                InstallationSource currentApp = appList.get(currentPosition);
                toggleListener.onToggle(currentApp.getPackageName(), isChecked);
            });

            holder.itemView.setOnClickListener(v -> {
                holder.toggleSwitch.setChecked(!holder.toggleSwitch.isChecked());
            });
        }

        holder.appName.setAlpha(isEnabled ? 1.0f : 0.7f);
        holder.packageName.setAlpha(isEnabled ? 1.0f : 0.7f);
        holder.appIcon.setAlpha(isEnabled ? 1.0f : 0.7f);
    }

    @Override
    public int getItemCount() {
        return appList.size();
    }

    static class InstallationSourceViewHolder extends RecyclerView.ViewHolder {
        ImageView appIcon;
        TextView appName;
        TextView packageName;
        MaterialSwitch toggleSwitch;

        public InstallationSourceViewHolder(@NonNull View itemView) {
            super(itemView);
            appIcon = itemView.findViewById(R.id.imageViewAppIcon);
            appName = itemView.findViewById(R.id.textViewAppName);
            packageName = itemView.findViewById(R.id.textViewPackageName);
            toggleSwitch = itemView.findViewById(R.id.toggleSwitch);
        }
    }
}

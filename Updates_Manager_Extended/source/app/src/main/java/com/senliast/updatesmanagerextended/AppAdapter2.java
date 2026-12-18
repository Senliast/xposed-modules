package com.senliast.updatesmanagerextended;

import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import com.google.android.material.checkbox.MaterialCheckBox;

import java.util.List;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

public class AppAdapter2 extends RecyclerView.Adapter<AppAdapter2.AppViewHolder> {
    private List<DisplayedApp2> appList;;
    private OnToggleListener toggleListener;

    public interface OnToggleListener {
        void onToggle(String appName, String packageName, Drawable appIcon, boolean isChecked);
    }

    public AppAdapter2(List<DisplayedApp2> appList, OnToggleListener toggleListener) {
        this.appList = appList;
        this.toggleListener = toggleListener;
    }

    @NonNull
    @Override
    public AppViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_app_2, parent, false);
        return new AppViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AppViewHolder holder, int position) {
        DisplayedApp2 app = appList.get(position);
        holder.appName.setText(app.getAppName());
        holder.packageName.setText(app.getPackageName());
        holder.appIcon.setImageDrawable(app.getAppIcon());

        holder.materialCheckBox.setOnCheckedChangeListener(null);
        holder.itemView.setOnClickListener(null);
        holder.materialCheckBox.setChecked(app.isEnabled());

        holder.materialCheckBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            int currentPosition = holder.getBindingAdapterPosition();
            if (currentPosition == RecyclerView.NO_POSITION) return;

            DisplayedApp2 currentApp = appList.get(currentPosition);
            toggleListener.onToggle(
                    currentApp.getAppName(),
                    currentApp.getPackageName(),
                    currentApp.getAppIcon(),
                    isChecked
            );
        });

        holder.itemView.setOnClickListener(v -> {
            holder.materialCheckBox.setChecked(!holder.materialCheckBox.isChecked());
        });
    }

    @Override
    public int getItemCount() {
        return appList.size();
    }

    static class AppViewHolder extends RecyclerView.ViewHolder {
        ImageView appIcon;
        TextView appName;
        TextView packageName;
        MaterialCheckBox materialCheckBox;

        public AppViewHolder(@NonNull View itemView) {
            super(itemView);
            appIcon = itemView.findViewById(R.id.imageViewAppIcon);
            appName = itemView.findViewById(R.id.textViewAppName);
            packageName = itemView.findViewById(R.id.textViewPackageName);
            materialCheckBox = itemView.findViewById(R.id.checkBox);
        }
    }
}

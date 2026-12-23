package com.umair.khatapro.chatbot.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.umair.khatapro.R;
import com.umair.khatapro.chatbot.engine.LocalModelManager;
import com.umair.khatapro.chatbot.model.LocalModelStatus;

public class ModelManagerBottomSheet {

    public interface OnModelManagerListener {
        void onRequestImportModel();
        void onStatusChanged();
    }

    public static void show(Context context, LocalModelManager manager, OnModelManagerListener listener) {
        BottomSheetDialog dialog = new BottomSheetDialog(context);
        View view = LayoutInflater.from(context).inflate(R.layout.bottom_sheet_model_manager, null);
        dialog.setContentView(view);

        TextView tvActive = view.findViewById(R.id.tvMmActiveEngine);
        TextView tvSummary = view.findViewById(R.id.tvMmSummary);
        TextView tvSpecs = view.findViewById(R.id.tvMmSpecs);
        SwitchMaterial swDet = view.findViewById(R.id.switchDeterministicOnly);
        View btnImport = view.findViewById(R.id.btnMmImportModel);
        View btnRemove = view.findViewById(R.id.btnMmRemoveModel);

        Runnable render = () -> {
            LocalModelStatus s = manager.getStatus();
            tvActive.setText("Active: " + s.activeEngineName);
            tvSummary.setText(s.statusSummary);
            String fileInfo = s.modelFilePresent
                ? s.modelFileName + " (" + LocalModelManager.formatBytes(s.modelSizeBytes) + ")"
                : "None imported (TF-IDF + template fallback active)";
            String ramInfo = s.availableRamMb + " MB free / " + s.totalRamMb + " MB total"
                + (s.isLowRamDevice ? "  [LOW-RAM GUARD ACTIVE]" : "  [OK]");
            String runtimeInfo = s.runtimeLibraryPresent
                ? "MediaPipe GenAI runtime detected"
                : "Optional AAR not bundled (plug-in ready)";
            tvSpecs.setText("Model File: " + fileInfo + "\nDevice RAM: " + ramInfo + "\nEngine: " + runtimeInfo);
            btnRemove.setVisibility(s.modelFilePresent ? View.VISIBLE : View.GONE);
        };

        swDet.setChecked(manager.isDeterministicOnly());
        swDet.setOnCheckedChangeListener((btn, checked) -> {
            manager.setDeterministicOnly(checked);
            render.run();
            if (listener != null) listener.onStatusChanged();
        });

        btnImport.setOnClickListener(v -> {
            dialog.dismiss();
            if (listener != null) listener.onRequestImportModel();
        });

        btnRemove.setOnClickListener(v -> {
            manager.removeInstalledModels();
            Toast.makeText(context, "Imported model removed", Toast.LENGTH_SHORT).show();
            render.run();
            if (listener != null) listener.onStatusChanged();
        });

        render.run();
        dialog.show();
    }
}

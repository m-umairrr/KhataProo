package com.umair.khatapro.chatbot.engine;

import android.app.ActivityManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import com.umair.khatapro.chatbot.model.LocalModelStatus;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Locale;

/**
 * Manages optional quantized on-device model files in app-private filesDir/models/,
 * enforces RAM guardrails, and stores the "Deterministic Ledger Only" preference.
 */
public class LocalModelManager {

    private static final String PREF = "khatapro_chatbot_prefs";
    private static final String KEY_DETERMINISTIC_ONLY = "deterministic_only";
    private static final long MIN_RECOMMENDED_TOTAL_RAM_MB = 3072L;
    private static final long MIN_RECOMMENDED_FREE_RAM_MB = 900L;

    private final Context appContext;
    private final SharedPreferences prefs;
    private final File modelsDir;

    public LocalModelManager(Context context) {
        this.appContext = context.getApplicationContext();
        this.prefs = appContext.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        this.modelsDir = new File(appContext.getFilesDir(), "models");
        if (!modelsDir.exists()) modelsDir.mkdirs();
    }

    public boolean isDeterministicOnly() {
        return prefs.getBoolean(KEY_DETERMINISTIC_ONLY, false);
    }

    public void setDeterministicOnly(boolean enabled) {
        prefs.edit().putBoolean(KEY_DETERMINISTIC_ONLY, enabled).apply();
    }

    public File findInstalledModelFile() {
        File[] files = modelsDir.listFiles();
        if (files == null) return null;
        for (File f : files) {
            String name = f.getName().toLowerCase(Locale.ROOT);
            if (f.isFile() && f.length() > 1024
                && (name.endsWith(".task") || name.endsWith(".bin") || name.endsWith(".pte"))) {
                return f;
            }
        }
        return null;
    }

    public boolean importModelFromUri(Uri uri, String displayName) {
        if (uri == null) return false;
        String safeName = (displayName != null && !displayName.trim().isEmpty())
            ? displayName.replaceAll("[^a-zA-Z0-9._-]", "_")
            : "local_model.task";
        File dest = new File(modelsDir, safeName);
        try (InputStream is = appContext.getContentResolver().openInputStream(uri);
             FileOutputStream fos = new FileOutputStream(dest)) {
            if (is == null) return false;
            byte[] buf = new byte[16 * 1024];
            int len;
            while ((len = is.read(buf)) != -1) {
                fos.write(buf, 0, len);
            }
            fos.flush();
            return dest.length() > 1024;
        } catch (Exception e) {
            if (dest.exists()) //noinspection ResultOfMethodCallIgnored
                dest.delete();
            return false;
        }
    }

    public void removeInstalledModels() {
        File[] files = modelsDir.listFiles();
        if (files == null) return;
        for (File f : files) {
            if (f.isFile()) //noinspection ResultOfMethodCallIgnored
                f.delete();
        }
    }

    public LocalModelStatus getStatus() {
        LocalModelStatus s = new LocalModelStatus();
        s.deterministicOnly = isDeterministicOnly();
        s.runtimeLibraryPresent = OnDeviceLlmProvider.isRuntimeLibraryPresent();

        File model = findInstalledModelFile();
        if (model != null) {
            s.modelFilePresent = true;
            s.modelFileName = model.getName();
            s.modelFilePath = model.getAbsolutePath();
            s.modelSizeBytes = model.length();
        }

        ActivityManager am = (ActivityManager) appContext.getSystemService(Context.ACTIVITY_SERVICE);
        if (am != null) {
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            s.totalRamMb = mi.totalMem / (1024L * 1024L);
            s.availableRamMb = mi.availMem / (1024L * 1024L);
            s.isLowRamDevice = am.isLowRamDevice()
                || s.totalRamMb < MIN_RECOMMENDED_TOTAL_RAM_MB
                || s.availableRamMb < MIN_RECOMMENDED_FREE_RAM_MB;
        }

        if (s.deterministicOnly) {
            s.activeEngineName = "Deterministic Ledger Only";
            s.statusSummary = "Exact local SQLite queries only. Fastest speed, lowest battery & RAM.";
        } else if (s.modelFilePresent && s.runtimeLibraryPresent && !s.isLowRamDevice) {
            s.activeEngineName = "Deterministic + On-Device LLM";
            s.statusSummary = "Quantized model ready (" + formatBytes(s.modelSizeBytes) + ") for offline summaries.";
        } else if (s.modelFilePresent && s.isLowRamDevice) {
            s.activeEngineName = "Deterministic + TF-IDF Fallback (Low-RAM Guard)";
            s.statusSummary = "Model imported, but paused by RAM guardrail (" + s.availableRamMb + " MB free). Using zero-overhead fallback.";
        } else if (s.modelFilePresent && !s.runtimeLibraryPresent) {
            s.activeEngineName = "Deterministic + TF-IDF Fallback";
            s.statusSummary = "Model file imported (" + formatBytes(s.modelSizeBytes) + "). Add optional MediaPipe GenAI AAR to activate neural inference.";
        } else {
            s.activeEngineName = "Deterministic Ledger + Local TF-IDF";
            s.statusSummary = "No local model downloaded — running smoothly with zero-model offline fallback.";
        }
        return s;
    }

    public static String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        double kb = bytes / 1024.0;
        if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb);
        double mb = kb / 1024.0;
        if (mb < 1024) return String.format(Locale.US, "%.1f MB", mb);
        return String.format(Locale.US, "%.2f GB", mb / 1024.0);
    }
}

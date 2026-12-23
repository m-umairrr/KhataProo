package com.umair.khatapro.chatbot.engine;

import android.content.Context;
import java.io.File;
import java.lang.reflect.Method;

/**
 * Optional on-device quantized LLM inference engine backed by MediaPipe LLM Inference API
 * (com.google.mediapipe.tasks.genai.llminference.LlmInference / LlmInferenceSession).
 *
 * Uses reflection so KhataPro compiles cleanly without forcing a 100MB+ runtime AAR or
 * any cloud API keys. When a quantized .task/.bin model file is imported into
 * app-private filesDir/models/ AND the optional MediaPipe Tasks GenAI dependency is added,
 * this provider automatically initializes and manages session lifecycle cleanup on close().
 */
public class OnDeviceLlmProvider implements LocalInferenceProvider {

    private static final String MP_LLM_CLASS = "com.google.mediapipe.tasks.genai.llminference.LlmInference";
    private static final String MP_OPTIONS_CLASS = "com.google.mediapipe.tasks.genai.llminference.LlmInference$LlmInferenceOptions";

    private final Context appContext;
    private final File modelFile;
    private Object llmInstance;
    private boolean initialized;

    public OnDeviceLlmProvider(Context context, File modelFile) {
        this.appContext = context.getApplicationContext();
        this.modelFile = modelFile;
    }

    public static boolean isRuntimeLibraryPresent() {
        try {
            Class.forName(MP_LLM_CLASS);
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    @Override
    public boolean isAvailable() {
        return modelFile != null && modelFile.exists() && modelFile.length() > 1024 && isRuntimeLibraryPresent();
    }

    public boolean isLoaded() {
        return initialized && llmInstance != null;
    }

    @Override
    public String getEngineName() {
        return "On-Device MediaPipe LLM (" + (modelFile != null ? modelFile.getName() : "none") + ")";
    }

    private synchronized boolean ensureInitialized() {
        if (initialized && llmInstance != null) return true;
        if (!isAvailable()) return false;
        try {
            Class<?> optionsClass = Class.forName(MP_OPTIONS_CLASS);
            Method builderMethod = optionsClass.getMethod("builder");
            Object builder = builderMethod.invoke(null);
            Class<?> builderClass = builder.getClass();

            builderClass.getMethod("setModelPath", String.class).invoke(builder, modelFile.getAbsolutePath());
            builderClass.getMethod("setMaxTokens", int.class).invoke(builder, 512);
            Object options = builderClass.getMethod("build").invoke(builder);

            Class<?> llmClass = Class.forName(MP_LLM_CLASS);
            Method createMethod = llmClass.getMethod("createFromOptions", Context.class, optionsClass);
            llmInstance = createMethod.invoke(null, appContext, options);
            initialized = (llmInstance != null);
            return initialized;
        } catch (Throwable t) {
            llmInstance = null;
            initialized = false;
            return false;
        }
    }

    @Override
    public void generate(String prompt, String groundedContext, StreamCallback callback) {
        if (!ensureInitialized()) {
            callback.onError("On-device LLM runtime not active; falling back to local TF-IDF/templates.");
            return;
        }
        try {
            String fullPrompt = "You are KhataPro's offline accounting helper. "
                + "Never invent or alter any monetary number. Use ONLY the verified facts below.\n"
                + "VERIFIED_FACTS:\n" + (groundedContext == null ? "None" : groundedContext)
                + "\nUSER_QUESTION: " + prompt
                + "\nConcise answer:";

            Method genMethod = llmInstance.getClass().getMethod("generateResponse", String.class);
            Object response = genMethod.invoke(llmInstance, fullPrompt);
            String text = response != null ? response.toString().trim() : "";
            if (text.isEmpty()) {
                callback.onError("Empty local LLM output.");
            } else {
                callback.onComplete(text);
            }
        } catch (Throwable t) {
            callback.onError("Local inference error: " + t.getMessage());
        }
    }

    @Override
    public synchronized void close() {
        if (llmInstance != null) {
            try {
                Method closeMethod = llmInstance.getClass().getMethod("close");
                closeMethod.invoke(llmInstance);
            } catch (Throwable ignored) {}
            llmInstance = null;
        }
        initialized = false;
    }
}

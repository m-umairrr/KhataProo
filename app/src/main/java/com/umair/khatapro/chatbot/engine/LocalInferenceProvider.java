package com.umair.khatapro.chatbot.engine;

import java.io.Closeable;

/**
 * Swappable local (offline, zero-API-key) conversational / summarization provider.
 * Monetary calculations ALWAYS come from DeterministicLedgerEngine — providers
 * may only rephrase/summarize grounded text or answer general help queries.
 */
public interface LocalInferenceProvider extends Closeable {

    interface StreamCallback {
        void onPartial(String partialText);
        void onComplete(String finalText);
        void onError(String reason);
    }

    boolean isAvailable();

    String getEngineName();

    void generate(String prompt, String groundedContext, StreamCallback callback);

    @Override
    void close();
}

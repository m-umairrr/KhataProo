package com.umair.khatapro.chatbot.engine;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import com.umair.khatapro.chatbot.data.ChatHistoryStore;
import com.umair.khatapro.chatbot.data.LedgerDataSource;
import com.umair.khatapro.chatbot.data.SqliteLedgerDataSource;
import com.umair.khatapro.chatbot.model.ChatMessage;
import com.umair.khatapro.chatbot.model.LocalModelStatus;
import com.umair.khatapro.chatbot.model.ParsedIntent;
import java.io.Closeable;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Coordinates the full offline AI pipeline:
 * 1. Read-only / SQL-injection guardrails + multilingual IntentParser
 * 2. DeterministicLedgerEngine (exact mathematical Source of Truth)
 * 3. Optional OnDeviceLlmProvider (with RAM guardrail) OR zero-model LocalFaqRetriever fallback
 * 4. Local-only ChatHistoryStore persistence
 */
public class ChatbotOrchestrator implements Closeable {

    public interface ResponseCallback {
        void onTyping();
        void onMessageReady(ChatMessage message);
    }

    private final IntentParser parser = new IntentParser();
    private final DeterministicLedgerEngine ledgerEngine;
    private final FallbackSummaryProvider fallbackProvider = new FallbackSummaryProvider();
    private final LocalModelManager modelManager;
    private final ChatHistoryStore historyStore;
    private final Context appContext;
    private OnDeviceLlmProvider onDeviceLlm;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final List<ChatMessage> history = new ArrayList<>();

    public ChatbotOrchestrator(Context context) {
        this.appContext = context.getApplicationContext();
        LedgerDataSource dataSource = new SqliteLedgerDataSource(appContext);
        this.ledgerEngine = new DeterministicLedgerEngine(dataSource);
        this.modelManager = new LocalModelManager(appContext);
        this.historyStore = new ChatHistoryStore(appContext);
        this.history.addAll(historyStore.load());
        if (history.isEmpty()) {
            ChatMessage welcome = ChatMessage.bot(
                "Assalam-o-Alaikum! I'm your 100% offline KhataPro Ledger Assistant.\n\n"
                    + "• Exact balances & totals from your local database (zero hallucinations)\n"
                    + "• Understands English, Roman Urdu & اردو\n"
                    + "• Zero API keys, works in Airplane Mode\n\n"
                    + "Tap a quick chip below or ask a question!",
                "Deterministic Ledger"
            );
            history.add(welcome);
            historyStore.save(history);
        }
    }

    public List<ChatMessage> getHistory() {
        return new ArrayList<>(history);
    }

    public LocalModelManager getModelManager() {
        return modelManager;
    }

    public ChatHistoryStore getHistoryStore() {
        return historyStore;
    }

    public void clearHistory() {
        history.clear();
        historyStore.clear();
        ChatMessage welcome = ChatMessage.bot(
            "Chat history cleared. Ask me anything about your khata, cashflow, or inventory!",
            "Deterministic Ledger"
        );
        history.add(welcome);
        historyStore.save(history);
    }

    public ChatMessage addUserMessage(String query) {
        ChatMessage userMsg = ChatMessage.user(query.trim());
        history.add(userMsg);
        historyStore.save(history);
        return userMsg;
    }

    public void processQuery(String rawQuery, ResponseCallback callback) {
        mainHandler.post(callback::onTyping);

        executor.execute(() -> {
            // Brief natural UX pause so the typing indicator feels responsive
            try { Thread.sleep(240); } catch (InterruptedException ignored) {}

            ParsedIntent parsed = parser.parse(rawQuery);
            ChatMessage reply = ledgerEngine.execute(parsed);
            LocalModelStatus status = modelManager.getStatus();

            if (reply == null) {
                // Non-ledger / FAQ / open-ended help query
                if (status.deterministicOnly) {
                    reply = ChatMessage.bot(
                        "\"Deterministic Ledger Only\" mode is active. Ask a ledger query like \"Total Receivable\", \"Today's Cashflow\", \"Pending bills for Ali\", or \"Low Stock\".",
                        "Deterministic Only"
                    );
                    reply.isFallback = true;
                } else {
                    LocalFaqRetriever.FaqMatch faq = fallbackProvider.findFaq(rawQuery);
                    if (faq != null) {
                        reply = ChatMessage.bot(faq.answer, "Local TF-IDF FAQ");
                        reply.isFallback = true;
                    } else if (status.modelFilePresent && status.runtimeLibraryPresent && !status.isLowRamDevice) {
                        reply = tryOnDeviceLlm(rawQuery, null);
                    } else {
                        reply = ChatMessage.bot(
                            "I'm running offline with zero cloud APIs. I didn't match a specific ledger query for \"" + rawQuery + "\".\n\nTry:\n• \"Who owes me the most?\"\n• \"Total udhar today\"\n• \"Pending bills for Ali\"\n• \"Monthly profit summary\"\n• \"How to backup data?\"",
                            "Local TF-IDF Fallback"
                        );
                        reply.isFallback = true;
                    }
                }
            }

            final ChatMessage finalReply = reply;
            history.add(finalReply);
            historyStore.save(history);
            mainHandler.post(() -> callback.onMessageReady(finalReply));
        });
    }

    private ChatMessage tryOnDeviceLlm(String query, String context) {
        final ChatMessage[] holder = new ChatMessage[1];
        File model = modelManager.findInstalledModelFile();
        if (onDeviceLlm == null && model != null) {
            onDeviceLlm = new OnDeviceLlmProvider(appContext, model);
        }
        if (onDeviceLlm != null && onDeviceLlm.isAvailable()) {
            onDeviceLlm.generate(query, context, new LocalInferenceProvider.StreamCallback() {
                @Override public void onPartial(String partialText) {}
                @Override public void onComplete(String finalText) {
                    holder[0] = ChatMessage.bot(finalText, onDeviceLlm.getEngineName());
                }
                @Override public void onError(String reason) {
                    ChatMessage fb = ChatMessage.bot(reason, "Local TF-IDF Fallback");
                    fb.isFallback = true;
                    holder[0] = fb;
                }
            });
        }
        if (holder[0] == null) {
            ChatMessage fb = ChatMessage.bot(
                "Local on-device model unavailable; using deterministic fallback.",
                "Local TF-IDF Fallback"
            );
            fb.isFallback = true;
            return fb;
        }
        return holder[0];
    }

    @Override
    public void close() {
        if (onDeviceLlm != null) {
            onDeviceLlm.close();
            onDeviceLlm = null;
        }
        fallbackProvider.close();
        executor.shutdownNow();
    }
}

package com.umair.khatapro.chatbot.data;

import android.content.Context;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.umair.khatapro.chatbot.model.ChatMessage;
import com.umair.khatapro.chatbot.security.PrivacyRedactor;
import com.umair.khatapro.util.FormatUtil;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Local-only JSON persistence for chat history in app-private filesDir.
 * Never transmits chat transcripts to any cloud service.
 */
public class ChatHistoryStore {

    private static final String FILE_NAME = "khatapro_chat_history.json";
    private static final int MAX_MESSAGES = 120;

    private final File historyFile;
    private final Gson gson = new Gson();

    public ChatHistoryStore(Context context) {
        File dir = new File(context.getFilesDir(), "chatbot");
        if (!dir.exists()) dir.mkdirs();
        this.historyFile = new File(dir, FILE_NAME);
    }

    public synchronized List<ChatMessage> load() {
        if (!historyFile.exists()) return new ArrayList<>();
        try (FileInputStream fis = new FileInputStream(historyFile)) {
            byte[] bytes = new byte[(int) historyFile.length()];
            int read = fis.read(bytes);
            if (read <= 0) return new ArrayList<>();
            String json = new String(bytes, 0, read, StandardCharsets.UTF_8);
            Type type = new TypeToken<List<ChatMessage>>() {}.getType();
            List<ChatMessage> parsed = gson.fromJson(json, type);
            return parsed != null ? parsed : new ArrayList<>();
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    public synchronized void save(List<ChatMessage> messages) {
        if (messages == null) return;
        List<ChatMessage> trimmed = messages.size() > MAX_MESSAGES
            ? new ArrayList<>(messages.subList(messages.size() - MAX_MESSAGES, messages.size()))
            : messages;
        try (FileOutputStream fos = new FileOutputStream(historyFile)) {
            fos.write(gson.toJson(trimmed).getBytes(StandardCharsets.UTF_8));
        } catch (Exception ignored) {}
    }

    public synchronized void clear() {
        if (historyFile.exists()) {
            //noinspection ResultOfMethodCallIgnored
            historyFile.delete();
        }
    }

    /** Produces a privacy-redacted plain-text transcript safe for sharing/support. */
    public String formatRedactedExport(List<ChatMessage> messages, boolean redactAmounts) {
        StringBuilder sb = new StringBuilder();
        sb.append("KhataPro Offline AI Assistant Transcript (Privacy-Redacted)\n");
        sb.append("Exported: ").append(FormatUtil.dateTime(System.currentTimeMillis())).append("\n");
        sb.append("----------------------------------------------------------\n\n");
        for (ChatMessage m : messages) {
            String speaker = m.isUser() ? "You" : "KhataPro AI [" + m.engineTag + "]";
            String safeText = redactAmounts
                ? PrivacyRedactor.redactForExport(m.text)
                : PrivacyRedactor.redactPii(m.text);
            sb.append(speaker).append(" (").append(FormatUtil.dateTime(m.timestamp)).append("):\n");
            sb.append(safeText).append("\n\n");
        }
        return sb.toString();
    }
}

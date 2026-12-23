package com.umair.khatapro.chatbot.engine;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Pure-Java zero-model TF-IDF + bigram cosine-similarity FAQ & app-help retriever.
 * Works immediately on first install in Airplane Mode with zero API keys or model downloads.
 */
public class LocalFaqRetriever {

    public static class FaqMatch {
        public final String title;
        public final String answer;
        public final double score;

        public FaqMatch(String title, String answer, double score) {
            this.title = title;
            this.answer = answer;
            this.score = score;
        }
    }

    private static class FaqDoc {
        final String title;
        final String text;
        final String answer;
        final Map<String, Double> tfidf = new HashMap<>();

        FaqDoc(String title, String text, String answer) {
            this.title = title;
            this.text = text;
            this.answer = answer;
        }
    }

    private final List<FaqDoc> docs = new ArrayList<>();
    private final Map<String, Double> idf = new HashMap<>();

    public LocalFaqRetriever() {
        docs.add(new FaqDoc(
            "Offline & Airplane Mode",
            "offline airplane mode internet wifi work without connection local sqlite database sync later",
            "KhataPro is 100% offline-first! All customer ledgers, inventory, sales, expenses, and this AI Assistant work completely in Airplane Mode using your device's local SQLite database. Changes queue automatically and sync to Firebase when you reconnect."
        ));
        docs.add(new FaqDoc(
            "Privacy & Zero API Keys",
            "privacy security data safe api key cloud billing cost free llm external server",
            "Your ledger data never leaves your device for AI answers. This chatbot uses ZERO external LLM API keys, ZERO cloud chat billing, and redacts phones, CNICs, emails, and optionally amounts in exported transcripts."
        ));
        docs.add(new FaqDoc(
            "Export PDF & Share Statements",
            "export pdf statement report ledger print share whatsapp send customer receipt",
            "Open any customer ledger (Customers tab → tap customer) and tap PDF to generate an A4 ledger statement or Remind to draft a WhatsApp payment reminder. In Reports, tap PDF to export a 30-day business report."
        ));
        docs.add(new FaqDoc(
            "Backup & Restore Cloud",
            "backup restore cloud firebase storage json local export settings sync now",
            "Go to Dashboard → Settings/Backup to sync your queued Firestore items, upload a full JSON backup to Firebase Storage, restore from the latest cloud backup, or export a local JSON backup file."
        ));
        docs.add(new FaqDoc(
            "AI Voice Khata Entry",
            "voice khata speak mic urdu roman microphone entry transaction record speech",
            "Tap Voice AI on the Home Dashboard (or the mic icon inside Add Khata) and speak naturally in Urdu, Roman Urdu, or English — for example: \"Ali ko 500 rupay ka udhaar likh do\". You always review and confirm before saving."
        ));
        docs.add(new FaqDoc(
            "Scan Wholesale Supplier Bill",
            "scan bill ocr wholesale supplier receipt camera photo import inventory stock",
            "Tap Scan Bill on the Home Dashboard or inside Add/Edit Product to pick a supplier receipt photo. KhataPro uploads the bill image to Firebase Storage and helps you add items to inventory."
        ));
        docs.add(new FaqDoc(
            "Edit or Delete Customers & Products",
            "edit delete remove update customer product inventory button trash card",
            "In both the Customers and Inventory tabs, every card has Edit and Delete pill buttons at the bottom. Deleting always asks for confirmation first so you never remove records accidentally."
        ));
        docs.add(new FaqDoc(
            "On-Device Local LLM Model",
            "model llm mediapipe executorch download import quantized task bin pte ram manager",
            "Tap the model chip/settings icon in this chat screen to open the Model Manager. You can import a quantized local model (.task/.bin/.pte) into app-private storage, check device RAM guardrails, or keep \"Deterministic Ledger Only\" enabled for instant exact answers."
        ));
        docs.add(new FaqDoc(
            "Biometric Quick-Lock Security",
            "fingerprint biometric lock pin security password protect open app",
            "Enable Biometric / Device Lock inside Backup & Settings. KhataPro will prompt for your fingerprint, face, or device PIN every time the app opens."
        ));
        docs.add(new FaqDoc(
            "Multilingual Urdu & Roman Urdu",
            "language urdu roman english rtl translate switch settings",
            "Switch anytime between English, Roman Urdu, and Urdu (with RTL layout) in Backup & Settings. This chatbot also understands queries in all three!"
        ));
        buildIndex();
    }

    private void buildIndex() {
        Map<String, Integer> df = new HashMap<>();
        List<Map<String, Integer>> tfs = new ArrayList<>();

        for (FaqDoc doc : docs) {
            List<String> tokens = tokenizeWithBigrams(doc.title + " " + doc.text);
            Map<String, Integer> tf = new HashMap<>();
            Set<String> seen = new HashSet<>();
            for (String t : tokens) {
                tf.put(t, tf.getOrDefault(t, 0) + 1);
                if (seen.add(t)) {
                    df.put(t, df.getOrDefault(t, 0) + 1);
                }
            }
            tfs.add(tf);
        }

        int n = docs.size();
        for (Map.Entry<String, Integer> e : df.entrySet()) {
            idf.put(e.getKey(), Math.log((n + 1.0) / (e.getValue() + 1.0)) + 1.0);
        }

        for (int i = 0; i < docs.size(); i++) {
            FaqDoc doc = docs.get(i);
            for (Map.Entry<String, Integer> e : tfs.get(i).entrySet()) {
                double w = (1.0 + Math.log(e.getValue())) * idf.getOrDefault(e.getKey(), 1.0);
                doc.tfidf.put(e.getKey(), w);
            }
        }
    }

    public FaqMatch retrieve(String query) {
        if (query == null || query.trim().isEmpty()) return null;
        List<String> tokens = tokenizeWithBigrams(query);
        if (tokens.isEmpty()) return null;

        Map<String, Integer> qTf = new HashMap<>();
        for (String t : tokens) qTf.put(t, qTf.getOrDefault(t, 0) + 1);

        Map<String, Double> qVec = new HashMap<>();
        for (Map.Entry<String, Integer> e : qTf.entrySet()) {
            double termIdf = idf.getOrDefault(e.getKey(), 0.0);
            if (termIdf > 0) {
                qVec.put(e.getKey(), (1.0 + Math.log(e.getValue())) * termIdf);
            }
        }
        if (qVec.isEmpty()) return null;

        FaqDoc bestDoc = null;
        double bestScore = 0.0;
        for (FaqDoc doc : docs) {
            double sim = cosine(qVec, doc.tfidf);
            if (sim > bestScore) {
                bestScore = sim;
                bestDoc = doc;
            }
        }
        if (bestDoc == null || bestScore < 0.14) return null;
        return new FaqMatch(bestDoc.title, bestDoc.answer, bestScore);
    }

    private List<String> tokenizeWithBigrams(String input) {
        String clean = input.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9\\u0600-\\u06FF\\s]", " ").trim();
        String[] parts = clean.split("\\s+");
        List<String> result = new ArrayList<>();
        String prev = null;
        for (String p : parts) {
            if (p.length() < 2) continue;
            result.add(p);
            if (prev != null) {
                result.add(prev + "_" + p);
            }
            prev = p;
        }
        return result;
    }

    private double cosine(Map<String, Double> a, Map<String, Double> b) {
        double dot = 0, normA = 0, normB = 0;
        for (Map.Entry<String, Double> e : a.entrySet()) {
            double av = e.getValue();
            normA += av * av;
            Double bv = b.get(e.getKey());
            if (bv != null) dot += av * bv;
        }
        for (double bv : b.values()) normB += bv * bv;
        if (normA == 0 || normB == 0) return 0.0;
        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }
}

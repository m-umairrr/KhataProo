package com.umair.khatapro.chatbot.engine;

/**
 * Zero-model fallback provider backed by the local TF-IDF / bigram FAQ retriever
 * and deterministic templated ledger summaries. Works immediately on first install.
 */
public class FallbackSummaryProvider implements LocalInferenceProvider {

    private final LocalFaqRetriever faqRetriever = new LocalFaqRetriever();

    @Override
    public boolean isAvailable() {
        return true;
    }

    @Override
    public String getEngineName() {
        return "Local TF-IDF Fallback";
    }

    public LocalFaqRetriever.FaqMatch findFaq(String query) {
        return faqRetriever.retrieve(query);
    }

    @Override
    public void generate(String prompt, String groundedContext, StreamCallback callback) {
        if (groundedContext != null && !groundedContext.trim().isEmpty()) {
            // Preserve grounded deterministic text verbatim — never alter figures
            callback.onComplete(groundedContext);
            return;
        }
        LocalFaqRetriever.FaqMatch match = faqRetriever.retrieve(prompt);
        if (match != null) {
            callback.onComplete(match.answer);
        } else {
            callback.onComplete(
                "I'm running in offline Deterministic Ledger + Local FAQ mode. Try asking:\n"
                    + "• \"Total Receivable\" or \"Total Payable\"\n"
                    + "• \"Who owes me the most?\"\n"
                    + "• \"Pending bills for Ali\"\n"
                    + "• \"Today's cashflow\" or \"Monthly summary\"\n"
                    + "• \"Draft reminder for Ali\""
            );
        }
    }

    @Override
    public void close() {
        // No native resources to release
    }
}

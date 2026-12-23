package com.umair.khatapro.chatbot.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.umair.khatapro.AddTransactionActivity;
import com.umair.khatapro.BaseActivity;
import com.umair.khatapro.CustomerLedgerActivity;
import com.umair.khatapro.ExpensesActivity;
import com.umair.khatapro.MainActivity;
import com.umair.khatapro.R;
import com.umair.khatapro.chatbot.engine.ChatbotOrchestrator;
import com.umair.khatapro.chatbot.model.ActionCard;
import com.umair.khatapro.chatbot.model.ChatMessage;
import com.umair.khatapro.chatbot.model.LocalModelStatus;
import com.umair.khatapro.chatbot.model.SourceChip;
import com.umair.khatapro.util.InsetsHelper;
import com.umair.khatapro.util.ShareHelper;
import java.util.ArrayList;

public class ChatbotActivity extends BaseActivity implements ChatAdapter.OnChatActionListener {

    private ChatbotOrchestrator orchestrator;
    private ChatAdapter adapter;
    private RecyclerView rvMessages;
    private EditText etInput;
    private View layoutTyping;
    private TextView tvEngineBanner;

    private final ActivityResultLauncher<String[]> modelPickerLauncher =
        registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
            if (uri == null) return;
            boolean ok = orchestrator.getModelManager().importModelFromUri(uri, "imported_model.task");
            Toast.makeText(this,
                ok ? "Model imported into app-private storage!" : "Could not import model file.",
                Toast.LENGTH_LONG).show();
            refreshEngineBanner();
        });

    private final ActivityResultLauncher<String> micPermLauncher =
        registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
            if (granted) launchVoice();
            else Toast.makeText(this, "Mic permission needed for voice queries", Toast.LENGTH_SHORT).show();
        });

    private final ActivityResultLauncher<Intent> speechLauncher =
        registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), res -> {
            if (res.getResultCode() == RESULT_OK && res.getData() != null) {
                ArrayList<String> matches = res.getData().getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
                if (matches != null && !matches.isEmpty()) {
                    sendQuery(matches.get(0));
                }
            }
        });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chatbot);

        InsetsHelper.applyStatusBarPadding(findViewById(R.id.chatHeader));
        InsetsHelper.applyNavBarPadding(findViewById(R.id.chatBottomDock));

        orchestrator = new ChatbotOrchestrator(this);

        rvMessages = findViewById(R.id.rvChatMessages);
        etInput = findViewById(R.id.etChatInput);
        layoutTyping = findViewById(R.id.layoutTypingIndicator);
        tvEngineBanner = findViewById(R.id.tvEngineBanner);

        LinearLayoutManager lm = new LinearLayoutManager(this);
        lm.setStackFromEnd(true);
        rvMessages.setLayoutManager(lm);
        adapter = new ChatAdapter(this);
        rvMessages.setAdapter(adapter);
        adapter.submitList(orchestrator.getHistory());
        scrollToBottom();

        refreshEngineBanner();

        findViewById(R.id.btnChatBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnChatModelManager).setOnClickListener(v -> openModelManager());
        findViewById(R.id.bannerEngineStatus).setOnClickListener(v -> openModelManager());
        findViewById(R.id.btnChatMore).setOnClickListener(v -> showHistoryOptions());
        findViewById(R.id.btnChatVoice).setOnClickListener(v -> requestVoice());
        findViewById(R.id.btnChatSend).setOnClickListener(v -> sendQuery(etInput.getText().toString()));

        etInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendQuery(etInput.getText().toString());
                return true;
            }
            return false;
        });

        // Quick-prompt chips
        findViewById(R.id.chipTotalReceivable).setOnClickListener(v -> sendQuery("Total Receivable"));
        findViewById(R.id.chipTotalPayable).setOnClickListener(v -> sendQuery("Total Payable"));
        findViewById(R.id.chipOverdue).setOnClickListener(v -> sendQuery("Overdue Customers"));
        findViewById(R.id.chipTodayCashflow).setOnClickListener(v -> sendQuery("Today's Cashflow"));
        findViewById(R.id.chipDraftReminder).setOnClickListener(v -> sendQuery("Draft Reminder"));
        findViewById(R.id.chipLowStock).setOnClickListener(v -> sendQuery("Low Stock"));
    }

    private void sendQuery(String raw) {
        String query = raw != null ? raw.trim() : "";
        if (query.isEmpty()) return;
        etInput.setText("");

        ChatMessage userMsg = orchestrator.addUserMessage(query);
        adapter.append(userMsg);
        scrollToBottom();

        orchestrator.processQuery(query, new ChatbotOrchestrator.ResponseCallback() {
            @Override
            public void onTyping() {
                layoutTyping.setVisibility(View.VISIBLE);
            }

            @Override
            public void onMessageReady(ChatMessage message) {
                layoutTyping.setVisibility(View.GONE);
                adapter.append(message);
                scrollToBottom();
            }
        });
    }

    private void scrollToBottom() {
        if (adapter.getItemCount() > 0) {
            rvMessages.post(() -> rvMessages.smoothScrollToPosition(adapter.getItemCount() - 1));
        }
    }

    private void refreshEngineBanner() {
        LocalModelStatus s = orchestrator.getModelManager().getStatus();
        tvEngineBanner.setText(s.activeEngineName);
    }

    private void openModelManager() {
        ModelManagerBottomSheet.show(this, orchestrator.getModelManager(), new ModelManagerBottomSheet.OnModelManagerListener() {
            @Override
            public void onRequestImportModel() {
                modelPickerLauncher.launch(new String[]{"*/*"});
            }

            @Override
            public void onStatusChanged() {
                refreshEngineBanner();
            }
        });
    }

    private void showHistoryOptions() {
        String[] options = {
            "Export Redacted Transcript (Hide PII & Amounts)",
            "Export Transcript (Hide PII Only)",
            "Clear Local Chat History"
        };
        new MaterialAlertDialogBuilder(this)
            .setTitle("Chat Privacy & History")
            .setItems(options, (d, which) -> {
                if (which == 0 || which == 1) {
                    String safeText = orchestrator.getHistoryStore()
                        .formatRedactedExport(orchestrator.getHistory(), which == 0);
                    Intent send = new Intent(Intent.ACTION_SEND);
                    send.setType("text/plain");
                    send.putExtra(Intent.EXTRA_SUBJECT, "KhataPro AI Transcript (Redacted)");
                    send.putExtra(Intent.EXTRA_TEXT, safeText);
                    startActivity(Intent.createChooser(send, "Export Redacted Transcript"));
                } else {
                    orchestrator.clearHistory();
                    adapter.submitList(orchestrator.getHistory());
                    Toast.makeText(this, "Chat history cleared", Toast.LENGTH_SHORT).show();
                }
            })
            .show();
    }

    private void requestVoice() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            launchVoice();
        } else {
            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO);
        }
    }

    private void launchVoice() {
        try {
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ur-PK");
            intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Ask KhataPro AI...");
            speechLauncher.launch(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Speech recognizer unavailable on this device", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onSourceChipClick(SourceChip chip) {
        if (SourceChip.TYPE_CUSTOMER.equals(chip.type) && chip.entityId != null && !chip.entityId.isEmpty()) {
            Intent i = new Intent(this, CustomerLedgerActivity.class);
            i.putExtra("customer_id", chip.entityId);
            startActivity(i);
        }
    }

    @Override
    public void onActionCardClick(ActionCard card) {
        if (ActionCard.TYPE_OPEN_LEDGER.equals(card.type) && card.entityId != null) {
            Intent i = new Intent(this, CustomerLedgerActivity.class);
            i.putExtra("customer_id", card.entityId);
            startActivity(i);
        } else if (ActionCard.TYPE_DRAFT_REMINDER.equals(card.type)) {
            // Human-in-the-loop confirmation before sharing any reminder
            new MaterialAlertDialogBuilder(this)
                .setTitle("Confirm Payment Reminder")
                .setMessage(card.draftMessage)
                .setPositiveButton("Share on WhatsApp", (d, w) ->
                    ShareHelper.shareWhatsAppText(this, card.phone, card.draftMessage))
                .setNegativeButton("Cancel", null)
                .show();
        } else if (ActionCard.TYPE_OPEN_ADD_TX.equals(card.type)) {
            startActivity(new Intent(this, AddTransactionActivity.class));
        } else if (ActionCard.TYPE_OPEN_EXPENSES.equals(card.type)) {
            startActivity(new Intent(this, ExpensesActivity.class));
        } else if (ActionCard.TYPE_OPEN_INVENTORY.equals(card.type)) {
            Intent i = new Intent(this, MainActivity.class);
            i.putExtra("open_tab", R.id.nav_inventory);
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(i);
        } else if (ActionCard.TYPE_DISAMBIGUATE.equals(card.type) && card.suggestedQuery != null) {
            sendQuery(card.suggestedQuery);
        }
    }

    @Override
    protected void onDestroy() {
        if (orchestrator != null) {
            orchestrator.close();
        }
        super.onDestroy();
    }
}

package com.umair.khatapro;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;
import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.umair.khatapro.data.model.Customer;
import com.umair.khatapro.data.model.TransactionEntry;
import com.umair.khatapro.data.repository.KhataRepository;
import com.umair.khatapro.util.FormatUtil;
import com.umair.khatapro.util.InsetsHelper;
import com.umair.khatapro.util.PopupHelper;
import com.umair.khatapro.util.VoiceKhataParser;
import java.util.ArrayList;
import java.util.List;

public class AddTransactionActivity extends BaseActivity {

    private KhataRepository repo;
    private List<Customer> customers = new ArrayList<>();
    private MaterialButtonToggleGroup typeToggle;
    private Spinner spinnerCustomer;
    private TextInputEditText etAmount, etNote;
    private EditText etVoicePhrase;
    private View cardVoiceConfirm;
    private TextView tvVoiceConfirmText;
    private ImageView ivReceiptPreview;

    private String attachedReceiptUrl = "";
    private String entrySource = "KEYPAD";

    private final ActivityResultLauncher<String> pickReceiptLauncher =
        registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri != null) {
                Toast.makeText(this, "Uploading receipt to Firebase Storage...", Toast.LENGTH_SHORT).show();
                StorageHelper.uploadImage(this, uri, "receipts", url -> {
                    attachedReceiptUrl = url;
                    ivReceiptPreview.setVisibility(View.VISIBLE);
                    Glide.with(this).load(url).into(ivReceiptPreview);
                });
            }
        });

    private final ActivityResultLauncher<String> micPermLauncher =
        registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
            if (granted) launchSpeechRecognizer();
            else Toast.makeText(this, "Mic permission needed for Voice Khata", Toast.LENGTH_SHORT).show();
        });

    private final ActivityResultLauncher<Intent> speechLauncher =
        registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), res -> {
            if (res.getResultCode() == RESULT_OK && res.getData() != null) {
                ArrayList<String> matches = res.getData().getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
                if (matches != null && !matches.isEmpty()) {
                    String transcript = matches.get(0);
                    etVoicePhrase.setText(transcript);
                    applyVoiceParse(transcript);
                }
            }
        });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_transaction);

        InsetsHelper.applyStatusBarPadding(findViewById(R.id.txHeader));
        repo = KhataRepository.getInstance(this);

        typeToggle = findViewById(R.id.txTypeToggle);
        spinnerCustomer = findViewById(R.id.spinnerCustomer);
        etAmount = findViewById(R.id.etTxAmount);
        etNote = findViewById(R.id.etTxNote);
        etVoicePhrase = findViewById(R.id.etVoicePhrase);
        cardVoiceConfirm = findViewById(R.id.cardVoiceConfirm);
        tvVoiceConfirmText = findViewById(R.id.tvVoiceConfirmText);
        ivReceiptPreview = findViewById(R.id.ivTxReceiptPreview);

        loadCustomerSpinner(getIntent().getStringExtra("customer_id"));

        String presetType = getIntent().getStringExtra("tx_type");
        if (TransactionEntry.TYPE_PAYMENT.equals(presetType)) {
            typeToggle.check(R.id.btnTypePayment);
        } else {
            typeToggle.check(R.id.btnTypeUdhaar);
        }

        findViewById(R.id.btnTxBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnSpeakVoice).setOnClickListener(v -> requestVoiceInput());
        findViewById(R.id.btnParsePhrase).setOnClickListener(v -> applyVoiceParse(etVoicePhrase.getText().toString()));
        findViewById(R.id.btnTxAttachReceipt).setOnClickListener(v -> pickReceiptLauncher.launch("image/*"));
        findViewById(R.id.btnSaveTransaction).setOnClickListener(v -> saveTransaction());

        if (getIntent().getBooleanExtra("auto_voice", false)) {
            requestVoiceInput();
        }
    }

    private void loadCustomerSpinner(String preselectId) {
        customers = repo.getDb().getAllCustomers();
        List<String> names = new ArrayList<>();
        int selectIdx = 0;
        for (int i = 0; i < customers.size(); i++) {
            names.add(customers.get(i).name);
            if (preselectId != null && preselectId.equals(customers.get(i).id)) {
                selectIdx = i;
            }
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, names);
        spinnerCustomer.setAdapter(adapter);
        if (!customers.isEmpty()) spinnerCustomer.setSelection(selectIdx);
    }

    private void requestVoiceInput() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            launchSpeechRecognizer();
        } else {
            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO);
        }
    }

    private void launchSpeechRecognizer() {
        try {
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ur-PK");
            intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak e.g. \"Ali ko 500 rupay ka udhaar\"");
            speechLauncher.launch(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Speech recognizer unavailable — type your phrase below!", Toast.LENGTH_LONG).show();
        }
    }

    private void applyVoiceParse(String phrase) {
        VoiceKhataParser.ParsedResult parsed = VoiceKhataParser.parse(phrase);
        if (parsed.amount <= 0) {
            Toast.makeText(this, "Could not detect amount. Try: \"Ali ko 500 udhaar\"", Toast.LENGTH_SHORT).show();
            return;
        }
        entrySource = "VOICE";
        etAmount.setText(String.valueOf((long) parsed.amount));
        etNote.setText(parsed.note);
        typeToggle.check(TransactionEntry.TYPE_PAYMENT.equals(parsed.type)
            ? R.id.btnTypePayment : R.id.btnTypeUdhaar);

        Customer match = repo.getDb().findCustomerByNameFuzzy(parsed.customerName);
        if (match != null) {
            for (int i = 0; i < customers.size(); i++) {
                if (customers.get(i).id.equals(match.id)) {
                    spinnerCustomer.setSelection(i);
                    break;
                }
            }
        }

        cardVoiceConfirm.setVisibility(View.VISIBLE);
        tvVoiceConfirmText.setText("✓ Parsed: "
            + (match != null ? match.name : parsed.customerName)
            + " • " + parsed.type
            + " • " + FormatUtil.money(repo.getSession().getCurrency(), parsed.amount)
            + "\nReview details below and tap Save.");
    }

    private void saveTransaction() {
        if (customers.isEmpty()) {
            Toast.makeText(this, "Add a customer first", Toast.LENGTH_SHORT).show();
            return;
        }
        String rawAmt = String.valueOf(etAmount.getText()).trim();
        double amount;
        try {
            amount = Double.parseDouble(rawAmt);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Enter a valid amount", Toast.LENGTH_SHORT).show();
            return;
        }
        if (amount <= 0) {
            Toast.makeText(this, "Amount must be greater than zero", Toast.LENGTH_SHORT).show();
            return;
        }

        Customer selected = customers.get(spinnerCustomer.getSelectedItemPosition());
        String type = (typeToggle.getCheckedButtonId() == R.id.btnTypePayment)
            ? TransactionEntry.TYPE_PAYMENT : TransactionEntry.TYPE_UDHAAR;

        TransactionEntry tx = new TransactionEntry();
        tx.customerId = selected.id;
        tx.customerName = selected.name;
        tx.type = type;
        tx.amount = amount;
        tx.note = String.valueOf(etNote.getText()).trim();
        tx.receiptUrl = attachedReceiptUrl;
        tx.source = entrySource;
        tx.createdAt = System.currentTimeMillis();

        View btnSave = findViewById(R.id.btnSaveTransaction);
        btnSave.setEnabled(false);
        repo.saveTransaction(tx, new KhataRepository.OnResultCallback() {
            @Override
            public void onSuccess() {
                btnSave.setEnabled(true);
                PopupHelper.showSuccessPopup(
                    AddTransactionActivity.this,
                    "Success",
                    "Transaction Added Successfully!",
                    () -> finish()
                );
            }

            @Override
            public void onError(Exception e) {
                btnSave.setEnabled(true);
                Toast.makeText(AddTransactionActivity.this, "Error saving transaction: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }
}

package com.umair.khatapro.data.remote;

import android.content.Context;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.WriteBatch;
import com.umair.khatapro.data.local.KhataDatabaseHelper;
import com.umair.khatapro.data.local.SessionManager;
import com.umair.khatapro.data.model.Customer;
import com.umair.khatapro.data.model.Expense;
import com.umair.khatapro.data.model.Product;
import com.umair.khatapro.data.model.TransactionEntry;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FirebaseSyncManager {

    public interface SyncCallback {
        void onComplete(boolean success, int syncedCount, String message);
    }

    public static void syncPendingChanges(Context context, SyncCallback callback) {
        SessionManager session = new SessionManager(context);
        KhataDatabaseHelper db = KhataDatabaseHelper.getInstance(context);
        FirebaseUser user = null;
        try {
            user = FirebaseAuth.getInstance().getCurrentUser();
        } catch (Exception ignored) {}

        List<Customer> customers = db.getPendingCustomers();
        List<Product> products = db.getPendingProducts();
        List<TransactionEntry> transactions = db.getPendingTransactions();
        List<Expense> expenses = db.getPendingExpenses();
        int totalPending = customers.size() + products.size() + transactions.size() + expenses.size();

        if (user == null || session.isDemoMode()) {
            if (callback != null) {
                callback.onComplete(false, 0,
                    "Offline/Demo Mode active (" + totalPending + " local items queued). Connect Firebase to sync.");
            }
            return;
        }

        if (totalPending == 0) {
            session.setLastSyncAt(System.currentTimeMillis());
            if (callback != null) callback.onComplete(true, 0, "All records are already synced with Firebase.");
            return;
        }

        try {
            FirebaseFirestore firestore = FirebaseFirestore.getInstance();
            DocumentReference shopRoot = firestore.collection("shops").document(user.getUid());
            WriteBatch batch = firestore.batch();

            Map<String, Object> shopMeta = new HashMap<>();
            shopMeta.put("shopName", session.getShopName());
            shopMeta.put("currency", session.getCurrency());
            shopMeta.put("updatedAt", System.currentTimeMillis());
            batch.set(shopRoot, shopMeta, SetOptions.merge());

            for (Customer c : customers) {
                Map<String, Object> map = new HashMap<>();
                map.put("id", c.id);
                map.put("name", c.name);
                map.put("phone", c.phone);
                map.put("address", c.address);
                map.put("balance", c.balance);
                map.put("lastTransactionAt", c.lastTransactionAt);
                map.put("updatedAt", c.updatedAt);
                batch.set(shopRoot.collection("customers").document(c.id), map, SetOptions.merge());
            }

            for (Product p : products) {
                Map<String, Object> map = new HashMap<>();
                map.put("id", p.id);
                map.put("name", p.name);
                map.put("category", p.category);
                map.put("sku", p.sku);
                map.put("unit", p.unit);
                map.put("purchasePrice", p.purchasePrice);
                map.put("salePrice", p.salePrice);
                map.put("stockQty", p.stockQty);
                map.put("reorderThreshold", p.reorderThreshold);
                map.put("soldLast30Days", p.soldLast30Days);
                map.put("imageUrl", p.imageUrl);
                map.put("updatedAt", p.updatedAt);
                batch.set(shopRoot.collection("products").document(p.id), map, SetOptions.merge());
            }

            for (TransactionEntry t : transactions) {
                Map<String, Object> map = new HashMap<>();
                map.put("id", t.id);
                map.put("customerId", t.customerId);
                map.put("customerName", t.customerName);
                map.put("type", t.type);
                map.put("amount", t.amount);
                map.put("note", t.note);
                map.put("receiptUrl", t.receiptUrl);
                map.put("source", t.source);
                map.put("createdAt", t.createdAt);
                map.put("updatedAt", t.updatedAt);
                batch.set(shopRoot.collection("transactions").document(t.id), map, SetOptions.merge());
            }

            for (Expense e : expenses) {
                Map<String, Object> map = new HashMap<>();
                map.put("id", e.id);
                map.put("title", e.title);
                map.put("category", e.category);
                map.put("amount", e.amount);
                map.put("note", e.note);
                map.put("receiptUrl", e.receiptUrl);
                map.put("createdAt", e.createdAt);
                batch.set(shopRoot.collection("expenses").document(e.id), map, SetOptions.merge());
            }

            batch.commit()
                .addOnSuccessListener(unused -> {
                    db.markAllSynced();
                    session.setLastSyncAt(System.currentTimeMillis());
                    if (callback != null) {
                        callback.onComplete(true, totalPending, "Synced " + totalPending + " records to Firestore!");
                    }
                })
                .addOnFailureListener(e -> {
                    if (callback != null) {
                        callback.onComplete(false, 0, "Sync deferred (offline): " + e.getMessage());
                    }
                });
        } catch (Exception ex) {
            if (callback != null) {
                callback.onComplete(false, 0, "Cloud sync unavailable: " + ex.getMessage());
            }
        }
    }
}

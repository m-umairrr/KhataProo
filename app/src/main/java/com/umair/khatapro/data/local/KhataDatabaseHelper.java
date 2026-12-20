package com.umair.khatapro.data.local;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.umair.khatapro.data.model.Customer;
import com.umair.khatapro.data.model.DashboardSummary;
import com.umair.khatapro.data.model.Expense;
import com.umair.khatapro.data.model.Invoice;
import com.umair.khatapro.data.model.InvoiceItem;
import com.umair.khatapro.data.model.Product;
import com.umair.khatapro.data.model.TransactionEntry;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class KhataDatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "khatapro_offline.db";
    private static final int DB_VERSION = 1;
    private static final long DAY_MS = 24L * 60L * 60L * 1000L;

    private static volatile KhataDatabaseHelper instance;

    public static synchronized KhataDatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new KhataDatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    private KhataDatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE customers (" +
            "id TEXT PRIMARY KEY," +
            "name TEXT NOT NULL," +
            "phone TEXT," +
            "address TEXT," +
            "balance REAL DEFAULT 0," +
            "last_transaction_at INTEGER DEFAULT 0," +
            "updated_at INTEGER DEFAULT 0," +
            "sync_status TEXT DEFAULT 'PENDING')");

        db.execSQL("CREATE TABLE transactions (" +
            "id TEXT PRIMARY KEY," +
            "customer_id TEXT NOT NULL," +
            "customer_name TEXT," +
            "type TEXT NOT NULL," +
            "amount REAL NOT NULL," +
            "note TEXT," +
            "receipt_url TEXT," +
            "source TEXT DEFAULT 'KEYPAD'," +
            "created_at INTEGER NOT NULL," +
            "updated_at INTEGER DEFAULT 0," +
            "sync_status TEXT DEFAULT 'PENDING'," +
            "FOREIGN KEY(customer_id) REFERENCES customers(id) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE products (" +
            "id TEXT PRIMARY KEY," +
            "name TEXT NOT NULL," +
            "category TEXT," +
            "sku TEXT," +
            "unit TEXT DEFAULT 'pcs'," +
            "purchase_price REAL DEFAULT 0," +
            "sale_price REAL DEFAULT 0," +
            "stock_qty INTEGER DEFAULT 0," +
            "reorder_threshold INTEGER DEFAULT 5," +
            "sold_last_30_days REAL DEFAULT 0," +
            "image_url TEXT," +
            "updated_at INTEGER DEFAULT 0," +
            "sync_status TEXT DEFAULT 'PENDING')");

        db.execSQL("CREATE TABLE invoices (" +
            "id TEXT PRIMARY KEY," +
            "invoice_number TEXT NOT NULL," +
            "customer_id TEXT," +
            "customer_name TEXT," +
            "payment_mode TEXT NOT NULL," +
            "subtotal REAL DEFAULT 0," +
            "discount REAL DEFAULT 0," +
            "total REAL DEFAULT 0," +
            "estimated_profit REAL DEFAULT 0," +
            "receipt_url TEXT," +
            "created_at INTEGER NOT NULL," +
            "sync_status TEXT DEFAULT 'PENDING')");

        db.execSQL("CREATE TABLE invoice_items (" +
            "id TEXT PRIMARY KEY," +
            "invoice_id TEXT NOT NULL," +
            "product_id TEXT," +
            "product_name TEXT NOT NULL," +
            "quantity INTEGER NOT NULL," +
            "unit_price REAL NOT NULL," +
            "unit_cost REAL NOT NULL," +
            "line_total REAL NOT NULL," +
            "FOREIGN KEY(invoice_id) REFERENCES invoices(id) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE expenses (" +
            "id TEXT PRIMARY KEY," +
            "title TEXT NOT NULL," +
            "category TEXT NOT NULL," +
            "amount REAL NOT NULL," +
            "note TEXT," +
            "receipt_url TEXT," +
            "created_at INTEGER NOT NULL," +
            "sync_status TEXT DEFAULT 'PENDING')");

        db.execSQL("CREATE INDEX idx_tx_customer ON transactions(customer_id, created_at)");
        db.execSQL("CREATE INDEX idx_inv_created ON invoices(created_at)");
        db.execSQL("CREATE INDEX idx_exp_created ON expenses(created_at)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Future migrations handled cleanly without destroying user data
    }

    public void seedIfEmpty(SessionManager session) {
        if (session.isSeeded()) return;
        if (!getAllCustomers().isEmpty() || !getAllProducts().isEmpty()) {
            session.setSeeded(true);
            return;
        }

        long now = System.currentTimeMillis();
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            // Seed Customers
            insertCustomerInternal(db, "c_ali", "Ali Raza", "0301-5522114", "Street 4, G-9/2", 0, now - 2 * DAY_MS, "SYNCED");
            insertCustomerInternal(db, "c_fatima", "Fatima Bibi", "0333-8844123", "House 12, F-10/1", 0, now - 1 * DAY_MS, "SYNCED");
            insertCustomerInternal(db, "c_usman", "Usman Traders", "0321-7766554", "Sabzi Mandi Rd", 0, now - 18 * DAY_MS, "SYNCED");
            insertCustomerInternal(db, "c_bilal", "Bilal Ahmed", "0345-1122334", "Near Jamia Masjid", 0, now - 5 * DAY_MS, "SYNCED");
            insertCustomerInternal(db, "c_kamran", "Kamran General Store", "0312-9988776", "Blue Area Corner", 0, now - 32 * DAY_MS, "SYNCED");
            insertCustomerInternal(db, "c_sana", "Sana Khan", "0300-4455667", "Block B, Margalla", 0, now - 3 * DAY_MS, "SYNCED");

            // Seed Transactions
            insertTxInternal(db, "t1", "c_ali", "Ali Raza", "UDHAAR", 4500, "Monthly ration & oil", "", "KEYPAD", now - 12 * DAY_MS, "SYNCED");
            insertTxInternal(db, "t2", "c_ali", "Ali Raza", "PAYMENT", 2000, "Cash received", "", "KEYPAD", now - 6 * DAY_MS, "SYNCED");
            insertTxInternal(db, "t3", "c_ali", "Ali Raza", "UDHAAR", 1700, "Tea, sugar & milk pack", "", "VOICE", now - 2 * DAY_MS, "PENDING");

            insertTxInternal(db, "t4", "c_fatima", "Fatima Bibi", "UDHAAR", 3200, "Basmati rice 10kg", "", "KEYPAD", now - 8 * DAY_MS, "SYNCED");
            insertTxInternal(db, "t5", "c_fatima", "Fatima Bibi", "PAYMENT", 3200, "Full settled", "", "KEYPAD", now - 1 * DAY_MS, "SYNCED");

            insertTxInternal(db, "t6", "c_usman", "Usman Traders", "UDHAAR", 18500, "Wholesale ghee cartons", "", "POS", now - 38 * DAY_MS, "SYNCED");
            insertTxInternal(db, "t7", "c_usman", "Usman Traders", "PAYMENT", 4000, "Partial payment", "", "KEYPAD", now - 25 * DAY_MS, "SYNCED");

            insertTxInternal(db, "t8", "c_bilal", "Bilal Ahmed", "UDHAAR", 6800, "Grocery & spices", "", "KEYPAD", now - 10 * DAY_MS, "SYNCED");
            insertTxInternal(db, "t9", "c_bilal", "Bilal Ahmed", "PAYMENT", 1500, "EasyPaisa received", "", "KEYPAD", now - 5 * DAY_MS, "SYNCED");

            insertTxInternal(db, "t10", "c_kamran", "Kamran General Store", "UDHAAR", 22400, "Bulk flour & sugar bags", "", "POS", now - 45 * DAY_MS, "SYNCED");

            insertTxInternal(db, "t11", "c_sana", "Sana Khan", "UDHAAR", 2400, "Household essentials", "", "KEYPAD", now - 3 * DAY_MS, "SYNCED");

            // Recalculate customer balances
            recalcAllBalancesInternal(db);

            // Seed Products (with sales velocity for Smart Stock Prediction)
            insertProductInternal(db, "p1", "Tapal Danedar Tea 900g", "Beverages", "8961001", "pack", 1420, 1580, 4, 8, 28, "SYNCED", now);
            insertProductInternal(db, "p2", "Dalda Cooking Oil 5L", "Cooking Oil", "8961002", "tin", 2650, 2850, 6, 6, 22, "SYNCED", now);
            insertProductInternal(db, "p3", "White Sugar (Chini)", "Staples", "8961003", "kg", 142, 160, 14, 25, 110, "SYNCED", now);
            insertProductInternal(db, "p4", "Super Kernel Basmati Rice", "Staples", "8961004", "kg", 275, 320, 65, 20, 48, "SYNCED", now);
            insertProductInternal(db, "p5", "Olper's Milk Pack 1L", "Dairy", "8961005", "pack", 265, 295, 9, 15, 72, "SYNCED", now);
            insertProductInternal(db, "p6", "Shan Bombay Biryani Masala", "Spices", "8961006", "box", 118, 140, 42, 12, 18, "SYNCED", now);
            insertProductInternal(db, "p7", "Chakki Atta Bag 10kg", "Staples", "8961007", "bag", 1280, 1420, 18, 8, 30, "SYNCED", now);
            insertProductInternal(db, "p8", "Lifebuoy Total Soap", "Personal Care", "8961008", "pcs", 115, 140, 38, 10, 6, "SYNCED", now);
            insertProductInternal(db, "p9", "National Tomato Ketchup", "Condiments", "8961009", "bottle", 320, 380, 26, 8, 3, "SYNCED", now);
            insertProductInternal(db, "p10", "Pepsi 1.5L Bottle", "Beverages", "8961010", "bottle", 175, 210, 5, 12, 42, "SYNCED", now);

            // Seed Last 7 Days Invoices for realistic dashboard & trend chart
            double[] dailySales = {12400, 15800, 11200, 19400, 16500, 22100, 18650};
            for (int i = 0; i < 7; i++) {
                long ts = now - (6 - i) * DAY_MS - (i == 6 ? 2 * 3600_000L : 4 * 3600_000L);
                double sale = dailySales[i];
                double profit = Math.round(sale * 0.16);
                String invId = "inv_seed_" + i;
                ContentValues cv = new ContentValues();
                cv.put("id", invId);
                cv.put("invoice_number", "INV-100" + (i + 1));
                cv.put("customer_id", i % 2 == 0 ? null : "c_ali");
                cv.put("customer_name", i % 2 == 0 ? "Walk-in Customer" : "Ali Raza");
                cv.put("payment_mode", i == 5 ? "UDHAAR" : "CASH");
                cv.put("subtotal", sale);
                cv.put("discount", 0);
                cv.put("total", sale);
                cv.put("estimated_profit", profit);
                cv.put("receipt_url", "");
                cv.put("created_at", ts);
                cv.put("sync_status", "SYNCED");
                db.insert("invoices", null, cv);

                ContentValues item = new ContentValues();
                item.put("id", "ii_seed_" + i);
                item.put("invoice_id", invId);
                item.put("product_id", "p2");
                item.put("product_name", "Daily Counter Sales Bundle");
                item.put("quantity", 1);
                item.put("unit_price", sale);
                item.put("unit_cost", sale - profit);
                item.put("line_total", sale);
                db.insert("invoice_items", null, item);
            }

            // Seed Expenses
            insertExpenseInternal(db, "e1", "Shop Monthly Rent", "Rent", 18000, "December rent paid to landlord", "", now - 10 * DAY_MS, "SYNCED");
            insertExpenseInternal(db, "e2", "IESCO Electricity Bill", "Electricity", 7400, "Meter #44219", "", now - 4 * DAY_MS, "SYNCED");
            insertExpenseInternal(db, "e3", "Loader Rickshaw Delivery", "Transport", 1200, "Wholesale mandi pickup", "", now - 2 * DAY_MS, "SYNCED");
            insertExpenseInternal(db, "e4", "Helper Weekly Advance", "Salary", 3500, "Staff wages", "", now - 1 * DAY_MS, "SYNCED");
            insertExpenseInternal(db, "e5", "Shopping Bags & Packing", "Supplies", 850, "Polythene rolls & tape", "", now - 3600_000L, "PENDING");
            insertExpenseInternal(db, "e6", "Chai & Counter Tea", "Other", 300, "Daily shop tea", "", now - 1800_000L, "PENDING");

            db.setTransactionSuccessful();
            session.setSeeded(true);
        } finally {
            db.endTransaction();
        }
    }

    private void insertCustomerInternal(SQLiteDatabase db, String id, String name, String phone,
                                        String address, double balance, long lastTx, String sync) {
        ContentValues cv = new ContentValues();
        cv.put("id", id);
        cv.put("name", name);
        cv.put("phone", phone);
        cv.put("address", address);
        cv.put("balance", balance);
        cv.put("last_transaction_at", lastTx);
        cv.put("updated_at", System.currentTimeMillis());
        cv.put("sync_status", sync);
        db.insert("customers", null, cv);
    }

    private void insertTxInternal(SQLiteDatabase db, String id, String custId, String custName,
                                  String type, double amount, String note, String receiptUrl,
                                  String source, long createdAt, String sync) {
        ContentValues cv = new ContentValues();
        cv.put("id", id);
        cv.put("customer_id", custId);
        cv.put("customer_name", custName);
        cv.put("type", type);
        cv.put("amount", amount);
        cv.put("note", note);
        cv.put("receipt_url", receiptUrl);
        cv.put("source", source);
        cv.put("created_at", createdAt);
        cv.put("updated_at", createdAt);
        cv.put("sync_status", sync);
        db.insert("transactions", null, cv);
    }

    private void insertProductInternal(SQLiteDatabase db, String id, String name, String category,
                                       String sku, String unit, double purchase, double sale,
                                       int stock, int reorder, double sold30, String sync, long now) {
        ContentValues cv = new ContentValues();
        cv.put("id", id);
        cv.put("name", name);
        cv.put("category", category);
        cv.put("sku", sku);
        cv.put("unit", unit);
        cv.put("purchase_price", purchase);
        cv.put("sale_price", sale);
        cv.put("stock_qty", stock);
        cv.put("reorder_threshold", reorder);
        cv.put("sold_last_30_days", sold30);
        cv.put("image_url", "");
        cv.put("updated_at", now);
        cv.put("sync_status", sync);
        db.insert("products", null, cv);
    }

    private void insertExpenseInternal(SQLiteDatabase db, String id, String title, String category,
                                       double amount, String note, String receiptUrl, long createdAt, String sync) {
        ContentValues cv = new ContentValues();
        cv.put("id", id);
        cv.put("title", title);
        cv.put("category", category);
        cv.put("amount", amount);
        cv.put("note", note);
        cv.put("receipt_url", receiptUrl);
        cv.put("created_at", createdAt);
        cv.put("sync_status", sync);
        db.insert("expenses", null, cv);
    }

    private void recalcAllBalancesInternal(SQLiteDatabase db) {
        Cursor c = db.rawQuery("SELECT id FROM customers", null);
        while (c.moveToNext()) {
            recalcCustomerBalanceInternal(db, c.getString(0));
        }
        c.close();
    }

    private void recalcCustomerBalanceInternal(SQLiteDatabase db, String customerId) {
        double udhaar = 0;
        double payment = 0;
        long lastTx = 0;
        Cursor cur = db.rawQuery(
            "SELECT type, amount, created_at FROM transactions WHERE customer_id = ?",
            new String[]{customerId}
        );
        while (cur.moveToNext()) {
            String t = cur.getString(0);
            double amt = cur.getDouble(1);
            long ts = cur.getLong(2);
            if ("UDHAAR".equals(t)) udhaar += amt;
            else payment += amt;
            if (ts > lastTx) lastTx = ts;
        }
        cur.close();

        ContentValues cv = new ContentValues();
        cv.put("balance", udhaar - payment);
        if (lastTx > 0) cv.put("last_transaction_at", lastTx);
        db.update("customers", cv, "id = ?", new String[]{customerId});
    }

    // ---------- CUSTOMERS ----------

    public synchronized Customer upsertCustomer(Customer customer) {
        if (customer.id == null || customer.id.isEmpty()) {
            customer.id = "c_" + UUID.randomUUID().toString().substring(0, 8);
        }
        long now = System.currentTimeMillis();
        customer.updatedAt = now;
        if (customer.syncStatus == null) customer.syncStatus = "PENDING";

        ContentValues cv = new ContentValues();
        cv.put("id", customer.id);
        cv.put("name", customer.name.trim());
        cv.put("phone", customer.phone != null ? customer.phone.trim() : "");
        cv.put("address", customer.address != null ? customer.address.trim() : "");
        cv.put("balance", customer.balance);
        cv.put("last_transaction_at", customer.lastTransactionAt > 0 ? customer.lastTransactionAt : now);
        cv.put("updated_at", now);
        cv.put("sync_status", customer.syncStatus);
        getWritableDatabase().insertWithOnConflict("customers", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
        return customer;
    }

    public synchronized void deleteCustomer(String customerId) {
        getWritableDatabase().delete("customers", "id = ?", new String[]{customerId});
    }

    public Customer getCustomerById(String id) {
        Cursor c = getReadableDatabase().rawQuery("SELECT * FROM customers WHERE id = ?", new String[]{id});
        Customer customer = null;
        if (c.moveToFirst()) {
            customer = readCustomer(c);
            attachRiskMetrics(customer);
        }
        c.close();
        return customer;
    }

    public Customer findCustomerByNameFuzzy(String query) {
        if (query == null || query.trim().isEmpty()) return null;
        String q = query.trim().toLowerCase(Locale.ROOT);
        List<Customer> all = getAllCustomers();
        for (Customer c : all) {
            if (c.name.toLowerCase(Locale.ROOT).equals(q)) return c;
        }
        for (Customer c : all) {
            if (c.name.toLowerCase(Locale.ROOT).contains(q) || q.contains(c.name.split(" ")[0].toLowerCase(Locale.ROOT))) {
                return c;
            }
        }
        return null;
    }

    public List<Customer> getAllCustomers() {
        List<Customer> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
            "SELECT * FROM customers ORDER BY last_transaction_at DESC, name ASC", null
        );
        while (c.moveToNext()) {
            Customer customer = readCustomer(c);
            attachRiskMetrics(customer);
            list.add(customer);
        }
        c.close();
        return list;
    }

    private Customer readCustomer(Cursor c) {
        return new Customer(
            c.getString(c.getColumnIndexOrThrow("id")),
            c.getString(c.getColumnIndexOrThrow("name")),
            c.getString(c.getColumnIndexOrThrow("phone")),
            c.getString(c.getColumnIndexOrThrow("address")),
            c.getDouble(c.getColumnIndexOrThrow("balance")),
            c.getLong(c.getColumnIndexOrThrow("last_transaction_at")),
            c.getLong(c.getColumnIndexOrThrow("updated_at")),
            c.getString(c.getColumnIndexOrThrow("sync_status"))
        );
    }

    private void attachRiskMetrics(Customer customer) {
        if (customer.balance <= 0) {
            customer.riskLevel = "LOW";
            customer.daysSinceLastPayment = 0;
            return;
        }
        long now = System.currentTimeMillis();
        long lastPayment = 0;
        long oldestTx = now;
        double totalUdhaar = 0;
        double totalPayment = 0;

        Cursor cur = getReadableDatabase().rawQuery(
            "SELECT type, amount, created_at FROM transactions WHERE customer_id = ?",
            new String[]{customer.id}
        );
        while (cur.moveToNext()) {
            String type = cur.getString(0);
            double amt = cur.getDouble(1);
            long ts = cur.getLong(2);
            if (ts < oldestTx) oldestTx = ts;
            if ("PAYMENT".equals(type)) {
                totalPayment += amt;
                if (ts > lastPayment) lastPayment = ts;
            } else {
                totalUdhaar += amt;
            }
        }
        cur.close();

        long reference = lastPayment > 0 ? lastPayment : oldestTx;
        int days = (int) Math.max(0, (now - reference) / DAY_MS);
        customer.daysSinceLastPayment = days;
        double repayRatio = totalUdhaar > 0 ? (totalPayment / totalUdhaar) : 1.0;

        if (days >= 21 || (customer.balance >= 10000 && repayRatio < 0.30)) {
            customer.riskLevel = "HIGH";
        } else if (days >= 10 || (customer.balance >= 5000 && repayRatio < 0.50)) {
            customer.riskLevel = "MEDIUM";
        } else {
            customer.riskLevel = "LOW";
        }
    }

    // ---------- TRANSACTIONS ----------

    public synchronized TransactionEntry addTransaction(TransactionEntry tx) {
        if (tx.id == null || tx.id.isEmpty()) {
            tx.id = "tx_" + UUID.randomUUID().toString().substring(0, 8);
        }
        long now = System.currentTimeMillis();
        if (tx.createdAt <= 0) tx.createdAt = now;
        tx.updatedAt = now;
        if (tx.syncStatus == null) tx.syncStatus = "PENDING";

        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues cv = new ContentValues();
            cv.put("id", tx.id);
            cv.put("customer_id", tx.customerId);
            cv.put("customer_name", tx.customerName != null ? tx.customerName : "");
            cv.put("type", tx.type);
            cv.put("amount", tx.amount);
            cv.put("note", tx.note != null ? tx.note : "");
            cv.put("receipt_url", tx.receiptUrl != null ? tx.receiptUrl : "");
            cv.put("source", tx.source != null ? tx.source : "KEYPAD");
            cv.put("created_at", tx.createdAt);
            cv.put("updated_at", tx.updatedAt);
            cv.put("sync_status", tx.syncStatus);
            db.insertWithOnConflict("transactions", null, cv, SQLiteDatabase.CONFLICT_REPLACE);

            recalcCustomerBalanceInternal(db, tx.customerId);
            ContentValues cUpdate = new ContentValues();
            cUpdate.put("sync_status", "PENDING");
            cUpdate.put("updated_at", now);
            db.update("customers", cUpdate, "id = ?", new String[]{tx.customerId});

            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return tx;
    }

    public synchronized void deleteTransaction(String txId, String customerId) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete("transactions", "id = ?", new String[]{txId});
            recalcCustomerBalanceInternal(db, customerId);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public List<TransactionEntry> getTransactionsForCustomer(String customerId) {
        List<TransactionEntry> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
            "SELECT * FROM transactions WHERE customer_id = ? ORDER BY created_at ASC",
            new String[]{customerId}
        );
        double running = 0;
        while (c.moveToNext()) {
            TransactionEntry tx = new TransactionEntry(
                c.getString(c.getColumnIndexOrThrow("id")),
                c.getString(c.getColumnIndexOrThrow("customer_id")),
                c.getString(c.getColumnIndexOrThrow("customer_name")),
                c.getString(c.getColumnIndexOrThrow("type")),
                c.getDouble(c.getColumnIndexOrThrow("amount")),
                c.getString(c.getColumnIndexOrThrow("note")),
                c.getString(c.getColumnIndexOrThrow("receipt_url")),
                c.getString(c.getColumnIndexOrThrow("source")),
                c.getLong(c.getColumnIndexOrThrow("created_at")),
                c.getLong(c.getColumnIndexOrThrow("updated_at")),
                c.getString(c.getColumnIndexOrThrow("sync_status"))
            );
            running += tx.isUdhaar() ? tx.amount : -tx.amount;
            tx.runningBalance = running;
            list.add(tx);
        }
        c.close();
        Collections.reverse(list); // newest first in UI
        return list;
    }

    public List<TransactionEntry> getRecentTransactions(int limit) {
        List<TransactionEntry> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
            "SELECT * FROM transactions ORDER BY created_at DESC LIMIT ?",
            new String[]{String.valueOf(limit)}
        );
        while (c.moveToNext()) {
            list.add(new TransactionEntry(
                c.getString(c.getColumnIndexOrThrow("id")),
                c.getString(c.getColumnIndexOrThrow("customer_id")),
                c.getString(c.getColumnIndexOrThrow("customer_name")),
                c.getString(c.getColumnIndexOrThrow("type")),
                c.getDouble(c.getColumnIndexOrThrow("amount")),
                c.getString(c.getColumnIndexOrThrow("note")),
                c.getString(c.getColumnIndexOrThrow("receipt_url")),
                c.getString(c.getColumnIndexOrThrow("source")),
                c.getLong(c.getColumnIndexOrThrow("created_at")),
                c.getLong(c.getColumnIndexOrThrow("updated_at")),
                c.getString(c.getColumnIndexOrThrow("sync_status"))
            ));
        }
        c.close();
        return list;
    }

    // ---------- PRODUCTS ----------

    public synchronized Product upsertProduct(Product p) {
        if (p.id == null || p.id.isEmpty()) {
            p.id = "p_" + UUID.randomUUID().toString().substring(0, 8);
        }
        p.updatedAt = System.currentTimeMillis();
        if (p.syncStatus == null) p.syncStatus = "PENDING";

        ContentValues cv = new ContentValues();
        cv.put("id", p.id);
        cv.put("name", p.name.trim());
        cv.put("category", p.category != null ? p.category : "General");
        cv.put("sku", p.sku != null ? p.sku.trim() : "");
        cv.put("unit", p.unit != null ? p.unit : "pcs");
        cv.put("purchase_price", p.purchasePrice);
        cv.put("sale_price", p.salePrice);
        cv.put("stock_qty", p.stockQty);
        cv.put("reorder_threshold", p.reorderThreshold);
        cv.put("sold_last_30_days", p.soldLast30Days);
        cv.put("image_url", p.imageUrl != null ? p.imageUrl : "");
        cv.put("updated_at", p.updatedAt);
        cv.put("sync_status", p.syncStatus);
        getWritableDatabase().insertWithOnConflict("products", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
        return p;
    }

    public synchronized void deleteProduct(String id) {
        getWritableDatabase().delete("products", "id = ?", new String[]{id});
    }

    public Product getProductById(String id) {
        Cursor c = getReadableDatabase().rawQuery("SELECT * FROM products WHERE id = ?", new String[]{id});
        Product p = null;
        if (c.moveToFirst()) p = readProduct(c);
        c.close();
        return p;
    }

    public List<Product> getAllProducts() {
        List<Product> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT * FROM products ORDER BY name ASC", null);
        while (c.moveToNext()) list.add(readProduct(c));
        c.close();
        return list;
    }

    private Product readProduct(Cursor c) {
        return new Product(
            c.getString(c.getColumnIndexOrThrow("id")),
            c.getString(c.getColumnIndexOrThrow("name")),
            c.getString(c.getColumnIndexOrThrow("category")),
            c.getString(c.getColumnIndexOrThrow("sku")),
            c.getString(c.getColumnIndexOrThrow("unit")),
            c.getDouble(c.getColumnIndexOrThrow("purchase_price")),
            c.getDouble(c.getColumnIndexOrThrow("sale_price")),
            c.getInt(c.getColumnIndexOrThrow("stock_qty")),
            c.getInt(c.getColumnIndexOrThrow("reorder_threshold")),
            c.getDouble(c.getColumnIndexOrThrow("sold_last_30_days")),
            c.getString(c.getColumnIndexOrThrow("image_url")),
            c.getLong(c.getColumnIndexOrThrow("updated_at")),
            c.getString(c.getColumnIndexOrThrow("sync_status"))
        );
    }

    // ---------- INVOICES / POS ----------

    public synchronized Invoice saveInvoiceAndDeductStock(Invoice invoice) {
        if (invoice.id == null || invoice.id.isEmpty()) {
            invoice.id = "inv_" + UUID.randomUUID().toString().substring(0, 8);
        }
        if (invoice.invoiceNumber == null || invoice.invoiceNumber.isEmpty()) {
            invoice.invoiceNumber = "INV-" + (1000 + getInvoiceCount() + 1);
        }
        long now = System.currentTimeMillis();
        if (invoice.createdAt <= 0) invoice.createdAt = now;
        invoice.syncStatus = "PENDING";

        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            double profit = 0;
            for (InvoiceItem item : invoice.items) {
                profit += (item.unitPrice - item.unitCost) * item.quantity;
            }
            profit = Math.max(0, profit - invoice.discount);
            invoice.estimatedProfit = profit;

            ContentValues cv = new ContentValues();
            cv.put("id", invoice.id);
            cv.put("invoice_number", invoice.invoiceNumber);
            cv.put("customer_id", invoice.customerId);
            cv.put("customer_name", invoice.customerName != null ? invoice.customerName : "Walk-in Customer");
            cv.put("payment_mode", invoice.paymentMode);
            cv.put("subtotal", invoice.subtotal);
            cv.put("discount", invoice.discount);
            cv.put("total", invoice.total);
            cv.put("estimated_profit", invoice.estimatedProfit);
            cv.put("receipt_url", invoice.receiptUrl != null ? invoice.receiptUrl : "");
            cv.put("created_at", invoice.createdAt);
            cv.put("sync_status", invoice.syncStatus);
            db.insert("invoices", null, cv);

            for (InvoiceItem item : invoice.items) {
                item.id = "ii_" + UUID.randomUUID().toString().substring(0, 8);
                item.invoiceId = invoice.id;
                ContentValues iv = new ContentValues();
                iv.put("id", item.id);
                iv.put("invoice_id", invoice.id);
                iv.put("product_id", item.productId);
                iv.put("product_name", item.productName);
                iv.put("quantity", item.quantity);
                iv.put("unit_price", item.unitPrice);
                iv.put("unit_cost", item.unitCost);
                iv.put("line_total", item.lineTotal);
                db.insert("invoice_items", null, iv);

                if (item.productId != null && !item.productId.isEmpty()) {
                    db.execSQL(
                        "UPDATE products SET stock_qty = MAX(0, stock_qty - ?), sold_last_30_days = sold_last_30_days + ?, updated_at = ?, sync_status = 'PENDING' WHERE id = ?",
                        new Object[]{item.quantity, item.quantity, now, item.productId}
                    );
                }
            }

            if ("UDHAAR".equalsIgnoreCase(invoice.paymentMode) && invoice.customerId != null && !invoice.customerId.isEmpty()) {
                insertTxInternal(
                    db,
                    "tx_" + UUID.randomUUID().toString().substring(0, 8),
                    invoice.customerId,
                    invoice.customerName,
                    TransactionEntry.TYPE_UDHAAR,
                    invoice.total,
                    "POS Bill " + invoice.invoiceNumber,
                    invoice.receiptUrl != null ? invoice.receiptUrl : "",
                    "POS",
                    now,
                    "PENDING"
                );
                recalcCustomerBalanceInternal(db, invoice.customerId);
            }

            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return invoice;
    }

    private int getInvoiceCount() {
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM invoices", null);
        int count = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return count;
    }

    // ---------- EXPENSES ----------

    public synchronized Expense addExpense(Expense expense) {
        if (expense.id == null || expense.id.isEmpty()) {
            expense.id = "exp_" + UUID.randomUUID().toString().substring(0, 8);
        }
        if (expense.createdAt <= 0) expense.createdAt = System.currentTimeMillis();
        if (expense.syncStatus == null) expense.syncStatus = "PENDING";

        ContentValues cv = new ContentValues();
        cv.put("id", expense.id);
        cv.put("title", expense.title.trim());
        cv.put("category", expense.category);
        cv.put("amount", expense.amount);
        cv.put("note", expense.note != null ? expense.note : "");
        cv.put("receipt_url", expense.receiptUrl != null ? expense.receiptUrl : "");
        cv.put("created_at", expense.createdAt);
        cv.put("sync_status", expense.syncStatus);
        getWritableDatabase().insertWithOnConflict("expenses", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
        return expense;
    }

    public synchronized void deleteExpense(String id) {
        getWritableDatabase().delete("expenses", "id = ?", new String[]{id});
    }

    public List<Expense> getAllExpenses() {
        List<Expense> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT * FROM expenses ORDER BY created_at DESC", null);
        while (c.moveToNext()) {
            list.add(new Expense(
                c.getString(c.getColumnIndexOrThrow("id")),
                c.getString(c.getColumnIndexOrThrow("title")),
                c.getString(c.getColumnIndexOrThrow("category")),
                c.getDouble(c.getColumnIndexOrThrow("amount")),
                c.getString(c.getColumnIndexOrThrow("note")),
                c.getString(c.getColumnIndexOrThrow("receipt_url")),
                c.getLong(c.getColumnIndexOrThrow("created_at")),
                c.getString(c.getColumnIndexOrThrow("sync_status"))
            ));
        }
        c.close();
        return list;
    }

    // ---------- DASHBOARD & ANALYTICS ----------

    public DashboardSummary getDashboardSummary() {
        DashboardSummary summary = new DashboardSummary();
        List<Customer> customers = getAllCustomers();
        summary.totalCustomers = customers.size();

        for (Customer c : customers) {
            if (c.balance > 0) summary.totalUdhaarReceivable += c.balance;
            else summary.totalAdvancePayable += Math.abs(c.balance);
            if ("HIGH".equals(c.riskLevel)) summary.highRiskCount++;
        }

        List<Customer> debtors = new ArrayList<>();
        for (Customer c : customers) {
            if (c.balance > 0) debtors.add(c);
        }
        debtors.sort((a, b) -> Double.compare(b.balance, a.balance));
        summary.topDebtors = debtors.subList(0, Math.min(5, debtors.size()));

        List<Product> products = getAllProducts();
        for (Product p : products) {
            summary.totalStockValue += p.getStockValue();
            if (p.isLowStock()) {
                summary.lowStockCount++;
                summary.lowStockProducts.add(p);
            }
            if (p.soldLast30Days <= 8 && p.stockQty >= 15) {
                summary.slowMovingProducts.add(p);
            }
        }
        summary.lowStockProducts.sort(Comparator.comparingInt(Product::getEstimatedDaysToStockout));

        long startOfToday = getStartOfDay(System.currentTimeMillis());
        long startOfMonth = startOfToday - 29 * DAY_MS;

        SQLiteDatabase db = getReadableDatabase();
        Cursor invCur = db.rawQuery("SELECT total, estimated_profit, created_at FROM invoices WHERE created_at >= ?",
            new String[]{String.valueOf(startOfMonth)});
        while (invCur.moveToNext()) {
            double total = invCur.getDouble(0);
            double profit = invCur.getDouble(1);
            long ts = invCur.getLong(2);
            summary.monthSales += total;
            summary.monthProfit += profit;
            if (ts >= startOfToday) {
                summary.todaySales += total;
                summary.todayProfit += profit;
            }
            int daysAgo = (int) ((startOfToday - getStartOfDay(ts)) / DAY_MS);
            if (daysAgo >= 0 && daysAgo < 7) {
                summary.last7DaysSales[6 - daysAgo] += (float) total;
            }
        }
        invCur.close();

        Map<String, Double> catTotals = new LinkedHashMap<>();
        Cursor expCur = db.rawQuery("SELECT category, amount, created_at FROM expenses WHERE created_at >= ?",
            new String[]{String.valueOf(startOfMonth)});
        while (expCur.moveToNext()) {
            String cat = expCur.getString(0);
            double amt = expCur.getDouble(1);
            long ts = expCur.getLong(2);
            summary.monthExpenses += amt;
            catTotals.put(cat, catTotals.getOrDefault(cat, 0.0) + amt);
            if (ts >= startOfToday) {
                summary.todayExpenses += amt;
            }
            int daysAgo = (int) ((startOfToday - getStartOfDay(ts)) / DAY_MS);
            if (daysAgo >= 0 && daysAgo < 7) {
                summary.last7DaysExpenses[6 - daysAgo] += (float) amt;
            }
        }
        expCur.close();
        summary.expensesByCategory = catTotals;
        summary.todayProfit = summary.todayProfit - summary.todayExpenses;
        summary.monthProfit = summary.monthProfit - summary.monthExpenses;

        SimpleDateFormat dayFmt = new SimpleDateFormat("EEE", Locale.getDefault());
        for (int i = 0; i < 7; i++) {
            long dayTs = startOfToday - (6 - i) * DAY_MS;
            summary.last7DaysLabels[i] = dayFmt.format(new Date(dayTs));
        }

        summary.pendingSyncCount = countPendingSync();
        return summary;
    }

    private long getStartOfDay(long ts) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(ts);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    // ---------- SYNC HELPERS ----------

    public int countPendingSync() {
        int count = 0;
        SQLiteDatabase db = getReadableDatabase();
        String[] tables = {"customers", "transactions", "products", "invoices", "expenses"};
        for (String table : tables) {
            Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + table + " WHERE sync_status != 'SYNCED'", null);
            if (c.moveToFirst()) count += c.getInt(0);
            c.close();
        }
        return count;
    }

    public synchronized void markTableSynced(String table, String id) {
        ContentValues cv = new ContentValues();
        cv.put("sync_status", "SYNCED");
        getWritableDatabase().update(table, cv, "id = ?", new String[]{id});
    }

    public synchronized void markAllSynced() {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("sync_status", "SYNCED");
        String[] tables = {"customers", "transactions", "products", "invoices", "expenses"};
        for (String t : tables) {
            db.update(t, cv, "sync_status != 'SYNCED'", null);
        }
    }

    public List<Customer> getPendingCustomers() {
        List<Customer> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT * FROM customers WHERE sync_status != 'SYNCED'", null);
        while (c.moveToNext()) list.add(readCustomer(c));
        c.close();
        return list;
    }

    public List<Product> getPendingProducts() {
        List<Product> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT * FROM products WHERE sync_status != 'SYNCED'", null);
        while (c.moveToNext()) list.add(readProduct(c));
        c.close();
        return list;
    }

    public List<TransactionEntry> getPendingTransactions() {
        List<TransactionEntry> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT * FROM transactions WHERE sync_status != 'SYNCED'", null);
        while (c.moveToNext()) {
            list.add(new TransactionEntry(
                c.getString(c.getColumnIndexOrThrow("id")),
                c.getString(c.getColumnIndexOrThrow("customer_id")),
                c.getString(c.getColumnIndexOrThrow("customer_name")),
                c.getString(c.getColumnIndexOrThrow("type")),
                c.getDouble(c.getColumnIndexOrThrow("amount")),
                c.getString(c.getColumnIndexOrThrow("note")),
                c.getString(c.getColumnIndexOrThrow("receipt_url")),
                c.getString(c.getColumnIndexOrThrow("source")),
                c.getLong(c.getColumnIndexOrThrow("created_at")),
                c.getLong(c.getColumnIndexOrThrow("updated_at")),
                c.getString(c.getColumnIndexOrThrow("sync_status"))
            ));
        }
        c.close();
        return list;
    }

    public List<Expense> getPendingExpenses() {
        List<Expense> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT * FROM expenses WHERE sync_status != 'SYNCED'", null);
        while (c.moveToNext()) {
            list.add(new Expense(
                c.getString(c.getColumnIndexOrThrow("id")),
                c.getString(c.getColumnIndexOrThrow("title")),
                c.getString(c.getColumnIndexOrThrow("category")),
                c.getDouble(c.getColumnIndexOrThrow("amount")),
                c.getString(c.getColumnIndexOrThrow("note")),
                c.getString(c.getColumnIndexOrThrow("receipt_url")),
                c.getLong(c.getColumnIndexOrThrow("created_at")),
                c.getString(c.getColumnIndexOrThrow("sync_status"))
            ));
        }
        c.close();
        return list;
    }

    // ---------- JSON BACKUP / RESTORE FOR FIREBASE STORAGE ----------

    public String exportDatabaseJson() {
        Gson gson = new Gson();
        JsonObject root = new JsonObject();
        root.addProperty("version", DB_VERSION);
        root.addProperty("exportedAt", System.currentTimeMillis());
        root.add("customers", gson.toJsonTree(getAllCustomers()));
        root.add("transactions", gson.toJsonTree(getRecentTransactions(2000)));
        root.add("products", gson.toJsonTree(getAllProducts()));
        root.add("expenses", gson.toJsonTree(getAllExpenses()));
        return gson.toJson(root);
    }

    public synchronized boolean restoreDatabaseJson(String json) {
        try {
            Gson gson = new Gson();
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            SQLiteDatabase db = getWritableDatabase();
            db.beginTransaction();
            try {
                if (root.has("customers")) {
                    JsonArray arr = root.getAsJsonArray("customers");
                    for (JsonElement el : arr) {
                        Customer c = gson.fromJson(el, Customer.class);
                        c.syncStatus = "SYNCED";
                        insertCustomerInternal(db, c.id, c.name, c.phone, c.address, c.balance, c.lastTransactionAt, "SYNCED");
                    }
                }
                if (root.has("transactions")) {
                    JsonArray arr = root.getAsJsonArray("transactions");
                    for (JsonElement el : arr) {
                        TransactionEntry t = gson.fromJson(el, TransactionEntry.class);
                        insertTxInternal(db, t.id, t.customerId, t.customerName, t.type, t.amount, t.note, t.receiptUrl, t.source, t.createdAt, "SYNCED");
                    }
                }
                if (root.has("products")) {
                    JsonArray arr = root.getAsJsonArray("products");
                    for (JsonElement el : arr) {
                        Product p = gson.fromJson(el, Product.class);
                        insertProductInternal(db, p.id, p.name, p.category, p.sku, p.unit,
                            p.purchasePrice, p.salePrice, p.stockQty, p.reorderThreshold, p.soldLast30Days, "SYNCED", p.updatedAt);
                    }
                }
                if (root.has("expenses")) {
                    JsonArray arr = root.getAsJsonArray("expenses");
                    for (JsonElement el : arr) {
                        Expense e = gson.fromJson(el, Expense.class);
                        insertExpenseInternal(db, e.id, e.title, e.category, e.amount, e.note, e.receiptUrl, e.createdAt, "SYNCED");
                    }
                }
                recalcAllBalancesInternal(db);
                db.setTransactionSuccessful();
                return true;
            } finally {
                db.endTransaction();
            }
        } catch (Exception e) {
            return false;
        }
    }
}

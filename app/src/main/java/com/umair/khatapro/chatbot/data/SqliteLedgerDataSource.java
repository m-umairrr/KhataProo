package com.umair.khatapro.chatbot.data;

import android.content.Context;
import com.umair.khatapro.data.local.KhataDatabaseHelper;
import com.umair.khatapro.data.local.SessionManager;
import com.umair.khatapro.data.model.Customer;
import com.umair.khatapro.data.model.DashboardSummary;
import com.umair.khatapro.data.model.Expense;
import com.umair.khatapro.data.model.Product;
import com.umair.khatapro.data.model.TransactionEntry;
import java.util.List;

/**
 * Production read-only adapter backed by KhataPro's offline SQLite database.
 */
public class SqliteLedgerDataSource implements LedgerDataSource {

    private final KhataDatabaseHelper db;
    private final SessionManager session;

    public SqliteLedgerDataSource(Context context) {
        this.db = KhataDatabaseHelper.getInstance(context.getApplicationContext());
        this.session = new SessionManager(context.getApplicationContext());
    }

    @Override
    public DashboardSummary getDashboardSummary() {
        return db.getDashboardSummary();
    }

    @Override
    public List<Customer> getAllCustomers() {
        return db.getAllCustomers();
    }

    @Override
    public List<TransactionEntry> getTransactionsForCustomer(String customerId) {
        return db.getTransactionsForCustomer(customerId);
    }

    @Override
    public List<Product> getAllProducts() {
        return db.getAllProducts();
    }

    @Override
    public List<Expense> getAllExpenses() {
        return db.getAllExpenses();
    }

    @Override
    public String getShopName() {
        return session.getShopName();
    }

    @Override
    public String getCurrency() {
        return session.getCurrency();
    }
}

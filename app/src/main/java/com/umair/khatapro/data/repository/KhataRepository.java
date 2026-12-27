package com.umair.khatapro.data.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.umair.khatapro.data.local.KhataDatabaseHelper;
import com.umair.khatapro.data.local.SessionManager;
import com.umair.khatapro.data.model.Customer;
import com.umair.khatapro.data.model.DashboardSummary;
import com.umair.khatapro.data.model.Expense;
import com.umair.khatapro.data.model.Invoice;
import com.umair.khatapro.data.model.Product;
import com.umair.khatapro.data.model.TransactionEntry;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class KhataRepository {
    private static volatile KhataRepository instance;

    public interface OnResultCallback {
        void onSuccess();
        void onError(Exception e);
    }

    private final KhataDatabaseHelper db;
    private final SessionManager session;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private final MutableLiveData<DashboardSummary> summaryLive = new MutableLiveData<>();
    private final MutableLiveData<List<Customer>> customersLive = new MutableLiveData<>();
    private final MutableLiveData<List<Product>> productsLive = new MutableLiveData<>();
    private final MutableLiveData<List<Expense>> expensesLive = new MutableLiveData<>();

    public static synchronized KhataRepository getInstance(Context context) {
        if (instance == null) {
            instance = new KhataRepository(context.getApplicationContext());
        }
        return instance;
    }

    private KhataRepository(Context context) {
        this.db = KhataDatabaseHelper.getInstance(context);
        this.session = new SessionManager(context);
        db.seedIfEmpty(session);
        refreshAll();
    }

    public KhataDatabaseHelper getDb() {
        return db;
    }

    public SessionManager getSession() {
        return session;
    }

    public LiveData<DashboardSummary> getSummary() {
        return summaryLive;
    }

    public LiveData<List<Customer>> getCustomers() {
        return customersLive;
    }

    public LiveData<List<Product>> getProducts() {
        return productsLive;
    }

    public LiveData<List<Expense>> getExpenses() {
        return expensesLive;
    }

    public void refreshAll() {
        executor.execute(() -> {
            summaryLive.postValue(db.getDashboardSummary());
            customersLive.postValue(db.getAllCustomers());
            productsLive.postValue(db.getAllProducts());
            expensesLive.postValue(db.getAllExpenses());
        });
    }

    public void saveCustomer(Customer c) {
        saveCustomer(c, null);
    }

    public void saveCustomer(Customer c, @Nullable OnResultCallback callback) {
        executor.execute(() -> {
            try {
                db.upsertCustomer(c);
                customersLive.postValue(db.getAllCustomers());
                summaryLive.postValue(db.getDashboardSummary());
                if (callback != null) mainHandler.post(callback::onSuccess);
            } catch (Exception e) {
                if (callback != null) mainHandler.post(() -> callback.onError(e));
            }
        });
    }

    public void deleteCustomer(String id) {
        deleteCustomer(id, null);
    }

    public void deleteCustomer(String id, @Nullable OnResultCallback callback) {
        executor.execute(() -> {
            try {
                db.deleteCustomer(id);
                customersLive.postValue(db.getAllCustomers());
                summaryLive.postValue(db.getDashboardSummary());
                if (callback != null) mainHandler.post(callback::onSuccess);
            } catch (Exception e) {
                if (callback != null) mainHandler.post(() -> callback.onError(e));
            }
        });
    }

    public void saveTransaction(TransactionEntry tx) {
        saveTransaction(tx, null);
    }

    public void saveTransaction(TransactionEntry tx, @Nullable OnResultCallback callback) {
        executor.execute(() -> {
            try {
                db.addTransaction(tx);
                customersLive.postValue(db.getAllCustomers());
                summaryLive.postValue(db.getDashboardSummary());
                if (callback != null) mainHandler.post(callback::onSuccess);
            } catch (Exception e) {
                if (callback != null) mainHandler.post(() -> callback.onError(e));
            }
        });
    }

    public void deleteTransaction(String txId, String customerId, @Nullable OnResultCallback callback) {
        executor.execute(() -> {
            try {
                db.deleteTransaction(txId, customerId);
                customersLive.postValue(db.getAllCustomers());
                summaryLive.postValue(db.getDashboardSummary());
                if (callback != null) mainHandler.post(callback::onSuccess);
            } catch (Exception e) {
                if (callback != null) mainHandler.post(() -> callback.onError(e));
            }
        });
    }

    public void saveProduct(Product p) {
        saveProduct(p, null);
    }

    public void saveProduct(Product p, @Nullable OnResultCallback callback) {
        executor.execute(() -> {
            try {
                db.upsertProduct(p);
                productsLive.postValue(db.getAllProducts());
                summaryLive.postValue(db.getDashboardSummary());
                if (callback != null) mainHandler.post(callback::onSuccess);
            } catch (Exception e) {
                if (callback != null) mainHandler.post(() -> callback.onError(e));
            }
        });
    }

    public void deleteProduct(String id) {
        deleteProduct(id, null);
    }

    public void deleteProduct(String id, @Nullable OnResultCallback callback) {
        executor.execute(() -> {
            try {
                db.deleteProduct(id);
                productsLive.postValue(db.getAllProducts());
                summaryLive.postValue(db.getDashboardSummary());
                if (callback != null) mainHandler.post(callback::onSuccess);
            } catch (Exception e) {
                if (callback != null) mainHandler.post(() -> callback.onError(e));
            }
        });
    }

    public void saveInvoice(Invoice invoice) {
        executor.execute(() -> {
            db.saveInvoiceAndDeductStock(invoice);
            productsLive.postValue(db.getAllProducts());
            customersLive.postValue(db.getAllCustomers());
            summaryLive.postValue(db.getDashboardSummary());
        });
    }

    public void saveExpense(Expense expense) {
        executor.execute(() -> {
            db.addExpense(expense);
            expensesLive.postValue(db.getAllExpenses());
            summaryLive.postValue(db.getDashboardSummary());
        });
    }

    public void deleteExpense(String id) {
        executor.execute(() -> {
            db.deleteExpense(id);
            expensesLive.postValue(db.getAllExpenses());
            summaryLive.postValue(db.getDashboardSummary());
        });
    }
}

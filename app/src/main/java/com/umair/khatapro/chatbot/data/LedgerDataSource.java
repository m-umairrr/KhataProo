package com.umair.khatapro.chatbot.data;

import com.umair.khatapro.data.model.Customer;
import com.umair.khatapro.data.model.DashboardSummary;
import com.umair.khatapro.data.model.Expense;
import com.umair.khatapro.data.model.Product;
import com.umair.khatapro.data.model.TransactionEntry;
import java.util.List;

/**
 * Strictly READ-ONLY typed facade over KhataPro's local ledger database.
 * Guarantees at the type level that the chatbot can never execute raw SQL
 * or mutate balances, customers, products, or expenses.
 */
public interface LedgerDataSource {
    DashboardSummary getDashboardSummary();
    List<Customer> getAllCustomers();
    List<TransactionEntry> getTransactionsForCustomer(String customerId);
    List<Product> getAllProducts();
    List<Expense> getAllExpenses();
    String getShopName();
    String getCurrency();
}

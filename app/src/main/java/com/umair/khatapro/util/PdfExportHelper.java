package com.umair.khatapro.util;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import com.umair.khatapro.data.local.SessionManager;
import com.umair.khatapro.data.model.Customer;
import com.umair.khatapro.data.model.DashboardSummary;
import com.umair.khatapro.data.model.Invoice;
import com.umair.khatapro.data.model.InvoiceItem;
import com.umair.khatapro.data.model.Product;
import com.umair.khatapro.data.model.TransactionEntry;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;

public class PdfExportHelper {

    private static final int PAGE_W = 595; // A4 pt
    private static final int PAGE_H = 842;

    public static File exportCustomerLedger(Context context, Customer customer, List<TransactionEntry> txs) throws IOException {
        SessionManager session = new SessionManager(context);
        String curr = session.getCurrency();

        PdfDocument doc = new PdfDocument();
        PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create();
        PdfDocument.Page page = doc.startPage(info);
        Canvas canvas = page.getCanvas();

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        // Header banner
        paint.setColor(Color.parseColor("#0D7A5F"));
        canvas.drawRect(0, 0, PAGE_W, 100, paint);

        paint.setColor(Color.WHITE);
        paint.setTextSize(22);
        paint.setFakeBoldText(true);
        canvas.drawText(session.getShopName(), 36, 44, paint);

        paint.setTextSize(11);
        paint.setFakeBoldText(false);
        canvas.drawText("Customer Ledger Statement  •  " + session.getShopAddress() + "  •  " + session.getShopPhone(), 36, 68, paint);
        canvas.drawText("Generated: " + FormatUtil.dateTime(System.currentTimeMillis()), 36, 86, paint);

        // Customer Box
        int y = 128;
        paint.setColor(Color.parseColor("#0F172A"));
        paint.setTextSize(15);
        paint.setFakeBoldText(true);
        canvas.drawText("Customer: " + customer.name, 36, y, paint);
        paint.setTextSize(11);
        paint.setFakeBoldText(false);
        paint.setColor(Color.parseColor("#475569"));
        canvas.drawText("Phone: " + (customer.phone == null || customer.phone.isEmpty() ? "N/A" : customer.phone)
            + "   •   Risk Status: " + customer.riskLevel, 36, y + 18, paint);

        paint.setColor(customer.balance > 0 ? Color.parseColor("#DC2626") : Color.parseColor("#059669"));
        paint.setTextSize(16);
        paint.setFakeBoldText(true);
        String balLabel = customer.balance > 0 ? "Net Receivable: " : "Net Balance: ";
        canvas.drawText(balLabel + FormatUtil.money(curr, customer.balance), 36, y + 42, paint);

        // Table Header
        y = 198;
        paint.setColor(Color.parseColor("#E6F4F0"));
        canvas.drawRect(36, y - 16, PAGE_W - 36, y + 10, paint);
        paint.setColor(Color.parseColor("#064E3B"));
        paint.setTextSize(10.5f);
        paint.setFakeBoldText(true);
        canvas.drawText("DATE", 44, y, paint);
        canvas.drawText("NOTE / SOURCE", 130, y, paint);
        canvas.drawText("UDHAAR", 330, y, paint);
        canvas.drawText("PAYMENT", 410, y, paint);
        canvas.drawText("BALANCE", 490, y, paint);

        y += 28;
        paint.setFakeBoldText(false);
        int rowCount = Math.min(txs.size(), 28);
        for (int i = 0; i < rowCount; i++) {
            TransactionEntry t = txs.get(i);
            paint.setColor(Color.parseColor("#0F172A"));
            paint.setTextSize(9.5f);
            canvas.drawText(FormatUtil.date(t.createdAt), 44, y, paint);
            String note = (t.note == null || t.note.isEmpty()) ? t.source : t.note;
            if (note.length() > 30) note = note.substring(0, 29) + "…";
            canvas.drawText(note, 130, y, paint);

            if (t.isUdhaar()) {
                paint.setColor(Color.parseColor("#DC2626"));
                canvas.drawText(FormatUtil.moneyPlain(t.amount), 330, y, paint);
            } else {
                paint.setColor(Color.parseColor("#059669"));
                canvas.drawText(FormatUtil.moneyPlain(t.amount), 410, y, paint);
            }
            paint.setColor(Color.parseColor("#334155"));
            canvas.drawText(FormatUtil.moneyPlain(t.runningBalance), 490, y, paint);

            paint.setColor(Color.parseColor("#E2E8F0"));
            canvas.drawLine(36, y + 7, PAGE_W - 36, y + 7, paint);
            y += 21;
        }

        // Footer
        paint.setColor(Color.parseColor("#64748B"));
        paint.setTextSize(9);
        canvas.drawText("Powered by KhataPro — Smart Business, Inventory & Udhaar Manager", 36, PAGE_H - 28, paint);

        doc.finishPage(page);
        File file = getExportFile(context, "KhataPro_" + customer.name.replaceAll("\\s+", "_") + "_Ledger.pdf");
        try (FileOutputStream fos = new FileOutputStream(file)) {
            doc.writeTo(fos);
        }
        doc.close();
        return file;
    }

    public static File exportInvoicePdf(Context context, Invoice inv) throws IOException {
        SessionManager session = new SessionManager(context);
        String curr = session.getCurrency();

        PdfDocument doc = new PdfDocument();
        PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create();
        PdfDocument.Page page = doc.startPage(info);
        Canvas canvas = page.getCanvas();
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        paint.setColor(Color.parseColor("#0D7A5F"));
        canvas.drawRect(0, 0, PAGE_W, 100, paint);
        paint.setColor(Color.WHITE);
        paint.setTextSize(22);
        paint.setFakeBoldText(true);
        canvas.drawText(session.getShopName(), 36, 44, paint);
        paint.setTextSize(11);
        paint.setFakeBoldText(false);
        canvas.drawText("Digital Invoice #" + inv.invoiceNumber + "  •  " + inv.paymentMode, 36, 68, paint);
        canvas.drawText("Date: " + FormatUtil.dateTime(inv.createdAt), 36, 86, paint);

        int y = 132;
        paint.setColor(Color.parseColor("#0F172A"));
        paint.setTextSize(13);
        paint.setFakeBoldText(true);
        canvas.drawText("Billed To: " + inv.customerName, 36, y, paint);

        y = 170;
        paint.setColor(Color.parseColor("#E6F4F0"));
        canvas.drawRect(36, y - 16, PAGE_W - 36, y + 10, paint);
        paint.setColor(Color.parseColor("#064E3B"));
        paint.setTextSize(10.5f);
        canvas.drawText("ITEM", 44, y, paint);
        canvas.drawText("QTY", 300, y, paint);
        canvas.drawText("RATE", 380, y, paint);
        canvas.drawText("TOTAL", 475, y, paint);

        y += 28;
        paint.setFakeBoldText(false);
        for (InvoiceItem item : inv.items) {
            paint.setColor(Color.parseColor("#0F172A"));
            canvas.drawText(item.productName, 44, y, paint);
            canvas.drawText(String.valueOf(item.quantity), 300, y, paint);
            canvas.drawText(FormatUtil.moneyPlain(item.unitPrice), 380, y, paint);
            canvas.drawText(FormatUtil.moneyPlain(item.lineTotal), 475, y, paint);
            paint.setColor(Color.parseColor("#E2E8F0"));
            canvas.drawLine(36, y + 8, PAGE_W - 36, y + 8, paint);
            y += 24;
        }

        y += 20;
        paint.setColor(Color.parseColor("#475569"));
        paint.setTextSize(11);
        canvas.drawText("Subtotal:", 380, y, paint);
        canvas.drawText(FormatUtil.money(curr, inv.subtotal), 465, y, paint);
        y += 18;
        canvas.drawText("Discount:", 380, y, paint);
        canvas.drawText("-" + FormatUtil.money(curr, inv.discount), 465, y, paint);
        y += 26;
        paint.setColor(Color.parseColor("#0D7A5F"));
        paint.setTextSize(15);
        paint.setFakeBoldText(true);
        canvas.drawText("GRAND TOTAL: " + FormatUtil.money(curr, inv.total), 330, y, paint);

        paint.setColor(Color.parseColor("#64748B"));
        paint.setTextSize(9);
        paint.setFakeBoldText(false);
        canvas.drawText("Thank you for shopping at " + session.getShopName() + "! Powered by KhataPro.", 36, PAGE_H - 28, paint);

        doc.finishPage(page);
        File file = getExportFile(context, "KhataPro_" + inv.invoiceNumber + ".pdf");
        try (FileOutputStream fos = new FileOutputStream(file)) {
            doc.writeTo(fos);
        }
        doc.close();
        return file;
    }

    public static File exportBusinessReport(Context context, DashboardSummary s) throws IOException {
        SessionManager session = new SessionManager(context);
        String curr = session.getCurrency();

        PdfDocument doc = new PdfDocument();
        PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create();
        PdfDocument.Page page = doc.startPage(info);
        Canvas canvas = page.getCanvas();
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        paint.setColor(Color.parseColor("#0D7A5F"));
        canvas.drawRect(0, 0, PAGE_W, 96, paint);
        paint.setColor(Color.WHITE);
        paint.setTextSize(22);
        paint.setFakeBoldText(true);
        canvas.drawText(session.getShopName() + " — Business Report", 36, 44, paint);
        paint.setTextSize(11);
        paint.setFakeBoldText(false);
        canvas.drawText("30-Day Health Summary  •  " + FormatUtil.dateTime(System.currentTimeMillis()), 36, 70, paint);

        int y = 132;
        paint.setColor(Color.parseColor("#0F172A"));
        paint.setTextSize(14);
        paint.setFakeBoldText(true);
        canvas.drawText("Key Financial Metrics", 36, y, paint);
        y += 26;
        paint.setTextSize(11.5f);
        paint.setFakeBoldText(false);
        canvas.drawText("Total Receivables (Udhaar): " + FormatUtil.money(curr, s.totalUdhaarReceivable), 44, y, paint); y += 20;
        canvas.drawText("Monthly Sales: " + FormatUtil.money(curr, s.monthSales), 44, y, paint); y += 20;
        canvas.drawText("Monthly Expenses: " + FormatUtil.money(curr, s.monthExpenses), 44, y, paint); y += 20;
        canvas.drawText("Monthly Est. Net Profit: " + FormatUtil.money(curr, s.monthProfit), 44, y, paint); y += 20;
        canvas.drawText("Total Inventory Stock Value: " + FormatUtil.money(curr, s.totalStockValue), 44, y, paint); y += 20;
        canvas.drawText("Low Stock Items: " + s.lowStockCount + "   •   High Risk Accounts: " + s.highRiskCount, 44, y, paint); y += 34;

        paint.setTextSize(14);
        paint.setFakeBoldText(true);
        canvas.drawText("Top Debtors", 36, y, paint); y += 22;
        paint.setTextSize(11);
        paint.setFakeBoldText(false);
        for (Customer c : s.topDebtors) {
            canvas.drawText("• " + c.name + "  —  " + FormatUtil.money(curr, c.balance) + " (" + c.riskLevel + " RISK)", 44, y, paint);
            y += 18;
        }

        y += 22;
        paint.setTextSize(14);
        paint.setFakeBoldText(true);
        canvas.drawText("Low Stock Forecast", 36, y, paint); y += 22;
        paint.setTextSize(11);
        paint.setFakeBoldText(false);
        int lim = Math.min(8, s.lowStockProducts.size());
        for (int i = 0; i < lim; i++) {
            Product p = s.lowStockProducts.get(i);
            canvas.drawText("• " + p.name + "  —  " + p.stockQty + " " + p.unit + " left", 44, y, paint);
            y += 18;
        }

        paint.setColor(Color.parseColor("#64748B"));
        paint.setTextSize(9);
        canvas.drawText("Generated by KhataPro offline-first business engine", 36, PAGE_H - 28, paint);

        doc.finishPage(page);
        File file = getExportFile(context, "KhataPro_Business_Report.pdf");
        try (FileOutputStream fos = new FileOutputStream(file)) {
            doc.writeTo(fos);
        }
        doc.close();
        return file;
    }

    private static File getExportFile(Context context, String fileName) {
        File dir = new File(context.getCacheDir(), "exports");
        if (!dir.exists()) dir.mkdirs();
        return new File(dir, fileName);
    }
}

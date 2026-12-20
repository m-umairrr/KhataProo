package com.umair.khatapro.util;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import androidx.core.content.FileProvider;
import java.io.File;

public class ShareHelper {

    public static void shareWhatsAppText(Context context, String phone, String message) {
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TEXT, message);

        // Try WhatsApp first
        intent.setPackage("com.whatsapp");
        if (phone != null && !phone.trim().isEmpty()) {
            String digits = phone.replaceAll("[^0-9]", "");
            if (digits.startsWith("0")) digits = "92" + digits.substring(1);
            try {
                Intent waUrl = new Intent(Intent.ACTION_VIEW);
                waUrl.setData(Uri.parse("https://api.whatsapp.com/send?phone=" + digits + "&text=" + Uri.encode(message)));
                context.startActivity(waUrl);
                return;
            } catch (Exception ignored) {}
        }
        try {
            context.startActivity(intent);
        } catch (Exception e) {
            Intent fallback = new Intent(Intent.ACTION_SEND);
            fallback.setType("text/plain");
            fallback.putExtra(Intent.EXTRA_TEXT, message);
            context.startActivity(Intent.createChooser(fallback, "Share via"));
        }
    }

    public static void sharePdfFile(Context context, File pdfFile, String subject) {
        Uri uri = FileProvider.getUriForFile(context, context.getPackageName() + ".fileprovider", pdfFile);
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("application/pdf");
        intent.putExtra(Intent.EXTRA_STREAM, uri);
        intent.putExtra(Intent.EXTRA_SUBJECT, subject);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        context.startActivity(Intent.createChooser(intent, "Share PDF Statement"));
    }
}

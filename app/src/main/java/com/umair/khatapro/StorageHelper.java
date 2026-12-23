package com.umair.khatapro;

import android.content.Context;
import android.net.Uri;
import android.widget.Toast;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageMetadata;
import com.google.firebase.storage.StorageReference;
import com.umair.khatapro.data.local.SessionManager;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.UUID;

public class StorageHelper {

    public interface OnUploadCompleteListener {
        void onSuccess(String downloadUrl);
    }

    public interface OnStorageCallback {
        void onProgress(int percent);
        void onSuccess(String urlOrPath, boolean uploadedToCloud);
        void onError(String message);
    }

    public interface OnDownloadCallback {
        void onSuccess(String jsonContent);
        void onError(String message);
    }

    public static void uploadImage(Context context, Uri imageUri, String folderName, OnUploadCompleteListener listener) {
        uploadImageWithProgress(context, imageUri, folderName, new OnStorageCallback() {
            @Override
            public void onProgress(int percent) {}

            @Override
            public void onSuccess(String urlOrPath, boolean uploadedToCloud) {
                String msg = uploadedToCloud
                    ? "Uploaded to Firebase Storage!"
                    : "Saved locally (connect Firebase for cloud sync)";
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show();
                if (listener != null) listener.onSuccess(urlOrPath);
            }

            @Override
            public void onError(String message) {
                Toast.makeText(context, "Saved locally: " + message, Toast.LENGTH_SHORT).show();
                if (listener != null && imageUri != null) listener.onSuccess(imageUri.toString());
            }
        });
    }

    public static void uploadImageWithProgress(Context context, Uri imageUri, String folderName, OnStorageCallback callback) {
        if (imageUri == null) {
            if (callback != null) callback.onError("No image selected");
            return;
        }

        FirebaseUser user = safeCurrentUser();
        SessionManager session = new SessionManager(context);
        if (user == null || session.isDemoMode()) {
            // Graceful offline-first behavior: persist local URI immediately
            if (callback != null) {
                callback.onProgress(100);
                callback.onSuccess(imageUri.toString(), false);
            }
            return;
        }

        String uid = user.getUid();
        String fileName = UUID.randomUUID().toString() + ".jpg";
        StorageReference ref = FirebaseStorage.getInstance()
            .getReference()
            .child("khatapro")
            .child(uid)
            .child(folderName)
            .child(fileName);

        StorageMetadata metadata = new StorageMetadata.Builder()
            .setContentType("image/jpeg")
            .setCustomMetadata("folder", folderName)
            .setCustomMetadata("ownerUid", uid)
            .build();

        ref.putFile(imageUri, metadata)
            .addOnProgressListener(snapshot -> {
                if (callback != null && snapshot.getTotalByteCount() > 0) {
                    int pct = (int) ((100.0 * snapshot.getBytesTransferred()) / snapshot.getTotalByteCount());
                    callback.onProgress(pct);
                }
            })
            .addOnSuccessListener(taskSnapshot -> ref.getDownloadUrl().addOnSuccessListener(uri -> {
                String downloadUrl = uri.toString();
                if ("shop_logos".equals(folderName)) {
                    session.setShopLogoUrl(downloadUrl);
                    try {
                        FirebaseFirestore.getInstance().collection("users")
                            .document(uid)
                            .set(Collections.singletonMap("shopLogoUrl", downloadUrl), SetOptions.merge());
                    } catch (Exception ignored) {}
                }
                if (callback != null) callback.onSuccess(downloadUrl, true);
            }).addOnFailureListener(e -> {
                if (callback != null) callback.onError(e.getMessage());
            }))
            .addOnFailureListener(e -> {
                if (callback != null) callback.onError(e.getMessage());
            });
    }

    public static void uploadPdfFile(Context context, Uri pdfUri, String fileName, OnStorageCallback callback) {
        FirebaseUser user = safeCurrentUser();
        SessionManager session = new SessionManager(context);
        if (user == null || session.isDemoMode()) {
            if (callback != null) callback.onSuccess(pdfUri.toString(), false);
            return;
        }

        StorageReference ref = FirebaseStorage.getInstance()
            .getReference()
            .child("khatapro")
            .child(user.getUid())
            .child("reports")
            .child(fileName);

        StorageMetadata meta = new StorageMetadata.Builder()
            .setContentType("application/pdf")
            .build();

        ref.putFile(pdfUri, meta)
            .addOnProgressListener(s -> {
                if (callback != null && s.getTotalByteCount() > 0) {
                    callback.onProgress((int) ((100.0 * s.getBytesTransferred()) / s.getTotalByteCount()));
                }
            })
            .addOnSuccessListener(t -> ref.getDownloadUrl()
                .addOnSuccessListener(uri -> {
                    if (callback != null) callback.onSuccess(uri.toString(), true);
                })
                .addOnFailureListener(e -> {
                    if (callback != null) callback.onError(e.getMessage());
                }))
            .addOnFailureListener(e -> {
                if (callback != null) callback.onError(e.getMessage());
            });
    }

    public static void uploadJsonBackup(Context context, String jsonPayload, OnStorageCallback callback) {
        FirebaseUser user = safeCurrentUser();
        SessionManager session = new SessionManager(context);
        if (user == null || session.isDemoMode()) {
            if (callback != null) {
                callback.onError("Sign in with a real Firebase account to upload cloud backups to Firebase Storage.");
            }
            return;
        }

        byte[] bytes = jsonPayload.getBytes(StandardCharsets.UTF_8);
        StorageReference latestRef = FirebaseStorage.getInstance()
            .getReference()
            .child("khatapro")
            .child(user.getUid())
            .child("backups")
            .child("latest_backup.json");

        StorageMetadata metadata = new StorageMetadata.Builder()
            .setContentType("application/json")
            .setCustomMetadata("shopName", session.getShopName())
            .build();

        latestRef.putBytes(bytes, metadata)
            .addOnProgressListener(s -> {
                if (callback != null && s.getTotalByteCount() > 0) {
                    callback.onProgress((int) ((100.0 * s.getBytesTransferred()) / s.getTotalByteCount()));
                }
            })
            .addOnSuccessListener(taskSnapshot -> latestRef.getDownloadUrl()
                .addOnSuccessListener(uri -> {
                    session.setLastBackupUrl(uri.toString());
                    session.setLastSyncAt(System.currentTimeMillis());
                    if (callback != null) callback.onSuccess(uri.toString(), true);
                })
                .addOnFailureListener(e -> {
                    if (callback != null) callback.onError(e.getMessage());
                }))
            .addOnFailureListener(e -> {
                if (callback != null) callback.onError(e.getMessage());
            });
    }

    public static void downloadLatestJsonBackup(Context context, OnDownloadCallback callback) {
        FirebaseUser user = safeCurrentUser();
        SessionManager session = new SessionManager(context);
        if (user == null || session.isDemoMode()) {
            if (callback != null) {
                callback.onError("Sign in with Firebase Auth to restore from Firebase Storage.");
            }
            return;
        }

        StorageReference latestRef = FirebaseStorage.getInstance()
            .getReference()
            .child("khatapro")
            .child(user.getUid())
            .child("backups")
            .child("latest_backup.json");

        final long MAX_BYTES = 10 * 1024 * 1024; // 10 MB
        latestRef.getBytes(MAX_BYTES)
            .addOnSuccessListener(bytes -> {
                String json = new String(bytes, StandardCharsets.UTF_8);
                if (callback != null) callback.onSuccess(json);
            })
            .addOnFailureListener(e -> {
                if (callback != null) callback.onError(e.getMessage());
            });
    }

    private static FirebaseUser safeCurrentUser() {
        try {
            return FirebaseAuth.getInstance().getCurrentUser();
        } catch (Exception e) {
            return null;
        }
    }
}

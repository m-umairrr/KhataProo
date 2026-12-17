package com.umair.khatapro;

import android.content.Context;
import android.net.Uri;
import android.widget.Toast;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import java.util.UUID;

public class StorageHelper {

    public interface OnUploadCompleteListener {
        void onSuccess(String downloadUrl);
    }

    public static void uploadImage(Context context, Uri imageUri, String folderName, OnUploadCompleteListener listener) {
        if (imageUri == null) return;

        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        String fileName = UUID.randomUUID().toString() + ".jpg";

        StorageReference ref = FirebaseStorage.getInstance()
                .getReference()
                .child(folderName)
                .child(uid)
                .child(fileName);

        ref.putFile(imageUri)
            .addOnSuccessListener(taskSnapshot -> ref.getDownloadUrl().addOnSuccessListener(uri -> {
                String downloadUrl = uri.toString();

                if ("shop_logos".equals(folderName)) {
                    FirebaseFirestore.getInstance().collection("users")
                            .document(uid)
                            .update("shopLogoUrl", downloadUrl);
                }

                Toast.makeText(context, "Image Uploaded Successfully!", Toast.LENGTH_SHORT).show();
                if (listener != null) listener.onSuccess(downloadUrl);
            }))
            .addOnFailureListener(e ->
                Toast.makeText(context, "Upload Failed: " + e.getMessage(), Toast.LENGTH_LONG).show()
            );
    }
}

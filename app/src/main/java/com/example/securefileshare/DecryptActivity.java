package com.example.securefileshare;

import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import java.io.InputStream;

public class DecryptActivity extends AppCompatActivity {

    private Uri selectedFileUri;
    private TextView txtEncFileName, txtStatus;
    private EditText editKey;

    // File picker launcher
    private final ActivityResultLauncher<String> selectFileLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    selectedFileUri = uri;
                    txtEncFileName.setText(getFileName(uri));
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_decrypt);

        // Enable ActionBar back arrow
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Decrypt File");
        }

        txtEncFileName = findViewById(R.id.txtEncFileName);
        txtStatus = findViewById(R.id.txtStatus);
        editKey = findViewById(R.id.editDecryptKey);

        Button btnSelectEncFile = findViewById(R.id.btnSelectEncFile);
        Button btnDecrypt = findViewById(R.id.btnDecrypt);

        btnSelectEncFile.setOnClickListener(v -> selectFileLauncher.launch("*/*"));

        btnDecrypt.setOnClickListener(v -> {
            if (selectedFileUri == null) {
                Toast.makeText(this, "Select encrypted file first", Toast.LENGTH_SHORT).show();
                return;
            }

            String key = editKey.getText().toString().trim();
            if (key.isEmpty()) {
                Toast.makeText(this, "Enter the decryption key", Toast.LENGTH_SHORT).show();
                return;
            }

            try {
                ContentResolver resolver = getContentResolver();
                InputStream inputStream = resolver.openInputStream(selectedFileUri);
                byte[] encryptedData = MediaUtils.readAllBytes(inputStream);

                // Decrypt the file
                byte[] decryptedData = CryptoUtils.decrypt(encryptedData, key);

                // Save decrypted file
                String fileName = getFileName(selectedFileUri).replace(".enc", "");
                MediaUtils.saveFileToDownloads(this, decryptedData, fileName);

                txtStatus.setText("✅ File decrypted & saved to Downloads.");
            } catch (Exception e) {
                txtStatus.setText("❌ Error: " + e.getMessage());
                e.printStackTrace();
            }
        });

        // Also handle Back button in layout (if you added one)
        Button btnBack = findViewById(R.id.btnBack);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private String getFileName(Uri uri) {
        String result = null;
        try (Cursor cursor = getContentResolver().query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (nameIndex >= 0) {
                    result = cursor.getString(nameIndex);
                }
            }
        }
        return result != null ? result : uri.getLastPathSegment();
    }
}

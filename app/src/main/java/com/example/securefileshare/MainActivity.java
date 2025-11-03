package com.example.securefileshare;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import java.io.InputStream;
import java.util.UUID;

public class MainActivity extends AppCompatActivity {

    private Uri selectedFileUri;
    private TextView txtFileName, txtStatus;
    private EditText editKey;
    private Button btnCopyKey;

    private final ActivityResultLauncher<String> selectFileLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    selectedFileUri = uri;
                    txtFileName.setText(getFileName(uri));
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        txtFileName = findViewById(R.id.txtFileName);
        txtStatus = findViewById(R.id.txtStatus);
        editKey = findViewById(R.id.editKey);
        btnCopyKey = findViewById(R.id.btnCopyKey);

        Button btnSelectFile = findViewById(R.id.btnSelectFile);
        Button btnEncrypt = findViewById(R.id.btnEncryptAndSave);
        Button btnOpenDecrypt = findViewById(R.id.btnOpenDecryptScreen);

        btnSelectFile.setOnClickListener(v -> selectFileLauncher.launch("*/*"));

        btnEncrypt.setOnClickListener(v -> {
            if (selectedFileUri != null) {
                try {
                    ContentResolver resolver = getContentResolver();
                    InputStream inputStream = resolver.openInputStream(selectedFileUri);
                    byte[] fileBytes = MediaUtils.readAllBytes(inputStream);

                    String key = UUID.randomUUID().toString().replace("-", "").substring(0, 16);
                    byte[] encryptedData = CryptoUtils.encrypt(fileBytes, key);

                    String fileName = getFileName(selectedFileUri);
                    MediaUtils.saveFileToDownloads(this, encryptedData, fileName + ".enc");

                    editKey.setText(key);
                    txtStatus.setText("File encrypted & saved to Downloads.");

                } catch (Exception e) {
                    txtStatus.setText("Error: " + e.getMessage());
                    e.printStackTrace();
                }
            } else {
                Toast.makeText(this, "Please select a file first.", Toast.LENGTH_SHORT).show();
            }
        });

        btnCopyKey.setOnClickListener(v -> {
            String key = editKey.getText().toString();
            if (!key.isEmpty()) {
                ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                ClipData clip = ClipData.newPlainText("encryption key", key);
                clipboard.setPrimaryClip(clip);
                Toast.makeText(this, "Key copied to clipboard", Toast.LENGTH_SHORT).show();
            }
        });

        btnOpenDecrypt.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, DecryptActivity.class);
            startActivity(intent);
        });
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

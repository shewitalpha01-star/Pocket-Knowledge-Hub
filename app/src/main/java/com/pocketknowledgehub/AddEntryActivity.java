
package com.pocketknowledgehub;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AddEntryActivity extends Activity {

    private static final int FILE_PICKER_REQUEST = 100;

    private EditText titleInput, tagsInput, summaryInput, detailsInput;
    private Spinner categorySpinner;
    private CheckBox pinnedCheckBox;
    private Button attachFileButton, saveButton;

    private Uri selectedFileUri;

    private KnowledgeDatabase database;

    private final ExecutorService databaseExecutor =
            Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_entry);

        database = KnowledgeDatabase.getDatabase(this);

        titleInput = findViewById(R.id.entryTitle);
        categorySpinner = findViewById(R.id.entryCategory);
        tagsInput = findViewById(R.id.entryTags);
        summaryInput = findViewById(R.id.entrySummary);
        detailsInput = findViewById(R.id.entryDetails);
        pinnedCheckBox = findViewById(R.id.entryPinned);

        attachFileButton = findViewById(R.id.attachFileButton);
        saveButton = findViewById(R.id.saveEntryButton);

        setupCategorySpinner();

        attachFileButton.setOnClickListener(v -> openFilePicker());

        saveButton.setOnClickListener(v -> saveKnowledgeEntry());
    }

    private void setupCategorySpinner() {

        List<String> categories = Arrays.asList(
                "Select Category",
                "Study",
                "Technology",
                "Research",
                "Field Work",
                "Personal",
                "Other"
        );

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                categories
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        categorySpinner.setAdapter(adapter);
    }

    private void openFilePicker() {

        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);

            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");

            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            intent.addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);

            startActivityForResult(intent, FILE_PICKER_REQUEST);

        } catch (Exception e) {

            try {
                Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("*/*");

                startActivityForResult(intent, FILE_PICKER_REQUEST);

            } catch (Exception secondError) {

                Toast.makeText(
                        this,
                        "File manager is not available on this device.",
                        Toast.LENGTH_LONG
                ).show();
            }
        }
    }

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            @Nullable Intent data) {

        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == FILE_PICKER_REQUEST
                && resultCode == RESULT_OK
                && data != null
                && data.getData() != null) {

            selectedFileUri = data.getData();

            try {
                getContentResolver().takePersistableUriPermission(
                        selectedFileUri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                );
            } catch (SecurityException e) {
                Toast.makeText(
                        this,
                        "File selected, but permanent access was not granted.",
                        Toast.LENGTH_SHORT
                ).show();
            }

            attachFileButton.setText("File Attached Successfully");
        }
    }

    private void saveKnowledgeEntry() {

        String title = titleInput.getText().toString().trim();
        String category = categorySpinner.getSelectedItem().toString();
        String tags = tagsInput.getText().toString().trim();
        String summary = summaryInput.getText().toString().trim();
        String details = detailsInput.getText().toString().trim();

        boolean isPinned = pinnedCheckBox.isChecked();

        if (title.isEmpty()) {
            titleInput.setError("Please enter a title");
            titleInput.requestFocus();
            return;
        }

        if (category.equals("Select Category")) {
            Toast.makeText(
                    this,
                    "Please select a category",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        if (summary.isEmpty()) {
            summaryInput.setError("Please enter a summary");
            summaryInput.requestFocus();
            return;
        }

        if (details.isEmpty()) {
            detailsInput.setError("Please enter detailed notes");
            detailsInput.requestFocus();
            return;
        }

        String attachment = selectedFileUri == null
                ? null
                : selectedFileUri.toString();

        KnowledgeEntry entry = new KnowledgeEntry(
                title,
                category,
                tags,
                summary,
                details,
                isPinned,
                attachment,
                System.currentTimeMillis()
        );

        // New entries must wait for synchronization
        entry.pendingSync = true;

        saveButton.setEnabled(false);

        databaseExecutor.execute(() -> {

            try {
                database.knowledgeDao().insert(entry);

                runOnUiThread(() -> {

                    Toast.makeText(
                            AddEntryActivity.this,
                            "Knowledge saved successfully! Waiting for sync.",
                            Toast.LENGTH_LONG
                    ).show();

                    finish();
                });

            } catch (Exception e) {

                runOnUiThread(() -> {

                    saveButton.setEnabled(true);

                    Toast.makeText(
                            AddEntryActivity.this,
                            "Could not save entry: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        databaseExecutor.shutdown();
    }
}

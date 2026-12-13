
package com.pocketknowledgehub;

import android.os.Bundle;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class EditEntryActivity extends AppCompatActivity {

    private KnowledgeDatabase database;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private EditText titleInput, categoryInput, tagsInput;
    private EditText summaryInput, detailsInput;
    private CheckBox pinnedCheckBox;

    private int entryId;
    private String attachmentUri;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        entryId = getIntent().getIntExtra("entry_id", -1);

        if (entryId == -1) {
            finish();
            return;
        }

        database = KnowledgeDatabase.getDatabase(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(20, 20, 20, 20);
        root.setBackgroundColor(0xFFF4F7FC);

        TextView heading = new TextView(this);
        heading.setText("Edit Knowledge Entry");
        heading.setTextSize(24);
        heading.setTextColor(0xFF172554);
        root.addView(heading);

        ScrollView scroll = new ScrollView(this);

        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);

        titleInput = addField(form, "Title");
        categoryInput = addField(form, "Category");
        tagsInput = addField(form, "Tags");
        summaryInput = addField(form, "Summary");
        detailsInput = addField(form, "Detailed Notes");

        detailsInput.setMinLines(5);

        pinnedCheckBox = new CheckBox(this);
        pinnedCheckBox.setText("Pin this entry");
        form.addView(pinnedCheckBox);

        Button saveButton = new Button(this);
        saveButton.setText("Save Changes");
        form.addView(saveButton);

        Button cancelButton = new Button(this);
        cancelButton.setText("Cancel");
        form.addView(cancelButton);

        scroll.addView(form);

        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        setContentView(root);

        saveButton.setOnClickListener(v -> saveChanges());
        cancelButton.setOnClickListener(v -> finish());

        loadEntry();
    }

    private EditText addField(LinearLayout parent, String label) {

        TextView text = new TextView(this);
        text.setText(label);
        text.setTextSize(15);
        text.setTextColor(0xFF172554);
        text.setPadding(0, 14, 0, 4);
        parent.addView(text);

        EditText input = new EditText(this);
        input.setTextSize(15);
        input.setSingleLine(false);
        input.setBackgroundColor(0xFFFFFFFF);
        parent.addView(input);

        return input;
    }

    private void loadEntry() {

        executor.execute(() -> {

            KnowledgeEntry entry =
                    database.knowledgeDao().getEntryById(entryId);

            runOnUiThread(() -> {

                if (isFinishing() || isDestroyed()) return;

                if (entry == null) {
                    Toast.makeText(
                            this,
                            "Entry not found",
                            Toast.LENGTH_SHORT
                    ).show();

                    finish();
                    return;
                }

                titleInput.setText(entry.title);
                categoryInput.setText(entry.category);
                tagsInput.setText(entry.tags);
                summaryInput.setText(entry.summary);
                detailsInput.setText(entry.details);

                pinnedCheckBox.setChecked(entry.isPinned);

                attachmentUri = entry.attachmentUri;
            });
        });
    }

    private void saveChanges() {

        String title = titleInput.getText().toString().trim();
        String category = categoryInput.getText().toString().trim();
        String tags = tagsInput.getText().toString().trim();
        String summary = summaryInput.getText().toString().trim();
        String details = detailsInput.getText().toString().trim();

        if (title.isEmpty() || category.isEmpty()
                || summary.isEmpty() || details.isEmpty()) {

            Toast.makeText(
                    this,
                    "Please complete all required fields.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        boolean isPinned = pinnedCheckBox.isChecked();

        executor.execute(() -> {

            try {

                KnowledgeEntry entry =
                        database.knowledgeDao().getEntryById(entryId);

                if (entry == null) {
                    runOnUiThread(() -> Toast.makeText(
                            this,
                            "Entry not found.",
                            Toast.LENGTH_SHORT
                    ).show());
                    return;
                }

                entry.title = title;
                entry.category = category;
                entry.tags = tags;
                entry.summary = summary;
                entry.details = details;
                entry.isPinned = isPinned;

                // Preserve attachment and request synchronization
                entry.attachmentUri = attachmentUri;
                entry.pendingSync = true;

                database.knowledgeDao().update(entry);

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) return;

                    Toast.makeText(
                            this,
                            "Knowledge updated successfully! Waiting for sync.",
                            Toast.LENGTH_LONG
                    ).show();

                    finish();
                });

            } catch (Exception e) {

                runOnUiThread(() -> Toast.makeText(
                        this,
                        "Update failed: " + e.getMessage(),
                        Toast.LENGTH_LONG
                ).show());
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}

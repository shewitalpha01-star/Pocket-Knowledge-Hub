
package com.pocketknowledgehub;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.snackbar.Snackbar;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class EntryDetailsActivity extends AppCompatActivity {

    private KnowledgeDatabase database;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private TextView titleView, categoryView, tagsView;
    private TextView summaryView, detailsView, reviewView;

    private LinearLayout root;
    private Button attachmentButton;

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

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(20, 20, 20, 20);
        root.setBackgroundColor(0xFFF4F7FC);

        Button backButton = new Button(this);
        backButton.setText("← Back");
        backButton.setAllCaps(false);
        root.addView(backButton);
        backButton.setOnClickListener(v -> finish());

        ScrollView scroll = new ScrollView(this);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);

        titleView = createText(26, 0xFF172554);
        categoryView = createText(15, 0xFF2563EB);
        tagsView = createText(14, 0xFF64748B);
        summaryView = createText(17, 0xFF172554);
        detailsView = createText(16, 0xFF334155);
        reviewView = createText(14, 0xFF16A34A);

        addSection(content, "Title", titleView);
        addSection(content, "Category", categoryView);
        addSection(content, "Tags", tagsView);
        addSection(content, "Summary", summaryView);
        addSection(content, "Detailed Notes", detailsView);
        addSection(content, "Review Information", reviewView);

        addSectionTitle(content, "Attachment");

        attachmentButton = new Button(this);
        attachmentButton.setText("Open Attachment");
        attachmentButton.setAllCaps(false);
        attachmentButton.setEnabled(false);
        content.addView(attachmentButton);

        attachmentButton.setOnClickListener(v -> openAttachment());

        Button reviewButton = new Button(this);
        reviewButton.setText("✓ Mark as Reviewed");
        reviewButton.setAllCaps(false);
        content.addView(reviewButton);
        reviewButton.setOnClickListener(v -> markReviewed());

        Button editButton = new Button(this);
        editButton.setText("✏ Edit Entry");
        editButton.setAllCaps(false);
        content.addView(editButton);

        editButton.setOnClickListener(v -> {
            Intent intent = new Intent(
                    EntryDetailsActivity.this,
                    EditEntryActivity.class
            );
            intent.putExtra("entry_id", entryId);
            startActivity(intent);
        });

        Button deleteButton = new Button(this);
        deleteButton.setText("Delete Entry");
        deleteButton.setAllCaps(false);
        content.addView(deleteButton);
        deleteButton.setOnClickListener(v -> confirmDelete());

        scroll.addView(content);

        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1
        ));

        setContentView(root);

        loadEntry();
    }

    private TextView createText(int size, int color) {
        TextView text = new TextView(this);
        text.setTextSize(size);
        text.setTextColor(color);
        text.setPadding(0, 8, 0, 8);
        return text;
    }

    private void addSection(
            LinearLayout parent,
            String heading,
            TextView value) {

        addSectionTitle(parent, heading);
        parent.addView(value);
    }

    private void addSectionTitle(
            LinearLayout parent,
            String heading) {

        TextView label = createText(14, 0xFF64748B);
        label.setText(heading);
        parent.addView(label);
    }

    private void loadEntry() {
        executor.execute(() -> {

            KnowledgeEntry entry =
                    database.knowledgeDao().getEntryById(entryId);

            runOnUiThread(() -> {

                if (isFinishing() || isDestroyed()) return;

                if (entry == null) {
                    Toast.makeText(this,
                            "Entry not found",
                            Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }

                titleView.setText(entry.title);
                categoryView.setText(entry.category);

                tagsView.setText(
                        entry.tags == null || entry.tags.isEmpty()
                                ? "None" : entry.tags
                );

                summaryView.setText(entry.summary);
                detailsView.setText(entry.details);

                reviewView.setText(
                        "Reviewed " + entry.reviewCount + " time(s)"
                );

                attachmentUri = entry.attachmentUri;

                boolean hasAttachment =
                        attachmentUri != null &&
                                !attachmentUri.trim().isEmpty();

                attachmentButton.setEnabled(hasAttachment);

                attachmentButton.setText(
                        hasAttachment
                                ? "📎 Open Attachment"
                                : "No Attachment Available"
                );
            });
        });
    }

    private void openAttachment() {

        if (attachmentUri == null || attachmentUri.trim().isEmpty()) {
            Toast.makeText(this,
                    "This entry has no attachment.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            Uri uri = Uri.parse(attachmentUri);

            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setData(uri);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            startActivity(intent);

        } catch (ActivityNotFoundException e) {

            Toast.makeText(this,
                    "No application is available to open this file.",
                    Toast.LENGTH_LONG).show();

        } catch (SecurityException | IllegalArgumentException e) {

            Toast.makeText(this,
                    "Cannot access this attachment.",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void markReviewed() {

        executor.execute(() -> {

            database.knowledgeDao().markAsReviewed(entryId);

            runOnUiThread(() -> {

                if (isFinishing() || isDestroyed()) return;

                Toast.makeText(this,
                        "Entry reviewed successfully!",
                        Toast.LENGTH_SHORT).show();

                loadEntry();
            });
        });
    }

    private void confirmDelete() {

        new AlertDialog.Builder(this)
                .setTitle("Delete Knowledge Entry")
                .setMessage("Are you sure you want to delete this entry?")
                .setNegativeButton("Cancel",
                        (dialog, which) -> dialog.dismiss())
                .setPositiveButton("Delete",
                        (dialog, which) -> deleteEntry())
                .show();
    }

    private void deleteEntry() {

        executor.execute(() -> {

            KnowledgeEntry entry =
                    database.knowledgeDao().getEntryById(entryId);

            if (entry == null) return;

            database.runInTransaction(() -> {

                PendingDeletion deletion =
                        new PendingDeletion(entry.id, entry.title);

                database.pendingDeletionDao().insert(deletion);
                database.knowledgeDao().delete(entry);
            });

            runOnUiThread(() -> {

                if (isFinishing() || isDestroyed()) return;

                Snackbar.make(root,
                                "Entry deleted",
                                Snackbar.LENGTH_LONG)
                        .setAction("UNDO", v -> restoreEntry(entry))
                        .show();
            });
        });
    }

    private void restoreEntry(KnowledgeEntry entry) {

        executor.execute(() -> {

            database.runInTransaction(() -> {

                database.pendingDeletionDao()
                        .deleteByEntryId(entry.id);

                database.knowledgeDao().insert(entry);
            });

            runOnUiThread(() -> {

                if (isFinishing() || isDestroyed()) return;

                Toast.makeText(this,
                        "Entry restored successfully!",
                        Toast.LENGTH_SHORT).show();

                finish();
            });
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}

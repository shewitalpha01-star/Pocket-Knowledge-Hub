
package com.pocketknowledgehub;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class MainActivity extends AppCompatActivity {

    private KnowledgeDatabase database;
    private KnowledgeEntryAdapter adapter;

    private RecyclerView knowledgeRecyclerView;
    private TextView emptyKnowledgeText;
    private TextView totalNotesCount;
    private TextView reviewedCount;
    private TextView pinnedCount;
    private EditText searchInput;

    private final ExecutorService databaseExecutor =
            Executors.newSingleThreadExecutor();

    private List<KnowledgeEntry> allEntries = new ArrayList<>();
    private String selectedCategory = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        database = KnowledgeDatabase.getDatabase(this);

        // Schedule automatic background synchronization
        scheduleKnowledgeSync();

        // Dashboard Export button
        findViewById(R.id.dashboardExportButton).setOnClickListener(v -> {
            Intent intent = new Intent(
                    MainActivity.this,
                    ExportImportActivity.class);
            startActivity(intent);
        });

        knowledgeRecyclerView =
                findViewById(R.id.knowledgeRecyclerView);

        emptyKnowledgeText =
                findViewById(R.id.emptyKnowledgeText);

        totalNotesCount =
                findViewById(R.id.totalNotesCount);

        reviewedCount =
                findViewById(R.id.reviewedCount);

        pinnedCount =
                findViewById(R.id.pinnedCount);

        searchInput =
                findViewById(R.id.searchInput);

        knowledgeRecyclerView.setLayoutManager(
                new LinearLayoutManager(this));

        adapter = new KnowledgeEntryAdapter();
        knowledgeRecyclerView.setAdapter(adapter);

        Button addEntryButton =
                findViewById(R.id.addEntryButton);

        addEntryButton.setOnClickListener(view -> {
            startActivity(new Intent(
                    MainActivity.this,
                    AddEntryActivity.class));
        });

        // Search functionality
        searchInput.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {
                displayFilteredEntries();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        // Category filters
        findViewById(R.id.categoryStudy).setOnClickListener(v ->
                selectCategory("Study"));

        findViewById(R.id.categoryTechnology).setOnClickListener(v ->
                selectCategory("Technology"));

        findViewById(R.id.categoryResearch).setOnClickListener(v ->
                selectCategory("Research"));

        // Bottom navigation
        findViewById(R.id.navHome).setOnClickListener(v -> {
            selectedCategory = "";
            searchInput.setText("");
            displayFilteredEntries();

            Toast.makeText(
                    this,
                    "All entries",
                    Toast.LENGTH_SHORT
            ).show();
        });

        findViewById(R.id.navEntries).setOnClickListener(v ->
                startActivity(new Intent(
                        this, EntriesActivity.class)));

        findViewById(R.id.navPinned).setOnClickListener(v ->
                startActivity(new Intent(
                        this, PinnedActivity.class)));

        findViewById(R.id.navSettings).setOnClickListener(v ->
                startActivity(new Intent(
                        this, SettingsActivity.class)));
    }

    // Schedule automatic synchronization when internet is available
    private void scheduleKnowledgeSync() {

        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();

        PeriodicWorkRequest syncRequest =
                new PeriodicWorkRequest.Builder(
                        KnowledgeSyncWorker.class,
                        15,
                        TimeUnit.MINUTES
                )
                        .setConstraints(constraints)
                        .build();

        WorkManager.getInstance(getApplicationContext())
                .enqueueUniquePeriodicWork(
                        "PocketKnowledgeSync",
                        ExistingPeriodicWorkPolicy.KEEP,
                        syncRequest
                );
    }

    private void selectCategory(String category) {
        selectedCategory = category;
        displayFilteredEntries();

        Toast.makeText(
                this,
                category + " category",
                Toast.LENGTH_SHORT
        ).show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadKnowledgeEntries();
    }

    private void loadKnowledgeEntries() {

        databaseExecutor.execute(() -> {

            List<KnowledgeEntry> entries =
                    database.knowledgeDao().getAllEntries();

            int total = entries.size();
            int reviewed = 0;
            int pinned = 0;

            for (KnowledgeEntry entry : entries) {
                if (entry.reviewCount > 0) reviewed++;
                if (entry.isPinned) pinned++;
            }

            final int reviewedTotal = reviewed;
            final int pinnedTotal = pinned;

            runOnUiThread(() -> {

                if (isFinishing() || isDestroyed()) return;

                allEntries = new ArrayList<>(entries);

                totalNotesCount.setText(String.valueOf(total));
                reviewedCount.setText(String.valueOf(reviewedTotal));
                pinnedCount.setText(String.valueOf(pinnedTotal));

                displayFilteredEntries();
            });
        });
    }

    private void displayFilteredEntries() {

        String keyword = searchInput.getText().toString()
                .trim().toLowerCase();

        List<KnowledgeEntry> filtered = new ArrayList<>();

        for (KnowledgeEntry entry : allEntries) {

            boolean matchesCategory = selectedCategory.isEmpty()
                    || selectedCategory.equalsIgnoreCase(entry.category);

            String title = entry.title == null ? "" : entry.title;
            String tags = entry.tags == null ? "" : entry.tags;
            String summary = entry.summary == null ? "" : entry.summary;
            String details = entry.details == null ? "" : entry.details;

            boolean matchesSearch =
                    title.toLowerCase().contains(keyword)
                            || tags.toLowerCase().contains(keyword)
                            || summary.toLowerCase().contains(keyword)
                            || details.toLowerCase().contains(keyword);

            if (matchesCategory && matchesSearch) {
                filtered.add(entry);
            }
        }

        // Pinned entries appear first
        Collections.sort(filtered, (first, second) -> {

            if (first.isPinned != second.isPinned) {
                return first.isPinned ? -1 : 1;
            }

            return Long.compare(
                    second.createdAt,
                    first.createdAt);
        });

        adapter.setEntries(filtered);

        if (filtered.isEmpty()) {
            emptyKnowledgeText.setVisibility(View.VISIBLE);
            knowledgeRecyclerView.setVisibility(View.GONE);
        } else {
            emptyKnowledgeText.setVisibility(View.GONE);
            knowledgeRecyclerView.setVisibility(View.VISIBLE);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        databaseExecutor.shutdown();
    }
}


package com.pocketknowledgehub;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class EntriesActivity extends AppCompatActivity {

    private KnowledgeDatabase database;
    private KnowledgeEntryAdapter adapter;
    private RecyclerView recyclerView;
    private TextView emptyText;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        database = KnowledgeDatabase.getDatabase(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(20, 20, 20, 20);
        root.setBackgroundColor(0xFFF4F7FC);

        Button backButton = new Button(this);
        backButton.setText("← Back to Home");
        root.addView(backButton);

        backButton.setOnClickListener(v -> finish());

        TextView heading = new TextView(this);
        heading.setText("All Knowledge Entries");
        heading.setTextSize(23);
        heading.setTextColor(0xFF172554);
        heading.setPadding(0, 20, 0, 10);
        root.addView(heading);

        emptyText = new TextView(this);
        emptyText.setText("📖 No entries saved yet.");
        emptyText.setTextSize(16);
        emptyText.setTextColor(0xFF64748B);
        emptyText.setGravity(Gravity.CENTER);
        root.addView(emptyText);

        recyclerView = new RecyclerView(this);
        recyclerView.setLayoutManager(
                new LinearLayoutManager(this));

        adapter = new KnowledgeEntryAdapter();
        recyclerView.setAdapter(adapter);

        LinearLayout.LayoutParams listParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        0,
                        1);

        root.addView(recyclerView, listParams);

        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadEntries();
    }

    private void loadEntries() {
        executor.execute(() -> {
            List<KnowledgeEntry> entries =
                    database.knowledgeDao().getAllEntries();

            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }

                adapter.setEntries(entries);

                if (entries.isEmpty()) {
                    emptyText.setVisibility(View.VISIBLE);
                    recyclerView.setVisibility(View.GONE);
                } else {
                    emptyText.setVisibility(View.GONE);
                    recyclerView.setVisibility(View.VISIBLE);
                }
            });
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}

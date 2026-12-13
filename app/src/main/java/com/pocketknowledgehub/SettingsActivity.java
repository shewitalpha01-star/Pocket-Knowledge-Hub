
package com.pocketknowledgehub;

import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.work.WorkInfo;
import androidx.work.WorkManager;

public class SettingsActivity extends AppCompatActivity {

    private LinearLayout layout;
    private TextView syncStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(0xFFF4F7FC);

        layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(24, 24, 24, 24);

        scrollView.addView(layout);
        setContentView(scrollView);

        // Page title
        TextView title = new TextView(this);
        title.setText("Settings");
        title.setTextSize(26);
        title.setTextColor(0xFF1E293B);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 16, 0, 24);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        layout.addView(title);

        // Application section
        addSectionTitle("Application");

        addInfoItem("App Name", "Pocket Knowledge Hub");
        addInfoItem("Version", "1.0");
        addInfoItem("Storage", "Local device storage");
        addInfoItem("Internet",
                "Used when synchronization is available");

        // Synchronization section
        addSectionTitle("Synchronization");

        addInfoItem(
                "Background Sync",
                "Your pending entries and deletion records can be sent when internet is available."
        );

        Button syncButton = new Button(this);
        syncButton.setText("↻ Sync Now");
        syncButton.setTextSize(15);
        syncButton.setAllCaps(false);
        layout.addView(syncButton);

        syncStatus = new TextView(this);
        syncStatus.setText("Ready to synchronize.");
        syncStatus.setTextSize(14);
        syncStatus.setTextColor(0xFF64748B);
        syncStatus.setPadding(4, 12, 4, 16);
        layout.addView(syncStatus);

        syncButton.setOnClickListener(v -> {

            syncButton.setEnabled(false);
            syncButton.setText("Sync Requested...");

            syncStatus.setText(
                    "Waiting for an internet connection..."
            );

            KnowledgeSyncWorker.scheduleOneTimeSync(
                    getApplicationContext()
            );

            WorkManager.getInstance(getApplicationContext())
                    .getWorkInfosForUniqueWorkLiveData(
                            "PocketKnowledgeSyncNow"
                    )
                    .observe(this, workInfos -> {

                        if (workInfos == null || workInfos.isEmpty()) {
                            return;
                        }

                        WorkInfo workInfo = workInfos.get(0);

                        if (workInfo.getState() == WorkInfo.State.SUCCEEDED) {

                            syncStatus.setText(
                                    "Synchronization request completed."
                            );

                            syncButton.setText("↻ Sync Now");
                            syncButton.setEnabled(true);

                        } else if (workInfo.getState() == WorkInfo.State.FAILED) {

                            syncStatus.setText(
                                    "Synchronization failed. Please try again."
                            );

                            syncButton.setText("↻ Try Again");
                            syncButton.setEnabled(true);

                        } else if (workInfo.getState() == WorkInfo.State.ENQUEUED) {

                            syncStatus.setText(
                                    "Synchronization is waiting to start."
                            );

                        } else if (workInfo.getState() == WorkInfo.State.RUNNING) {

                            syncStatus.setText(
                                    "Synchronization is running..."
                            );
                        }
                    });

            Toast.makeText(
                    this,
                    "Synchronization requested",
                    Toast.LENGTH_SHORT
            ).show();
        });

        // About section
        addSectionTitle("About");

        addInfoItem(
                "About the App",
                "Pocket Knowledge Hub helps you save, organize, search, and review your personal knowledge."
        );

        addInfoItem(
                "Data and Privacy",
                "Your knowledge entries are stored locally on your device."
        );

        // Back button
        Button backButton = new Button(this);
        backButton.setText("Back to Dashboard");
        backButton.setTextSize(15);
        backButton.setAllCaps(false);
        backButton.setOnClickListener(v -> finish());

        LinearLayout.LayoutParams buttonParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        buttonParams.setMargins(0, 28, 0, 16);
        layout.addView(backButton, buttonParams);

        // Footer
        TextView footer = new TextView(this);
        footer.setText("Pocket Knowledge Hub");
        footer.setTextSize(13);
        footer.setTextColor(0xFF64748B);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, 20, 0, 20);

        layout.addView(footer);
    }

    private void addSectionTitle(String text) {

        TextView heading = new TextView(this);
        heading.setText(text);
        heading.setTextSize(19);
        heading.setTextColor(0xFF2563EB);
        heading.setTypeface(null, android.graphics.Typeface.BOLD);
        heading.setPadding(0, 20, 0, 12);

        layout.addView(heading);
    }

    private void addInfoItem(String heading, String description) {

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(16, 14, 16, 14);
        card.setBackgroundColor(0xFFFFFFFF);

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        cardParams.setMargins(0, 0, 0, 12);

        TextView itemTitle = new TextView(this);
        itemTitle.setText(heading);
        itemTitle.setTextSize(16);
        itemTitle.setTextColor(0xFF1E293B);
        itemTitle.setTypeface(null, android.graphics.Typeface.BOLD);

        TextView itemDescription = new TextView(this);
        itemDescription.setText(description);
        itemDescription.setTextSize(14);
        itemDescription.setTextColor(0xFF64748B);
        itemDescription.setPadding(0, 6, 0, 0);

        card.addView(itemTitle);
        card.addView(itemDescription);

        layout.addView(card, cardParams);
    }
}

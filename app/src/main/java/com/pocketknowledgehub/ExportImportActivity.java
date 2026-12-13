
package com.pocketknowledgehub;

import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ExportImportActivity extends AppCompatActivity {

    private KnowledgeDatabase database;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private ActivityResultLauncher<String> jsonExportLauncher;
    private ActivityResultLauncher<String> csvExportLauncher;
    private ActivityResultLauncher<String[]> jsonImportLauncher;
    private ActivityResultLauncher<String[]> csvImportLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        database = KnowledgeDatabase.getDatabase(this);

        jsonExportLauncher = registerForActivityResult(
                new ActivityResultContracts.CreateDocument(
                        "application/json"),
                uri -> {
                    if (uri != null) exportFile(uri, "json");
                });

        csvExportLauncher = registerForActivityResult(
                new ActivityResultContracts.CreateDocument(
                        "text/csv"),
                uri -> {
                    if (uri != null) exportFile(uri, "csv");
                });

        jsonImportLauncher = registerForActivityResult(
                new ActivityResultContracts.OpenDocument(),
                uri -> {
                    if (uri != null) importFile(uri, "json");
                });

        csvImportLauncher = registerForActivityResult(
                new ActivityResultContracts.OpenDocument(),
                uri -> {
                    if (uri != null) importFile(uri, "csv");
                });

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 24, 24, 24);
        root.setBackgroundColor(0xFFF4F7FC);

        TextView heading = new TextView(this);
        heading.setText("Knowledge Backup");
        heading.setTextSize(25);
        heading.setTextColor(0xFF172554);
        root.addView(heading);

        Button jsonExportButton = new Button(this);
        jsonExportButton.setText("Export as JSON");
        root.addView(jsonExportButton);

        Button csvExportButton = new Button(this);
        csvExportButton.setText("Export as CSV");
        root.addView(csvExportButton);

        TextView importHeading = new TextView(this);
        importHeading.setText("Import Knowledge");
        importHeading.setTextSize(21);
        importHeading.setTextColor(0xFF172554);
        importHeading.setPadding(0, 25, 0, 10);
        root.addView(importHeading);

        Button jsonImportButton = new Button(this);
        jsonImportButton.setText("Import JSON File");
        root.addView(jsonImportButton);

        Button csvImportButton = new Button(this);
        csvImportButton.setText("Import CSV File");
        root.addView(csvImportButton);

        Button backButton = new Button(this);
        backButton.setText("Back");
        root.addView(backButton);

        setContentView(root);

        jsonExportButton.setOnClickListener(v ->
                jsonExportLauncher.launch("pocket_knowledge.json"));

        csvExportButton.setOnClickListener(v ->
                csvExportLauncher.launch("pocket_knowledge.csv"));

        jsonImportButton.setOnClickListener(v ->
                jsonImportLauncher.launch(
                        new String[]{"application/json", "text/*"}));

        csvImportButton.setOnClickListener(v ->
                csvImportLauncher.launch(
                        new String[]{"text/*", "application/vnd.ms-excel"}));

        backButton.setOnClickListener(v -> finish());
    }

    private void exportFile(Uri uri, String format) {
        executor.execute(() -> {
            try {
                List<KnowledgeEntry> entries =
                        database.knowledgeDao().getAllEntries();

                String content = format.equals("json")
                        ? createJson(entries)
                        : createCsv(entries);

                try (OutputStream output =
                             getContentResolver().openOutputStream(uri)) {

                    if (output == null) {
                        throw new Exception("Cannot open selected file.");
                    }

                    output.write(content.getBytes(StandardCharsets.UTF_8));
                    output.flush();
                }

                showMessage("Export completed successfully!");

            } catch (Exception e) {
                showMessage("Export failed: " + e.getMessage());
            }
        });
    }

    private String createJson(List<KnowledgeEntry> entries)
            throws Exception {

        JSONArray array = new JSONArray();

        for (KnowledgeEntry entry : entries) {
            JSONObject object = new JSONObject();

            object.put("title", entry.title);
            object.put("category", entry.category);
            object.put("tags", entry.tags);
            object.put("summary", entry.summary);
            object.put("details", entry.details);
            object.put("isPinned", entry.isPinned);
            object.put("reviewCount", entry.reviewCount);
            object.put("attachmentUri", entry.attachmentUri);
            object.put("createdAt", entry.createdAt);

            array.put(object);
        }

        return array.toString(4);
    }

    private String createCsv(List<KnowledgeEntry> entries) {

        StringBuilder csv = new StringBuilder();

        csv.append("Title,Category,Tags,Summary,Details,")
                .append("Pinned,ReviewCount,AttachmentUri,CreatedAt\n");

        for (KnowledgeEntry entry : entries) {
            csv.append(escapeCsv(entry.title)).append(",");
            csv.append(escapeCsv(entry.category)).append(",");
            csv.append(escapeCsv(entry.tags)).append(",");
            csv.append(escapeCsv(entry.summary)).append(",");
            csv.append(escapeCsv(entry.details)).append(",");
            csv.append(entry.isPinned).append(",");
            csv.append(entry.reviewCount).append(",");
            csv.append(escapeCsv(entry.attachmentUri)).append(",");
            csv.append(entry.createdAt).append("\n");
        }

        return csv.toString();
    }

    private String escapeCsv(String value) {
        if (value == null) return "\"\"";
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private void importFile(Uri uri, String format) {
        executor.execute(() -> {
            int imported = 0;

            try (InputStream input =
                         getContentResolver().openInputStream(uri)) {

                if (input == null) {
                    throw new Exception("Cannot open selected file.");
                }

                if (format.equals("json")) {
                    StringBuilder content = new StringBuilder();
                    BufferedReader reader = new BufferedReader(
                            new InputStreamReader(
                                    input, StandardCharsets.UTF_8));

                    String line;
                    while ((line = reader.readLine()) != null) {
                        content.append(line);
                    }

                    imported = importJson(content.toString());

                } else {
                    imported = importCsv(input);
                }

                final int count = imported;
                showMessage(count + " entries imported successfully!");

            } catch (Exception e) {
                showMessage("Import failed: " + e.getMessage());
            }
        });
    }

    private int importJson(String content) throws Exception {
        JSONArray array = new JSONArray(content);
        int count = 0;

        for (int i = 0; i < array.length(); i++) {
            JSONObject object = array.getJSONObject(i);

            String title = object.optString("title", "").trim();
            String category = object.optString("category", "").trim();
            String summary = object.optString("summary", "").trim();
            String details = object.optString("details", "").trim();

            if (title.isEmpty() || category.isEmpty()
                    || summary.isEmpty() || details.isEmpty()) {
                continue;
            }

            KnowledgeEntry entry = new KnowledgeEntry(
                    title,
                    category,
                    object.optString("tags", ""),
                    summary,
                    details,
                    object.optBoolean("isPinned", false),
                    object.optString("attachmentUri", null),
                    object.optLong("createdAt", System.currentTimeMillis())
            );

            entry.reviewCount = object.optInt("reviewCount", 0);

            database.knowledgeDao().insert(entry);
            count++;
        }

        return count;
    }

    private int importCsv(InputStream input) throws Exception {
        BufferedReader reader = new BufferedReader(
                new InputStreamReader(input, StandardCharsets.UTF_8));

        List<String> records = parseCsv(reader);
        int count = 0;

        for (int i = 1; i < records.size(); i++) {
            String[] fields = records.get(i).split("\u001F", -1);

            if (fields.length < 9) continue;

            String title = fields[0].trim();
            String category = fields[1].trim();
            String summary = fields[3].trim();
            String details = fields[4].trim();

            if (title.isEmpty() || category.isEmpty()
                    || summary.isEmpty() || details.isEmpty()) {
                continue;
            }

            KnowledgeEntry entry = new KnowledgeEntry(
                    title,
                    category,
                    fields[2],
                    summary,
                    details,
                    Boolean.parseBoolean(fields[5]),
                    fields[7].isEmpty() ? null : fields[7],
                    parseLong(fields[8], System.currentTimeMillis())
            );

            entry.reviewCount = (int) parseLong(fields[6], 0);

            database.knowledgeDao().insert(entry);
            count++;
        }

        return count;
    }

    private List<String> parseCsv(BufferedReader reader)
            throws Exception {

        List<String> records = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        StringBuilder record = new StringBuilder();

        boolean quoted = false;
        int value;

        while ((value = reader.read()) != -1) {
            char c = (char) value;

            if (quoted) {
                if (c == '"') {
                    reader.mark(1);
                    int next = reader.read();

                    if (next == '"') {
                        field.append('"');
                    } else {
                        quoted = false;
                        if (next != -1) reader.reset();
                    }
                } else {
                    field.append(c);
                }
            } else if (c == '"') {
                quoted = true;
            } else if (c == ',') {
                record.append(field).append('\u001F');
                field.setLength(0);
            } else if (c == '\n') {
                record.append(field);
                records.add(record.toString());
                record.setLength(0);
                field.setLength(0);
            } else if (c != '\r') {
                field.append(c);
            }
        }

        if (field.length() > 0 || record.length() > 0) {
            record.append(field);
            records.add(record.toString());
        }

        if (!records.isEmpty() && records.get(0).startsWith("\uFEFF")) {
            records.set(0, records.get(0).substring(1));
        }

        return records;
    }

    private long parseLong(String value, long fallback) {
        try {
            return Long.parseLong(value.trim());
        } catch (Exception e) {
            return fallback;
        }
    }

    private void showMessage(String message) {
        runOnUiThread(() -> {
            if (!isFinishing() && !isDestroyed()) {
                Toast.makeText(this, message,
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}

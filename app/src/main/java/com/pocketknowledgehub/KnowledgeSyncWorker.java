
package com.pocketknowledgehub;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Constraints;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import androidx.work.WorkManager;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class KnowledgeSyncWorker extends Worker {

    public KnowledgeSyncWorker(
            @NonNull Context context,
            @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    // Schedule synchronization manually
    public static void scheduleOneTimeSync(Context context) {

        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();

        OneTimeWorkRequest syncRequest =
                new OneTimeWorkRequest.Builder(
                        KnowledgeSyncWorker.class
                )
                        .setConstraints(constraints)
                        .build();

        WorkManager.getInstance(context)
                .enqueueUniqueWork(
                        "PocketKnowledgeSyncNow",
                        ExistingWorkPolicy.KEEP,
                        syncRequest
                );
    }

    @NonNull
    @Override
    public Result doWork() {

        KnowledgeDatabase database =
                KnowledgeDatabase.getDatabase(getApplicationContext());

        KnowledgeDao dao = database.knowledgeDao();

        PendingDeletionDao deletionDao =
                database.pendingDeletionDao();

        HttpURLConnection connection = null;

        try {

            List<KnowledgeEntry> entries =
                    dao.getPendingSyncEntries();

            List<PendingDeletion> deletions =
                    deletionDao.getAllPendingDeletions();

            if (entries.isEmpty() && deletions.isEmpty()) {
                return Result.success();
            }

            JSONObject payload = new JSONObject();

            JSONArray entriesArray = new JSONArray();

            for (KnowledgeEntry entry : entries) {

                JSONObject object = new JSONObject();

                object.put("id", entry.id);
                object.put("title", entry.title);
                object.put("category", entry.category);
                object.put("tags", entry.tags);
                object.put("summary", entry.summary);
                object.put("details", entry.details);
                object.put("isPinned", entry.isPinned);
                object.put("reviewCount", entry.reviewCount);
                object.put("attachmentUri", entry.attachmentUri);
                object.put("createdAt", entry.createdAt);

                entriesArray.put(object);
            }

            JSONArray deletionsArray = new JSONArray();

            for (PendingDeletion deletion : deletions) {

                JSONObject object = new JSONObject();

                object.put("entryId", deletion.entryId);
                object.put("title", deletion.title);

                deletionsArray.put(object);
            }

            payload.put("entries", entriesArray);
            payload.put("deletions", deletionsArray);

            URL url = new URL("https://httpbin.org/post");

            connection = (HttpURLConnection) url.openConnection();

            connection.setRequestMethod("POST");
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(15000);
            connection.setDoOutput(true);

            connection.setRequestProperty(
                    "Content-Type",
                    "application/json; charset=UTF-8"
            );

            byte[] data = payload.toString()
                    .getBytes(StandardCharsets.UTF_8);

            try (OutputStream output = connection.getOutputStream()) {
                output.write(data);
                output.flush();
            }

            int responseCode = connection.getResponseCode();

            if (responseCode >= 200 && responseCode < 300) {

                for (KnowledgeEntry entry : entries) {

                    KnowledgeEntry current =
                            dao.getEntryById(entry.id);

                    if (current != null) {
                        dao.markAsSynced(entry.id);
                    }
                }

                for (PendingDeletion deletion : deletions) {

                    deletionDao.deleteByEntryId(deletion.entryId);
                }

                return Result.success();
            }

            return Result.retry();

        } catch (Exception e) {

            return Result.retry();

        } finally {

            if (connection != null) {
                connection.disconnect();
            }
        }
    }
}

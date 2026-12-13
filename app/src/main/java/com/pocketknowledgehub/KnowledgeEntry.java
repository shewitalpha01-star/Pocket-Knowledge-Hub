
package com.pocketknowledgehub;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "knowledge_entries")
public class KnowledgeEntry {

    @PrimaryKey(autoGenerate = true)
    public int id;

    public String title;
    public String category;
    public String tags;
    public String summary;
    public String details;

    public boolean isPinned;
    public boolean pendingSync = true;
    public int reviewCount;

    public String attachmentUri;
    public long createdAt;

    public KnowledgeEntry(
            String title,
            String category,
            String tags,
            String summary,
            String details,
            boolean isPinned,
            String attachmentUri,
            long createdAt
    ) {
        this.title = title;
        this.category = category;
        this.tags = tags;
        this.summary = summary;
        this.details = details;
        this.isPinned = isPinned;
        this.reviewCount = 0;
        this.attachmentUri = attachmentUri;
        this.createdAt = createdAt;
    }
}

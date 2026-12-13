
package com.pocketknowledgehub;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "pending_deletions")
public class PendingDeletion {

    @PrimaryKey(autoGenerate = true)
    public int deletionId;

    public int entryId;

    public String title;

    public PendingDeletion(int entryId, String title) {
        this.entryId = entryId;
        this.title = title;
    }
}

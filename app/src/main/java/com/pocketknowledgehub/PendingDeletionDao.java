
package com.pocketknowledgehub;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface PendingDeletionDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(PendingDeletion deletion);

    @Query("SELECT * FROM pending_deletions")
    List<PendingDeletion> getAllPendingDeletions();

    @Query("DELETE FROM pending_deletions WHERE entryId = :entryId")
    void deleteByEntryId(int entryId);

    @Query("DELETE FROM pending_deletions")
    void deleteAll();
}

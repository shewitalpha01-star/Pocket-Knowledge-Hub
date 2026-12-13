
package com.pocketknowledgehub;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface KnowledgeDao {

    @Insert
    void insert(KnowledgeEntry entry);

    @Update
    void update(KnowledgeEntry entry);

    @Delete
    void delete(KnowledgeEntry entry);

    @Query("SELECT * FROM knowledge_entries ORDER BY createdAt DESC")
    List<KnowledgeEntry> getAllEntries();

    @Query("SELECT * FROM knowledge_entries WHERE id = :entryId LIMIT 1")
    KnowledgeEntry getEntryById(int entryId);

    @Query("SELECT * FROM knowledge_entries WHERE title LIKE '%' || :keyword || '%' OR summary LIKE '%' || :keyword || '%' OR details LIKE '%' || :keyword || '%' OR tags LIKE '%' || :keyword || '%' ORDER BY createdAt DESC")
    List<KnowledgeEntry> searchEntries(String keyword);

    @Query("SELECT * FROM knowledge_entries WHERE category = :category ORDER BY createdAt DESC")
    List<KnowledgeEntry> getEntriesByCategory(String category);

    @Query("SELECT * FROM knowledge_entries WHERE isPinned = 1 ORDER BY createdAt DESC")
    List<KnowledgeEntry> getPinnedEntries();

    @Query("UPDATE knowledge_entries SET reviewCount = reviewCount + 1 WHERE id = :entryId")
    void markAsReviewed(int entryId);

    @Query("SELECT COUNT(*) FROM knowledge_entries")
    int getEntryCount();
    @Query("SELECT * FROM knowledge_entries WHERE pendingSync = 1")
    List<KnowledgeEntry> getPendingSyncEntries();

    @Query("UPDATE knowledge_entries SET pendingSync = 0 WHERE id = :entryId")
    void markAsSynced(int entryId);
}

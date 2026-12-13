
package com.pocketknowledgehub;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

@Database(
        entities = {
                KnowledgeEntry.class,
                PendingDeletion.class
        },
        version = 3,
        exportSchema = false
)
public abstract class KnowledgeDatabase extends RoomDatabase {

    private static volatile KnowledgeDatabase INSTANCE;

    public abstract KnowledgeDao knowledgeDao();

    public abstract PendingDeletionDao pendingDeletionDao();

    static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL(
                    "ALTER TABLE knowledge_entries " +
                            "ADD COLUMN pendingSync INTEGER NOT NULL DEFAULT 1"
            );
        }
    };

    static final Migration MIGRATION_2_3 = new Migration(2, 3) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL(
                    "CREATE TABLE IF NOT EXISTS pending_deletions (" +
                            "deletionId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                            "entryId INTEGER NOT NULL, " +
                            "title TEXT)"
            );
        }
    };

    public static KnowledgeDatabase getDatabase(Context context) {

        if (INSTANCE == null) {
            synchronized (KnowledgeDatabase.class) {

                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    KnowledgeDatabase.class,
                                    "pocket_knowledge_database"
                            )
                            .addMigrations(
                                    MIGRATION_1_2,
                                    MIGRATION_2_3
                            )
                            .build();
                }
            }
        }

        return INSTANCE;
    }
}

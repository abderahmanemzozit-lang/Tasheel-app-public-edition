package com.example.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TaskEntity::class,
        SubtaskEntity::class,
        GoalEntity::class,
        GoalMilestoneEntity::class,
        FocusSessionEntity::class,
        NoteEntity::class,
        NoteBlockEntity::class,
        NoteAttachmentEntity::class,
        NoteFolderEntity::class,
        NoteTemplateEntity::class,
        NoteVersionEntity::class,
        UsageCounterEntity::class,
        ReminderEntity::class,
        InboxItemEntity::class,
        AiConversationEntity::class,
        AiMessageEntity::class,
        AiActionLogEntity::class,
        UserPrefsEntity::class,
        EntitlementEntity::class,
        SyncOperationEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class TasheelDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun subtaskDao(): SubtaskDao
    abstract fun goalDao(): GoalDao
    abstract fun goalMilestoneDao(): GoalMilestoneDao
    abstract fun focusSessionDao(): FocusSessionDao
    abstract fun noteDao(): NoteDao
    abstract fun noteFolderDao(): NoteFolderDao
    abstract fun noteTemplateDao(): NoteTemplateDao
    abstract fun noteVersionDao(): NoteVersionDao
    abstract fun usageCounterDao(): UsageCounterDao
    abstract fun reminderDao(): ReminderDao
    abstract fun inboxDao(): InboxDao
    abstract fun aiDao(): AiDao
    abstract fun prefsDao(): PrefsAndEntitlementDao
    abstract fun syncQueueDao(): SyncQueueDao

    companion object {
        /**
         * Safe non-destructive migration from schema v1 -> v2.
         * Preserves 100% of existing notes, blocks, attachments, timestamps, ownership, and entitlements.
         */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `notes` ADD COLUMN `folderId` TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE `notes` ADD COLUMN `docType` TEXT NOT NULL DEFAULT 'document'")
                db.execSQL("ALTER TABLE `notes` ADD COLUMN `styleJson` TEXT NOT NULL DEFAULT '{}'")
                db.execSQL("ALTER TABLE `notes` ADD COLUMN `favorite` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `notes` ADD COLUMN `trashedAtMs` INTEGER DEFAULT NULL")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_folderId` ON `notes` (`folderId`)")

                db.execSQL("ALTER TABLE `entitlements` ADD COLUMN `status` TEXT NOT NULL DEFAULT 'free'")
                db.execSQL("ALTER TABLE `entitlements` ADD COLUMN `autoRenew` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `entitlements` ADD COLUMN `lastVerifiedAtMs` INTEGER DEFAULT NULL")
                // Keep status consistent for existing v1 Plus rows
                db.execSQL("UPDATE `entitlements` SET `status` = 'active' WHERE `tier` = 'plus'")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `note_folders` (
                        `id` TEXT NOT NULL,
                        `ownerId` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL,
                        `deletedAtMs` INTEGER,
                        `syncState` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_note_folders_ownerId` ON `note_folders` (`ownerId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_note_folders_sortOrder` ON `note_folders` (`sortOrder`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `note_templates` (
                        `id` TEXT NOT NULL,
                        `ownerId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `docType` TEXT NOT NULL,
                        `blocksJson` TEXT NOT NULL,
                        `isPlus` INTEGER NOT NULL,
                        `isBuiltIn` INTEGER NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_note_templates_ownerId` ON `note_templates` (`ownerId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_note_templates_category` ON `note_templates` (`category`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `note_versions` (
                        `id` TEXT NOT NULL,
                        `ownerId` TEXT NOT NULL,
                        `noteId` TEXT NOT NULL,
                        `label` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `blocksJson` TEXT NOT NULL,
                        `contentHash` TEXT NOT NULL,
                        `isSnapshot` INTEGER NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_note_versions_ownerId` ON `note_versions` (`ownerId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_note_versions_noteId` ON `note_versions` (`noteId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_note_versions_createdAtMs` ON `note_versions` (`createdAtMs`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `usage_counters` (
                        `id` TEXT NOT NULL,
                        `ownerId` TEXT NOT NULL,
                        `periodKey` TEXT NOT NULL,
                        `aiRequestsCount` INTEGER NOT NULL,
                        `aiTokensCount` INTEGER NOT NULL,
                        `aiReviewsCount` INTEGER NOT NULL,
                        `advancedExportsCount` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_usage_counters_ownerId` ON `usage_counters` (`ownerId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_usage_counters_periodKey` ON `usage_counters` (`periodKey`)")
            }
        }

        @Volatile
        private var INSTANCE: TasheelDatabase? = null

        fun getInstance(context: Context): TasheelDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TasheelDatabase::class.java,
                    "tasheel_workspace.db",
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}

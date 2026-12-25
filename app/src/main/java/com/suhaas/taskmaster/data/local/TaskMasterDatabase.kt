package com.suhaas.taskmaster.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.suhaas.taskmaster.data.local.converter.TaskMasterConverters
import com.suhaas.taskmaster.data.local.dao.AreaDao
import com.suhaas.taskmaster.data.local.dao.AttachmentDao
import com.suhaas.taskmaster.data.local.dao.BackupDao
import com.suhaas.taskmaster.data.local.dao.ProjectDao
import com.suhaas.taskmaster.data.local.dao.ReminderDao
import com.suhaas.taskmaster.data.local.dao.SubtaskDao
import com.suhaas.taskmaster.data.local.dao.TagDao
import com.suhaas.taskmaster.data.local.dao.TaskDao
import com.suhaas.taskmaster.data.local.dao.TimeSessionDao
import com.suhaas.taskmaster.data.local.entity.AreaEntity
import com.suhaas.taskmaster.data.local.entity.AttachmentEntity
import com.suhaas.taskmaster.data.local.entity.ProjectEntity
import com.suhaas.taskmaster.data.local.entity.ProjectHeadingEntity
import com.suhaas.taskmaster.data.local.entity.ReminderEntity
import com.suhaas.taskmaster.data.local.entity.SubtaskEntity
import com.suhaas.taskmaster.data.local.entity.TagEntity
import com.suhaas.taskmaster.data.local.entity.TaskEntity
import com.suhaas.taskmaster.data.local.entity.TaskTagCrossRef
import com.suhaas.taskmaster.data.local.entity.TimeSessionEntity

@Database(
    entities = [
        AreaEntity::class,
        ProjectEntity::class,
        ProjectHeadingEntity::class,
        TaskEntity::class,
        SubtaskEntity::class,
        ReminderEntity::class,
        AttachmentEntity::class,
        TimeSessionEntity::class,
        TagEntity::class,
        TaskTagCrossRef::class
    ],
    version = 8,
    exportSchema = true
)
@TypeConverters(TaskMasterConverters::class)
abstract class TaskMasterDatabase : RoomDatabase() {
    abstract fun areaDao(): AreaDao
    abstract fun projectDao(): ProjectDao
    abstract fun taskDao(): TaskDao
    abstract fun subtaskDao(): SubtaskDao
    abstract fun reminderDao(): ReminderDao
    abstract fun attachmentDao(): AttachmentDao
    abstract fun timeSessionDao(): TimeSessionDao
    abstract fun tagDao(): TagDao
    abstract fun backupDao(): BackupDao

    companion object {
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN deadlineTimeMinutes INTEGER DEFAULT NULL")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN endDateEpochDay INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE tasks ADD COLUMN endTimeMinutes INTEGER DEFAULT NULL")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE projects ADD COLUMN colorHex INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE projects ADD COLUMN iconName TEXT DEFAULT NULL")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN deletedAt INTEGER DEFAULT NULL")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_tasks_deletedAt ON tasks(deletedAt)")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `tags` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_tags_name` ON `tags` (`name`)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `task_tags` (`taskId` INTEGER NOT NULL, `tagId` INTEGER NOT NULL, PRIMARY KEY(`taskId`, `tagId`), FOREIGN KEY(`taskId`) REFERENCES `tasks`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE, FOREIGN KEY(`tagId`) REFERENCES `tags`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_task_tags_taskId` ON `task_tags` (`taskId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_task_tags_tagId` ON `task_tags` (`tagId`)"
                )
            }
        }
    }
}

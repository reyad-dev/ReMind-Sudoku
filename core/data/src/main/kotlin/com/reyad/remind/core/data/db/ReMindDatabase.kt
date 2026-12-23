package com.reyad.remind.core.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PuzzleEntity::class,
        SessionEntity::class,
        ActiveSlotEntity::class,
        MoveEntity::class,
        ResultEntity::class,
        DailyEntity::class,
        MindGameResultEntity::class,
    ],
    version = 3,
    exportSchema = true,
)
abstract class ReMindDatabase : RoomDatabase() {
    abstract fun puzzleDao(): PuzzleDao
    abstract fun sessionDao(): SessionDao
    abstract fun activeSlotDao(): ActiveSlotDao
    abstract fun moveDao(): MoveDao
    abstract fun resultDao(): ResultDao
    abstract fun dailyDao(): DailyDao
    abstract fun mindGameResultDao(): MindGameResultDao

    companion object {
        /** Non-destructive v1 → v2 migration adding the `daily` challenge table (M2-06 / M2-10). */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `daily` (
                        `utcDate` TEXT NOT NULL,
                        `challengeVersion` INTEGER NOT NULL,
                        `puzzleId` TEXT NOT NULL,
                        `creditedSessionId` TEXT,
                        `completedAt` INTEGER,
                        PRIMARY KEY(`utcDate`, `challengeVersion`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_daily_creditedSessionId` ON `daily` (`creditedSessionId`)",
                )
            }
        }

        /** Non-destructive v2 → v3 migration adding the `mind_game_result` table. */
        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `mind_game_result` (
                        `id` TEXT NOT NULL,
                        `gameId` TEXT NOT NULL,
                        `difficultyId` TEXT NOT NULL,
                        `completed` INTEGER NOT NULL,
                        `attempts` INTEGER NOT NULL,
                        `correct` INTEGER NOT NULL,
                        `mistakes` INTEGER NOT NULL,
                        `activeMs` INTEGER NOT NULL,
                        `finishedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_mind_game_result_gameId_finishedAt` ON `mind_game_result` (`gameId`, `finishedAt`)",
                )
            }
        }
    }
}

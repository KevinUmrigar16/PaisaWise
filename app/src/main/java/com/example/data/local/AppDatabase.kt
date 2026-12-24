package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ExpenseEntity::class,
        BudgetEntity::class,
        SplitBillEntity::class,
        SplitParticipantEntity::class,
        AutoTagRuleEntity::class,
        SubscriptionEntity::class,
        SplidGroupEntity::class,
        SplidMemberEntity::class,
        SplidEntryEntity::class,
        SplidEntryPayerEntity::class,
        SplidEntryShareEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun expenseDao(): ExpenseDao
    abstract fun budgetDao(): BudgetDao
    abstract fun splitBillDao(): SplitBillDao
    abstract fun autoTagRuleDao(): AutoTagRuleDao
    abstract fun subscriptionDao(): SubscriptionDao
    abstract fun splidDao(): SplidDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        // Migration from v1 to v2: Added split_bills and split_participants tables
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `split_bills` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `expenseId` INTEGER,
                        `title` TEXT NOT NULL,
                        `totalAmount` REAL NOT NULL,
                        `splitType` TEXT NOT NULL,
                        `payerName` TEXT NOT NULL,
                        `upiId` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `isFullySettled` INTEGER NOT NULL,
                        `note` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `split_participants` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `splitBillId` INTEGER NOT NULL,
                        `participantName` TEXT NOT NULL,
                        `shareAmount` REAL NOT NULL,
                        `isPaid` INTEGER NOT NULL,
                        `paidAt` INTEGER,
                        `phoneOrUpi` TEXT NOT NULL,
                        `isSelf` INTEGER NOT NULL,
                        FOREIGN KEY(`splitBillId`) REFERENCES `split_bills`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_split_participants_splitBillId` ON `split_participants` (`splitBillId`)")
            }
        }

        // Migration from v2 to v3: Added auto_tag_rules and subscriptions tables
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `auto_tag_rules` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `ruleName` TEXT NOT NULL,
                        `keyword` TEXT NOT NULL,
                        `matchField` TEXT NOT NULL,
                        `assignedCategory` TEXT,
                        `assignedTags` TEXT NOT NULL,
                        `isEnabled` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `subscriptions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `merchantTitle` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `category` TEXT NOT NULL,
                        `billingCycle` TEXT NOT NULL,
                        `nextDueDate` INTEGER NOT NULL,
                        `reminderDaysBefore` INTEGER NOT NULL,
                        `paymentMethod` TEXT NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        // Direct migration from v1 to v3 for users upgrading straight from Version 1
        val MIGRATION_1_3 = object : Migration(1, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                MIGRATION_1_2.migrate(db)
                MIGRATION_2_3.migrate(db)
            }
        }

        // Migration from v3 to v4: Added role-aware reimbursement linking and credit scope fields on expenses
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `expenses` ADD COLUMN `isReimbursement` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `expenses` ADD COLUMN `linkedExpenseId` INTEGER")
                db.execSQL("ALTER TABLE `expenses` ADD COLUMN `creditScope` TEXT NOT NULL DEFAULT 'LIVE_CASHFLOW'")
            }
        }

        val MIGRATION_2_4 = object : Migration(2, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                MIGRATION_2_3.migrate(db)
                MIGRATION_3_4.migrate(db)
            }
        }

        val MIGRATION_1_4 = object : Migration(1, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                MIGRATION_1_3.migrate(db)
                MIGRATION_3_4.migrate(db)
            }
        }

        // Migration from v4 to v5: Added Splid-style groups, members, entries, payers, and shares
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `splid_groups` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `currencyCode` TEXT NOT NULL,
                        `currencySymbol` TEXT NOT NULL,
                        `defaultUpiId` TEXT NOT NULL,
                        `iconEmoji` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `isArchived` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `splid_members` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `groupId` INTEGER NOT NULL,
                        `name` TEXT NOT NULL,
                        `upiId` TEXT NOT NULL,
                        `isSelf` INTEGER NOT NULL,
                        FOREIGN KEY(`groupId`) REFERENCES `splid_groups`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_splid_members_groupId` ON `splid_members` (`groupId`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `splid_entries` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `groupId` INTEGER NOT NULL,
                        `title` TEXT NOT NULL,
                        `entryType` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `currencyCode` TEXT NOT NULL,
                        `exchangeRate` REAL NOT NULL,
                        `splitMode` TEXT NOT NULL,
                        `paidBySummary` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `linkedExpenseId` INTEGER,
                        FOREIGN KEY(`groupId`) REFERENCES `splid_groups`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_splid_entries_groupId` ON `splid_entries` (`groupId`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `splid_entry_payers` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `entryId` INTEGER NOT NULL,
                        `memberId` INTEGER NOT NULL,
                        `paidAmount` REAL NOT NULL,
                        FOREIGN KEY(`entryId`) REFERENCES `splid_entries`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`memberId`) REFERENCES `splid_members`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_splid_entry_payers_entryId` ON `splid_entry_payers` (`entryId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_splid_entry_payers_memberId` ON `splid_entry_payers` (`memberId`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `splid_entry_shares` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `entryId` INTEGER NOT NULL,
                        `memberId` INTEGER NOT NULL,
                        `weight` REAL NOT NULL,
                        `shareAmount` REAL NOT NULL,
                        FOREIGN KEY(`entryId`) REFERENCES `splid_entries`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`memberId`) REFERENCES `splid_members`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_splid_entry_shares_entryId` ON `splid_entry_shares` (`entryId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_splid_entry_shares_memberId` ON `splid_entry_shares` (`memberId`)")
            }
        }

        val MIGRATION_3_5 = object : Migration(3, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                MIGRATION_3_4.migrate(db)
                MIGRATION_4_5.migrate(db)
            }
        }

        val MIGRATION_2_5 = object : Migration(2, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                MIGRATION_2_4.migrate(db)
                MIGRATION_4_5.migrate(db)
            }
        }

        val MIGRATION_1_5 = object : Migration(1, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                MIGRATION_1_4.migrate(db)
                MIGRATION_4_5.migrate(db)
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "paisawise.db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_1_3,
                        MIGRATION_3_4,
                        MIGRATION_2_4,
                        MIGRATION_1_4,
                        MIGRATION_4_5,
                        MIGRATION_3_5,
                        MIGRATION_2_5,
                        MIGRATION_1_5
                    )
                    .fallbackToDestructiveMigrationOnDowngrade()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

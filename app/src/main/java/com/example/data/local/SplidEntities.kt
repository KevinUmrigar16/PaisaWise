package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "splid_groups")
data class SplidGroupEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val currencyCode: String = "INR",
    val currencySymbol: String = "₹",
    val defaultUpiId: String = "",
    val iconEmoji: String = "🧳",
    val createdAt: Long = System.currentTimeMillis(),
    val isArchived: Boolean = false
)

@Entity(
    tableName = "splid_members",
    foreignKeys = [
        ForeignKey(
            entity = SplidGroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("groupId")]
)
data class SplidMemberEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val groupId: Long,
    val name: String,
    val upiId: String = "",
    val isSelf: Boolean = false
)

@Entity(
    tableName = "splid_entries",
    foreignKeys = [
        ForeignKey(
            entity = SplidGroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("groupId")]
)
data class SplidEntryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val groupId: Long,
    val title: String,
    val entryType: String = "EXPENSE", // "EXPENSE", "INCOME", "PAYMENT"
    val amount: Double,                // Amount entered in entry's currencyCode
    val currencyCode: String = "INR",
    val exchangeRate: Double = 1.0,    // Multiplier to convert entry currency -> group base currency
    val splitMode: String = "EQUAL",   // "EQUAL", "AMOUNT", "SHARES"
    val paidBySummary: String = "",
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val linkedExpenseId: Long? = null
) {
    val convertedAmount: Double
        get() = kotlin.math.round(amount * exchangeRate * 100.0) / 100.0
}

@Entity(
    tableName = "splid_entry_payers",
    foreignKeys = [
        ForeignKey(
            entity = SplidEntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["entryId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = SplidMemberEntity::class,
            parentColumns = ["id"],
            childColumns = ["memberId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("entryId"), Index("memberId")]
)
data class SplidEntryPayerEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val entryId: Long,
    val memberId: Long,
    val paidAmount: Double // Always stored in group base currency
)

@Entity(
    tableName = "splid_entry_shares",
    foreignKeys = [
        ForeignKey(
            entity = SplidEntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["entryId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = SplidMemberEntity::class,
            parentColumns = ["id"],
            childColumns = ["memberId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("entryId"), Index("memberId")]
)
data class SplidEntryShareEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val entryId: Long,
    val memberId: Long,
    val weight: Double = 1.0, // Used in "SHARES" mode
    val shareAmount: Double   // Always stored in group base currency
)

data class SplidEntryWithSplits(
    @Embedded val entry: SplidEntryEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "entryId"
    )
    val payers: List<SplidEntryPayerEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "entryId"
    )
    val shares: List<SplidEntryShareEntity>
)

data class SplidGroupBundle(
    @Embedded val group: SplidGroupEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "groupId"
    )
    val members: List<SplidMemberEntity>,
    @Relation(
        entity = SplidEntryEntity::class,
        parentColumn = "id",
        entityColumn = "groupId"
    )
    val entries: List<SplidEntryWithSplits>
)

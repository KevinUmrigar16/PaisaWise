package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SplidDao {

    @Transaction
    @Query("SELECT * FROM splid_groups ORDER BY isArchived ASC, createdAt DESC")
    fun getAllGroups(): Flow<List<SplidGroupBundle>>

    @Transaction
    @Query("SELECT * FROM splid_groups WHERE id = :groupId LIMIT 1")
    suspend fun getGroupById(groupId: Long): SplidGroupBundle?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroup(group: SplidGroupEntity): Long

    @Update
    suspend fun updateGroup(group: SplidGroupEntity)

    @Query("DELETE FROM splid_groups WHERE id = :groupId")
    suspend fun deleteGroupById(groupId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMember(member: SplidMemberEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMembers(members: List<SplidMemberEntity>): List<Long>

    @Update
    suspend fun updateMember(member: SplidMemberEntity)

    @Query("DELETE FROM splid_members WHERE id = :memberId")
    suspend fun deleteMemberById(memberId: Long)

    @Query(
        """
        SELECT (
            (SELECT COUNT(*) FROM splid_entry_payers WHERE memberId = :memberId) +
            (SELECT COUNT(*) FROM splid_entry_shares WHERE memberId = :memberId)
        )
        """
    )
    suspend fun countMemberReferences(memberId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: SplidEntryEntity): Long

    @Update
    suspend fun updateEntry(entry: SplidEntryEntity)

    @Query("DELETE FROM splid_entries WHERE id = :entryId")
    suspend fun deleteEntryById(entryId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayers(payers: List<SplidEntryPayerEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShares(shares: List<SplidEntryShareEntity>)

    @Query("DELETE FROM splid_entry_payers WHERE entryId = :entryId")
    suspend fun deletePayersByEntryId(entryId: Long)

    @Query("DELETE FROM splid_entry_shares WHERE entryId = :entryId")
    suspend fun deleteSharesByEntryId(entryId: Long)

    @Transaction
    suspend fun createGroupWithMembers(
        group: SplidGroupEntity,
        members: List<SplidMemberEntity>
    ): Long {
        val groupId = insertGroup(group)
        if (members.isNotEmpty()) {
            insertMembers(members.map { it.copy(groupId = groupId) })
        }
        return groupId
    }

    @Transaction
    suspend fun saveEntryWithSplits(
        entry: SplidEntryEntity,
        payers: List<SplidEntryPayerEntity>,
        shares: List<SplidEntryShareEntity>
    ): Long {
        val entryId = if (entry.id > 0L) {
            updateEntry(entry)
            deletePayersByEntryId(entry.id)
            deleteSharesByEntryId(entry.id)
            entry.id
        } else {
            insertEntry(entry)
        }
        if (payers.isNotEmpty()) {
            insertPayers(payers.map { it.copy(id = 0, entryId = entryId) })
        }
        if (shares.isNotEmpty()) {
            insertShares(shares.map { it.copy(id = 0, entryId = entryId) })
        }
        return entryId
    }

    @Transaction
    suspend fun deleteMemberIfUnused(memberId: Long): Boolean {
        val refs = countMemberReferences(memberId)
        if (refs > 0) return false
        deleteMemberById(memberId)
        return true
    }

    /**
     * Atomically saves a Quick Split ("Who Paid What?") session as a real Splid group
     * with one entry per labeled bill so balances, Mark Paid, QR, and history all work immediately.
     */
    @Transaction
    suspend fun createQuickSplitGroupAtomic(
        group: SplidGroupEntity,
        membersWithTempIds: List<Pair<Long, SplidMemberEntity>>,
        entriesToSave: List<Triple<SplidEntryEntity, List<Pair<Long, Double>>, List<Triple<Long, Double, Double>>>>
    ): Long {
        val groupId = insertGroup(group)
        val tempToRealId = HashMap<Long, Long>(membersWithTempIds.size)
        membersWithTempIds.forEach { (tempId, member) ->
            val realId = insertMember(member.copy(id = 0, groupId = groupId))
            tempToRealId[tempId] = realId
        }
        entriesToSave.forEach { (entry, payerTempList, shareTempList) ->
            val entryId = insertEntry(entry.copy(id = 0, groupId = groupId))
            val payers = payerTempList.mapNotNull { (tempId, paid) ->
                val realId = tempToRealId[tempId] ?: return@mapNotNull null
                SplidEntryPayerEntity(id = 0, entryId = entryId, memberId = realId, paidAmount = paid)
            }
            val shares = shareTempList.mapNotNull { (tempId, weight, shareAmt) ->
                val realId = tempToRealId[tempId] ?: return@mapNotNull null
                SplidEntryShareEntity(id = 0, entryId = entryId, memberId = realId, weight = weight, shareAmount = shareAmt)
            }
            if (payers.isNotEmpty()) insertPayers(payers)
            if (shares.isNotEmpty()) insertShares(shares)
        }
        return groupId
    }
}

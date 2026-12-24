package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SplitBillDao {

    @Transaction
    @Query("SELECT * FROM split_bills ORDER BY createdAt DESC")
    fun getAllSplitBillsWithParticipants(): Flow<List<SplitBillWithParticipants>>

    @Transaction
    @Query("SELECT * FROM split_bills WHERE id = :id")
    suspend fun getSplitBillById(id: Long): SplitBillWithParticipants?

    @Transaction
    @Query("SELECT * FROM split_bills WHERE expenseId = :expenseId LIMIT 1")
    suspend fun getSplitBillByExpenseId(expenseId: Long): SplitBillWithParticipants?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBill(bill: SplitBillEntity): Long

    @Update
    suspend fun updateBill(bill: SplitBillEntity)

    @Delete
    suspend fun deleteBill(bill: SplitBillEntity)

    @Query("DELETE FROM split_bills WHERE id = :id")
    suspend fun deleteBillById(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertParticipants(participants: List<SplitParticipantEntity>)

    @Update
    suspend fun updateParticipant(participant: SplitParticipantEntity)

    @Query("UPDATE split_participants SET isPaid = :isPaid, paidAt = :paidAt WHERE id = :participantId")
    suspend fun setParticipantPaid(participantId: Long, isPaid: Boolean, paidAt: Long?)

    @Query("UPDATE split_bills SET isFullySettled = :isSettled WHERE id = :billId")
    suspend fun setBillSettled(billId: Long, isSettled: Boolean)

    @Query("DELETE FROM split_participants WHERE splitBillId = :billId")
    suspend fun deleteParticipantsByBillId(billId: Long)
}

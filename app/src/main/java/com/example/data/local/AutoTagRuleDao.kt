package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AutoTagRuleDao {

    @Query("SELECT * FROM auto_tag_rules ORDER BY createdAt DESC")
    fun getAllRules(): Flow<List<AutoTagRuleEntity>>

    @Query("SELECT * FROM auto_tag_rules WHERE isEnabled = 1 ORDER BY createdAt DESC")
    suspend fun getActiveRulesSync(): List<AutoTagRuleEntity>

    @Query("SELECT * FROM auto_tag_rules WHERE id = :id")
    suspend fun getRuleById(id: Long): AutoTagRuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: AutoTagRuleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rules: List<AutoTagRuleEntity>)

    @Update
    suspend fun update(rule: AutoTagRuleEntity)

    @Delete
    suspend fun delete(rule: AutoTagRuleEntity)

    @Query("DELETE FROM auto_tag_rules WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE auto_tag_rules SET isEnabled = :isEnabled WHERE id = :id")
    suspend fun setRuleEnabled(id: Long, isEnabled: Boolean)

    @Query("SELECT COUNT(*) FROM auto_tag_rules")
    suspend fun countRules(): Int
}

package com.example.data.repository

import com.example.data.local.AppDatabase
import com.example.data.local.BudgetDao
import com.example.data.local.BudgetEntity
import com.example.data.local.ExpenseDao
import com.example.data.local.ExpenseEntity
import com.example.data.local.SplitBillDao
import com.example.data.local.AutoTagRuleDao
import com.example.data.local.SubscriptionDao
import com.example.data.local.SubscriptionEntity
import com.example.model.DefaultCategories
import com.example.model.DetectedPayment
import com.example.model.PaymentMethod
import kotlinx.coroutines.flow.Flow
import java.util.Calendar
import kotlin.math.abs

data class LogPaymentResult(
    val expenseId: Long,
    val isNew: Boolean,
    val isUpdated: Boolean,
    val entity: ExpenseEntity
)

class ExpenseRepository(
    private val expenseDao: ExpenseDao,
    private val budgetDao: BudgetDao,
    private val splitBillDao: SplitBillDao? = null,
    private val autoTagRuleDao: AutoTagRuleDao? = null,
    private val subscriptionDao: SubscriptionDao? = null,
    private val splidDao: com.example.data.local.SplidDao? = null
) {
    val allExpenses: Flow<List<ExpenseEntity>> = expenseDao.getAllExpenses()
    val pendingExpenses: Flow<List<ExpenseEntity>> = expenseDao.getPendingExpenses()
    val allBudgets: Flow<List<BudgetEntity>> = budgetDao.getAllBudgets()

    val allSubscriptions: Flow<List<SubscriptionEntity>> =
        subscriptionDao?.getAllSubscriptions() ?: kotlinx.coroutines.flow.flowOf(emptyList())

    val activeSubscriptions: Flow<List<SubscriptionEntity>> =
        subscriptionDao?.getActiveSubscriptions() ?: kotlinx.coroutines.flow.flowOf(emptyList())

    val allSplitBills: Flow<List<com.example.data.local.SplitBillWithParticipants>> =
        splitBillDao?.getAllSplitBillsWithParticipants() ?: kotlinx.coroutines.flow.flowOf(emptyList())

    val allSplidGroups: Flow<List<com.example.data.local.SplidGroupBundle>> =
        splidDao?.getAllGroups() ?: kotlinx.coroutines.flow.flowOf(emptyList())

    val allAutoTagRules: Flow<List<com.example.data.local.AutoTagRuleEntity>> =
        autoTagRuleDao?.getAllRules() ?: kotlinx.coroutines.flow.flowOf(emptyList())

    suspend fun allBudgetsSync(): List<BudgetEntity> = budgetDao.getAllBudgetsSync()

    suspend fun insertExpense(expense: ExpenseEntity): Long {
        val id = expenseDao.insert(expense)
        return id
    }

    suspend fun updateExpense(expense: ExpenseEntity) {
        expenseDao.update(expense)
    }

    suspend fun deleteExpense(expense: ExpenseEntity) {
        expenseDao.delete(expense)
    }

    suspend fun deleteExpenseById(id: Long) {
        expenseDao.deleteById(id)
    }

    suspend fun getExpenseById(id: Long): ExpenseEntity? = expenseDao.getExpenseById(id)

    // Split Bills operations
    suspend fun createSplitBill(
        bill: com.example.data.local.SplitBillEntity,
        participants: List<com.example.data.local.SplitParticipantEntity>
    ): Long {
        if (splitBillDao == null) return -1L
        val billId = splitBillDao.insertBill(bill)
        val participantsWithBillId = participants.map { it.copy(splitBillId = billId) }
        splitBillDao.insertParticipants(participantsWithBillId)
        return billId
    }

    suspend fun setParticipantPaid(billId: Long, participantId: Long, isPaid: Boolean) {
        if (splitBillDao == null) return
        val paidAt = if (isPaid) System.currentTimeMillis() else null
        splitBillDao.setParticipantPaid(participantId, isPaid, paidAt)

        // Check if all other participants are now paid
        val updatedBill = splitBillDao.getSplitBillById(billId)
        if (updatedBill != null) {
            val allSettled = updatedBill.isAllSettled
            splitBillDao.setBillSettled(billId, allSettled)
        }
    }

    suspend fun deleteSplitBill(billId: Long) {
        splitBillDao?.deleteBillById(billId)
    }

    // Auto-Tag Rule operations
    suspend fun getActiveRulesSync(): List<com.example.data.local.AutoTagRuleEntity> =
        autoTagRuleDao?.getActiveRulesSync() ?: emptyList()

    suspend fun insertRule(rule: com.example.data.local.AutoTagRuleEntity): Long =
        autoTagRuleDao?.insert(rule) ?: -1L

    suspend fun updateRule(rule: com.example.data.local.AutoTagRuleEntity) {
        autoTagRuleDao?.update(rule)
    }

    suspend fun deleteRule(ruleId: Long) {
        autoTagRuleDao?.deleteById(ruleId)
    }

    suspend fun toggleRule(ruleId: Long, isEnabled: Boolean) {
        autoTagRuleDao?.setRuleEnabled(ruleId, isEnabled)
    }

    suspend fun initDefaultRulesIfEmpty() {
        if (autoTagRuleDao != null && autoTagRuleDao.countRules() == 0) {
            autoTagRuleDao.insertAll(com.example.util.AutoTagEngine.PRESET_DEFAULT_RULES)
        }
    }

    suspend fun hasCashExpenseToday(): Boolean {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return expenseDao.countCashExpensesSince(calendar.timeInMillis) > 0
    }

    /**
     * Logs detected payment with intelligent deduplication:
     * - Prevents duplicate entries when receiving both Bank SMS, Email, and UPI app notifications for the same transaction.
     * - Merges/enriches transaction with specific merchant information if UPI app arrives after generic SMS.
     */
    suspend fun logDetectedPayment(
        detected: DetectedPayment,
        deduplicateWindowMs: Long = 15 * 60 * 1000L
    ): LogPaymentResult {
        val targetType = if (detected.isDebit) "EXPENSE" else "INCOME"
        val guessedCategory = if (detected.isDebit) {
            DefaultCategories.guessCategory(detected.merchantOrPayee).name
        } else {
            "Income & Salary"
        }

        // Deduplication check: look for any transaction with the exact same amount and direction in the last 15 minutes
        val recentCutoff = System.currentTimeMillis() - deduplicateWindowMs
        val recentExpenses = expenseDao.getExpensesSince(recentCutoff)

        val existingDuplicate = recentExpenses.firstOrNull { existing ->
            existing.type.equals(targetType, ignoreCase = true) &&
                    abs(existing.amount - detected.amount) < 0.01
        }

        if (existingDuplicate != null) {
            // Found duplicate notification within 15 minutes!
            // Check if this new detection provides richer/more specific merchant info (e.g. from Google Pay / PhonePe / Paytm / Swiggy)
            val isOldGeneric = existingDuplicate.title.contains("Bank", ignoreCase = true) ||
                    existingDuplicate.title.contains("Payee", ignoreCase = true) ||
                    existingDuplicate.title.contains("Payment", ignoreCase = true) ||
                    existingDuplicate.title.contains("Deposit", ignoreCase = true) ||
                    existingDuplicate.title.contains("Alert", ignoreCase = true) ||
                    existingDuplicate.title.contains("A/c", ignoreCase = true) ||
                    com.example.parser.PaymentNotificationParser.isBankSenderOrHeader(existingDuplicate.title)

            val isNewSpecific = !detected.merchantOrPayee.contains("Bank", ignoreCase = true) &&
                    !detected.merchantOrPayee.contains("Payee", ignoreCase = true) &&
                    !detected.merchantOrPayee.contains("Payment", ignoreCase = true) &&
                    !com.example.parser.PaymentNotificationParser.isBankSenderOrHeader(detected.merchantOrPayee) &&
                    detected.merchantOrPayee.isNotBlank() &&
                    detected.merchantOrPayee.length >= 2

            if (isOldGeneric && isNewSpecific) {
                // Enrich existing entry with the cleaner UPI app merchant info!
                val updated = existingDuplicate.copy(
                    title = detected.merchantOrPayee,
                    category = if (existingDuplicate.status == "PENDING_REVIEW") guessedCategory else existingDuplicate.category,
                    paymentMethod = if (detected.paymentMethod != PaymentMethod.BANK_UPI) detected.paymentMethod.code else existingDuplicate.paymentMethod,
                    note = if (detected.isDebit) "Auto-detected debit to ${detected.merchantOrPayee} (${detected.paymentMethod.displayName})" else "Auto-detected credit from ${detected.merchantOrPayee}"
                )
                expenseDao.update(updated)
                return LogPaymentResult(
                    expenseId = existingDuplicate.id,
                    isNew = false,
                    isUpdated = true,
                    entity = updated
                )
            }

            // Otherwise, it is an exact duplicate (e.g., Bank Email after Bank SMS); do not double-count!
            return LogPaymentResult(
                expenseId = existingDuplicate.id,
                isNew = false,
                isUpdated = false,
                entity = existingDuplicate
            )
        }

        // Fresh new transaction
        var finalCategory = guessedCategory
        var finalTags = ""
        val activeRules = getActiveRulesSync()
        if (activeRules.isNotEmpty()) {
            val eval = com.example.util.AutoTagEngine.evaluate(detected.merchantOrPayee, "", activeRules)
            if (!eval.suggestedCategory.isNullOrBlank() && targetType == "EXPENSE") {
                finalCategory = eval.suggestedCategory
            }
            if (eval.tags.isNotEmpty()) {
                finalTags = eval.tags.joinToString(", ")
            }
        }

        val entity = ExpenseEntity(
            title = detected.merchantOrPayee,
            amount = detected.amount,
            type = targetType,
            category = finalCategory,
            paymentMethod = detected.paymentMethod.code,
            isCash = detected.paymentMethod.isCash,
            timestamp = detected.timestamp,
            note = if (detected.isDebit) "Auto-detected debit from ${detected.paymentMethod.displayName}" else "Auto-detected credit from ${detected.paymentMethod.displayName}",
            isAutoDetected = true,
            detectedPackage = detected.paymentMethod.packageName,
            status = "PENDING_REVIEW",
            tags = finalTags
        )
        val id = expenseDao.insert(entity)
        return LogPaymentResult(
            expenseId = id,
            isNew = true,
            isUpdated = false,
            entity = entity.copy(id = id)
        )
    }

    suspend fun tagExpense(id: Long, categoryName: String) {
        val expense = expenseDao.getExpenseById(id) ?: return
        expenseDao.update(expense.copy(category = categoryName, status = "TAGGED"))
    }

    suspend fun insertOrUpdateBudget(budget: BudgetEntity): Long {
        val existingList = budgetDao.getAllBudgetsSync().filter { it.category.equals(budget.category, ignoreCase = true) }
        return if (existingList.isNotEmpty()) {
            val primary = existingList.first()
            val updated = primary.copy(monthlyLimit = budget.monthlyLimit, monthYear = budget.monthYear)
            budgetDao.update(updated)
            // Deduplicate if multiple entries were previously saved
            if (existingList.size > 1) {
                for (extra in existingList.drop(1)) {
                    budgetDao.deleteById(extra.id)
                }
            }
            primary.id
        } else {
            budgetDao.insertOrUpdate(budget)
        }
    }

    suspend fun deleteBudgetByCategory(category: String) {
        budgetDao.deleteByCategory(category)
    }

    suspend fun deleteBudgetById(id: Long) = budgetDao.deleteById(id)

    suspend fun clearAllExpenses() {
        expenseDao.clearAll()
    }

    suspend fun initDefaultBudgetsIfEmpty(defaultOverallBudget: Double = 25000.0) {
        val existingBudgets = budgetDao.getAllBudgetsSync()
        val existingOverall = existingBudgets.firstOrNull { it.category == "OVERALL" }
        if (existingOverall == null) {
            insertOrUpdateBudget(BudgetEntity(category = "OVERALL", monthlyLimit = defaultOverallBudget))
            insertOrUpdateBudget(BudgetEntity(category = "Food & Dining", monthlyLimit = (defaultOverallBudget * 0.32).coerceAtLeast(100.0)))
            insertOrUpdateBudget(BudgetEntity(category = "Groceries", monthlyLimit = (defaultOverallBudget * 0.20).coerceAtLeast(100.0)))
            insertOrUpdateBudget(BudgetEntity(category = "Transport & Fuel", monthlyLimit = (defaultOverallBudget * 0.16).coerceAtLeast(100.0)))
            insertOrUpdateBudget(BudgetEntity(category = "Shopping", monthlyLimit = (defaultOverallBudget * 0.16).coerceAtLeast(100.0)))
            insertOrUpdateBudget(BudgetEntity(category = "Bills & Utilities", monthlyLimit = (defaultOverallBudget * 0.16).coerceAtLeast(100.0)))
        }
    }

    suspend fun resetBudgetsToDefault(defaultOverallBudget: Double = 25000.0) {
        budgetDao.clearAllBudgets()
        insertOrUpdateBudget(BudgetEntity(category = "OVERALL", monthlyLimit = defaultOverallBudget))
        insertOrUpdateBudget(BudgetEntity(category = "Food & Dining", monthlyLimit = (defaultOverallBudget * 0.32).coerceAtLeast(100.0)))
        insertOrUpdateBudget(BudgetEntity(category = "Groceries", monthlyLimit = (defaultOverallBudget * 0.20).coerceAtLeast(100.0)))
        insertOrUpdateBudget(BudgetEntity(category = "Transport & Fuel", monthlyLimit = (defaultOverallBudget * 0.16).coerceAtLeast(100.0)))
        insertOrUpdateBudget(BudgetEntity(category = "Shopping", monthlyLimit = (defaultOverallBudget * 0.16).coerceAtLeast(100.0)))
        insertOrUpdateBudget(BudgetEntity(category = "Bills & Utilities", monthlyLimit = (defaultOverallBudget * 0.16).coerceAtLeast(100.0)))
    }

    suspend fun insertSubscription(sub: SubscriptionEntity): Long = subscriptionDao?.insert(sub) ?: -1L
    suspend fun updateSubscription(sub: SubscriptionEntity) = subscriptionDao?.update(sub) ?: Unit
    suspend fun deleteSubscription(sub: SubscriptionEntity) = subscriptionDao?.delete(sub) ?: Unit
    suspend fun deleteSubscriptionById(id: Long) = subscriptionDao?.deleteById(id) ?: Unit
    suspend fun allSubscriptionsSync(): List<SubscriptionEntity> = subscriptionDao?.getAllSubscriptionsSync() ?: emptyList()

    // Splid Groups Operations
    suspend fun createSplidGroup(
        group: com.example.data.local.SplidGroupEntity,
        members: List<com.example.data.local.SplidMemberEntity>
    ): Long = splidDao?.createGroupWithMembers(group, members) ?: -1L

    suspend fun updateSplidGroup(group: com.example.data.local.SplidGroupEntity) {
        splidDao?.updateGroup(group)
    }

    suspend fun deleteSplidGroup(groupId: Long) {
        splidDao?.deleteGroupById(groupId)
    }

    suspend fun addSplidMember(member: com.example.data.local.SplidMemberEntity): Long =
        splidDao?.insertMember(member) ?: -1L

    suspend fun updateSplidMember(member: com.example.data.local.SplidMemberEntity) {
        splidDao?.updateMember(member)
    }

    suspend fun deleteSplidMemberIfUnused(memberId: Long): Boolean =
        splidDao?.deleteMemberIfUnused(memberId) ?: false

    suspend fun saveSplidEntry(
        entry: com.example.data.local.SplidEntryEntity,
        payers: List<com.example.data.local.SplidEntryPayerEntity>,
        shares: List<com.example.data.local.SplidEntryShareEntity>
    ): Long = splidDao?.saveEntryWithSplits(entry, payers, shares) ?: -1L

    suspend fun deleteSplidEntry(entryId: Long) {
        splidDao?.deleteEntryById(entryId)
    }

    suspend fun createQuickSplitGroup(
        group: com.example.data.local.SplidGroupEntity,
        membersWithTempIds: List<Pair<Long, com.example.data.local.SplidMemberEntity>>,
        entriesToSave: List<Triple<com.example.data.local.SplidEntryEntity, List<Pair<Long, Double>>, List<Triple<Long, Double, Double>>>>
    ): Long = splidDao?.createQuickSplitGroupAtomic(group, membersWithTempIds, entriesToSave) ?: -1L

    companion object {
        @Volatile
        private var INSTANCE: ExpenseRepository? = null

        fun getInstance(database: AppDatabase): ExpenseRepository {
            return INSTANCE ?: synchronized(this) {
                val instance = ExpenseRepository(
                    database.expenseDao(),
                    database.budgetDao(),
                    database.splitBillDao(),
                    database.autoTagRuleDao(),
                    database.subscriptionDao(),
                    database.splidDao()
                )
                INSTANCE = instance
                instance
            }
        }
    }
}

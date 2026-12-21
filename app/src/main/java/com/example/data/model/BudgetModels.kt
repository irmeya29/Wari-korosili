package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AccountType(val labelFr: String) {
    CASH("Espèces"),
    BANK("Banque"),
    SAVINGS("Épargne"),
    MOBILE_MONEY("Mobile Money");

    companion object {
        fun fromRaw(raw: String?): AccountType =
            entries.firstOrNull { it.name == raw } ?: CASH
    }
}

enum class CategoryType(val labelFr: String) {
    EXPENSE("Dépense"),
    INCOME("Revenu");

    companion object {
        fun fromRaw(raw: String?): CategoryType =
            entries.firstOrNull { it.name == raw } ?: EXPENSE
    }
}

enum class TransactionType(val labelFr: String) {
    EXPENSE("Dépense"),
    INCOME("Revenu"),
    TRANSFER("Transfert");

    companion object {
        fun fromRaw(raw: String?): TransactionType =
            entries.firstOrNull { it.name == raw } ?: EXPENSE
    }
}

enum class RecurrenceFrequency(val labelFr: String) {
    WEEKLY("Hebdomadaire"),
    MONTHLY("Mensuelle"),
    YEARLY("Annuelle");

    companion object {
        fun fromRaw(raw: String?): RecurrenceFrequency =
            entries.firstOrNull { it.name == raw } ?: MONTHLY
    }
}

@Keep
@IgnoreExtraProperties
data class UserMeta(
    @DocumentId val id: String = "",
    val userId: String = "",
    val currency: String = "XOF",
    val starterSeeded: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BudgetAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val type: String = AccountType.CASH.name,
    val initialBalanceXof: Long = 0L,
    val colorHex: String = "#10B981",
    val iconKey: String = "cash",
    val archived: Boolean = false,
    val isVault: Boolean = false,
    val savingsGoalXof: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val accountType: AccountType get() = AccountType.fromRaw(type)
}

@Keep
@IgnoreExtraProperties
data class BudgetCategory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val type: String = CategoryType.EXPENSE.name,
    val iconKey: String = "tag",
    val colorHex: String = "#10B981",
    val monthlyLimitXof: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryType: CategoryType get() = CategoryType.fromRaw(type)
}

@Keep
@IgnoreExtraProperties
data class BudgetTag(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val colorHex: String = "#38BDF8",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BudgetTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = TransactionType.EXPENSE.name,
    val amountXof: Long = 0L,
    val title: String = "",
    val note: String? = null,
    val accountId: String = "",
    val toAccountId: String? = null,
    val categoryId: String? = null,
    val tagIds: List<String> = emptyList(),
    val dateEpochDay: Long = 0L,
    val recurringRuleId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val transactionType: TransactionType get() = TransactionType.fromRaw(type)
}

@Keep
@IgnoreExtraProperties
data class RecurringRule(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val type: String = TransactionType.EXPENSE.name,
    val amountXof: Long = 0L,
    val accountId: String = "",
    val categoryId: String = "",
    val tagIds: List<String> = emptyList(),
    val note: String? = null,
    val frequency: String = RecurrenceFrequency.MONTHLY.name,
    val nextDueEpochDay: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val transactionType: TransactionType get() = TransactionType.fromRaw(type)
    val recurrenceFrequency: RecurrenceFrequency get() = RecurrenceFrequency.fromRaw(frequency)
}

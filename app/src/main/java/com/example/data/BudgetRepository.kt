package com.example.data

import android.content.Context
import com.example.R
import com.example.data.model.AccountType
import com.example.data.model.BudgetAccount
import com.example.data.model.BudgetCategory
import com.example.data.model.BudgetTag
import com.example.data.model.BudgetTransaction
import com.example.data.model.CategoryType
import com.example.data.model.RecurrenceFrequency
import com.example.data.model.RecurringRule
import com.example.data.model.TransactionType
import com.example.util.KoraDate
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class BudgetRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        require(!uid.isNullOrBlank()) {
            "Utilisateur non authentifié : connexion Google requise."
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    // --- Real-time Streams ---

    fun observeAccounts(): Flow<List<BudgetAccount>> = observeCollection(
        subcollection = "accounts",
        clazz = BudgetAccount::class.java
    )

    fun observeCategories(): Flow<List<BudgetCategory>> = observeCollection(
        subcollection = "categories",
        clazz = BudgetCategory::class.java
    )

    fun observeTags(): Flow<List<BudgetTag>> = observeCollection(
        subcollection = "tags",
        clazz = BudgetTag::class.java
    )

    fun observeTransactions(): Flow<List<BudgetTransaction>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/transactions"
        emitAll(
            userDoc(uid).collection("transactions")
                .orderBy("dateEpochDay", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BudgetTransaction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(error, uid, path)
                    throw error
                }
        )
    }

    fun observeRecurringRules(): Flow<List<RecurringRule>> = observeCollection(
        subcollection = "recurring_rules",
        clazz = RecurringRule::class.java
    )

    private fun <T : Any> observeCollection(
        subcollection: String,
        clazz: Class<T>
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/$subcollection"
        emitAll(
            userDoc(uid).collection(subcollection)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        clazz,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(error, uid, path)
                    throw error
                }
        )
    }

    private fun handleFlowError(error: Throwable, uid: String, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
    }

    // --- One-time Starter Structure (0 fake transactions, starter accounts & categories only) ---

    suspend fun ensureStarterStructure(): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val metaRef = userDoc(uid)
            path = metaRef.path
            val existing = metaRef.get().await()
            if (existing.exists()) {
                return Result.success(Unit)
            }

            val batch = db.batch()
            val now = FieldValue.serverTimestamp()

            batch.set(
                metaRef,
                mapOf(
                    "userId" to uid,
                    "currency" to "XOF",
                    "starterSeeded" to true,
                    "createdAt" to now,
                    "updatedAt" to now
                )
            )

            val starterAccounts = listOf(
                Triple("acc_cash", "Espèces", AccountType.CASH) to ("#10B981" to "cash"),
                Triple("acc_bank", "Compte Bancaire", AccountType.BANK) to ("#38BDF8" to "bank"),
                Triple("acc_savings", "Épargne", AccountType.SAVINGS) to ("#F59E0B" to "savings"),
                Triple("acc_mobile", "Mobile Money", AccountType.MOBILE_MONEY) to ("#A855F7" to "phone")
            )
            starterAccounts.forEach { (info, visual) ->
                val (docId, name, type) = info
                val (colorHex, iconKey) = visual
                batch.set(
                    metaRef.collection("accounts").document(docId),
                    mapOf(
                        "userId" to uid,
                        "name" to name,
                        "type" to type.name,
                        "initialBalanceXof" to 0L,
                        "colorHex" to colorHex,
                        "iconKey" to iconKey,
                        "archived" to false,
                        "createdAt" to now,
                        "updatedAt" to now
                    )
                )
            }

            val starterCategories = listOf(
                Triple("cat_housing", "Logement", CategoryType.EXPENSE) to ("#6366F1" to "home"),
                Triple("cat_food", "Alimentation", CategoryType.EXPENSE) to ("#F59E0B" to "restaurant"),
                Triple("cat_transport", "Transport", CategoryType.EXPENSE) to ("#38BDF8" to "car"),
                Triple("cat_bills", "Factures & Énergie", CategoryType.EXPENSE) to ("#F97316" to "bolt"),
                Triple("cat_health", "Santé", CategoryType.EXPENSE) to ("#EF4444" to "health"),
                Triple("cat_shopping", "Achats & Loisirs", CategoryType.EXPENSE) to ("#EC4899" to "shopping"),
                Triple("cat_salary", "Salaire", CategoryType.INCOME) to ("#10B981" to "work"),
                Triple("cat_business", "Business & Pro", CategoryType.INCOME) to ("#34D399" to "business")
            )
            starterCategories.forEach { (info, visual) ->
                val (docId, name, type) = info
                val (colorHex, iconKey) = visual
                batch.set(
                    metaRef.collection("categories").document(docId),
                    mapOf(
                        "userId" to uid,
                        "name" to name,
                        "type" to type.name,
                        "iconKey" to iconKey,
                        "colorHex" to colorHex,
                        "createdAt" to now,
                        "updatedAt" to now
                    )
                )
            }

            val starterTags = listOf(
                Triple("tag_essentiel", "Essentiel", "#10B981"),
                Triple("tag_pro", "Pro", "#38BDF8"),
                Triple("tag_famille", "Famille", "#A855F7")
            )
            starterTags.forEach { (docId, name, colorHex) ->
                batch.set(
                    metaRef.collection("tags").document(docId),
                    mapOf(
                        "userId" to uid,
                        "name" to name,
                        "colorHex" to colorHex,
                        "createdAt" to now,
                        "updatedAt" to now
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Accounts CRUD ---

    suspend fun saveAccount(
        id: String?,
        name: String,
        type: AccountType,
        initialBalanceXof: Long,
        colorHex: String,
        iconKey: String,
        archived: Boolean = false,
        isVault: Boolean = false,
        savingsGoalXof: Long? = null
    ): Result<Unit> {
        var path = "users/accounts"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim()
            require(cleanName.isNotEmpty() && cleanName.length <= 60) {
                "Le nom du compte doit contenir entre 1 et 60 caractères."
            }
            val validGoal = if (isVault) {
                savingsGoalXof?.takeIf { it > 0L }?.coerceAtMost(999_999_999_999L)
            } else {
                null
            }
            val collection = userDoc(uid).collection("accounts")
            if (id.isNullOrBlank()) {
                val docRef = collection.document()
                path = docRef.path
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "name" to cleanName,
                    "type" to type.name,
                    "initialBalanceXof" to initialBalanceXof.coerceIn(-999_999_999_999L, 999_999_999_999L),
                    "colorHex" to normalizeHex(colorHex),
                    "iconKey" to iconKey.take(32).ifBlank { "wallet" },
                    "archived" to archived,
                    "isVault" to isVault,
                    "savingsGoalXof" to validGoal,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val docRef = collection.document(id)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "name" to cleanName,
                        "type" to type.name,
                        "initialBalanceXof" to initialBalanceXof.coerceIn(-999_999_999_999L, 999_999_999_999L),
                        "colorHex" to normalizeHex(colorHex),
                        "iconKey" to iconKey.take(32).ifBlank { "wallet" },
                        "archived" to archived,
                        "isVault" to isVault,
                        "savingsGoalXof" to validGoal,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (id.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adjustAccountBalance(
        account: BudgetAccount,
        currentLiveBalanceXof: Long,
        targetBalanceXof: Long
    ): Result<Unit> {
        val delta = targetBalanceXof - currentLiveBalanceXof
        val newInitial = (account.initialBalanceXof + delta).coerceIn(-999_999_999_999L, 999_999_999_999L)
        return saveAccount(
            id = account.id,
            name = account.name,
            type = account.accountType,
            initialBalanceXof = newInitial,
            colorHex = account.colorHex,
            iconKey = account.iconKey,
            archived = account.archived,
            isVault = account.isVault,
            savingsGoalXof = account.savingsGoalXof
        )
    }

    suspend fun deleteAccount(accountId: String): Result<Unit> =
        deleteDocument("accounts", accountId)

    // --- Categories CRUD ---

    suspend fun saveCategory(
        id: String?,
        name: String,
        type: CategoryType,
        iconKey: String,
        colorHex: String,
        monthlyLimitXof: Long?
    ): Result<Unit> {
        var path = "users/categories"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim()
            require(cleanName.isNotEmpty() && cleanName.length <= 50) {
                "Le nom de catégorie doit contenir entre 1 et 50 caractères."
            }
            val validLimit = monthlyLimitXof?.takeIf { it > 0L }?.coerceAtMost(999_999_999_999L)
            val collection = userDoc(uid).collection("categories")
            if (id.isNullOrBlank()) {
                val docRef = collection.document()
                path = docRef.path
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "name" to cleanName,
                    "type" to type.name,
                    "iconKey" to iconKey.take(32).ifBlank { "tag" },
                    "colorHex" to normalizeHex(colorHex),
                    "monthlyLimitXof" to validLimit,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val docRef = collection.document(id)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "name" to cleanName,
                        "type" to type.name,
                        "iconKey" to iconKey.take(32).ifBlank { "tag" },
                        "colorHex" to normalizeHex(colorHex),
                        "monthlyLimitXof" to validLimit,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (id.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCategory(categoryId: String): Result<Unit> =
        deleteDocument("categories", categoryId)

    // --- Tags CRUD ---

    suspend fun saveTag(
        id: String?,
        name: String,
        colorHex: String
    ): Result<String> {
        var path = "users/tags"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim()
            require(cleanName.isNotEmpty() && cleanName.length <= 30) {
                "Le tag doit contenir entre 1 et 30 caractères."
            }
            val collection = userDoc(uid).collection("tags")
            val docId: String
            if (id.isNullOrBlank()) {
                val docRef = collection.document()
                docId = docRef.id
                path = docRef.path
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "name" to cleanName,
                        "colorHex" to normalizeHex(colorHex),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val docRef = collection.document(id)
                docId = id
                path = docRef.path
                docRef.update(
                    mapOf(
                        "name" to cleanName,
                        "colorHex" to normalizeHex(colorHex),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (id.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTag(tagId: String): Result<Unit> =
        deleteDocument("tags", tagId)

    // --- Transactions CRUD ---

    suspend fun saveTransaction(
        id: String?,
        type: TransactionType,
        amountXof: Long,
        title: String,
        note: String?,
        accountId: String,
        toAccountId: String?,
        categoryId: String?,
        tagIds: List<String>,
        dateEpochDay: Long,
        recurringRuleId: String? = null
    ): Result<Unit> {
        var path = "users/transactions"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            require(cleanTitle.isNotEmpty() && cleanTitle.length <= 100) {
                "Le libellé doit contenir entre 1 et 100 caractères."
            }
            require(amountXof in 1L..999_999_999_999L) {
                "Le montant doit être strictement positif."
            }
            require(accountId.isNotBlank()) { "Veuillez sélectionner un compte." }
            val cleanToAccountId = if (type == TransactionType.TRANSFER) {
                require(!toAccountId.isNullOrBlank() && toAccountId != accountId) {
                    "Veuillez choisir un compte destinataire différent."
                }
                toAccountId
            } else null

            val cleanCategoryId = if (type == TransactionType.TRANSFER) null else categoryId?.takeIf { it.isNotBlank() }
            val cleanNote = note?.trim()?.take(300)?.takeIf { it.isNotEmpty() }
            val boundedTags = tagIds.filter { it.isNotBlank() }.distinct().take(10)
            val collection = userDoc(uid).collection("transactions")

            if (id.isNullOrBlank()) {
                val docRef = collection.document()
                path = docRef.path
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "type" to type.name,
                    "amountXof" to amountXof,
                    "title" to cleanTitle,
                    "note" to cleanNote,
                    "accountId" to accountId,
                    "toAccountId" to cleanToAccountId,
                    "categoryId" to cleanCategoryId,
                    "tagIds" to boundedTags,
                    "dateEpochDay" to dateEpochDay,
                    "recurringRuleId" to recurringRuleId?.takeIf { it.isNotBlank() },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val docRef = collection.document(id)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "type" to type.name,
                        "amountXof" to amountXof,
                        "title" to cleanTitle,
                        "note" to cleanNote,
                        "accountId" to accountId,
                        "toAccountId" to cleanToAccountId,
                        "categoryId" to cleanCategoryId,
                        "tagIds" to boundedTags,
                        "dateEpochDay" to dateEpochDay,
                        "recurringRuleId" to recurringRuleId?.takeIf { it.isNotBlank() },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (id.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTransaction(transactionId: String): Result<Unit> =
        deleteDocument("transactions", transactionId)

    // --- Recurring Rules CRUD & Execution ---

    suspend fun saveRecurringRule(
        id: String?,
        title: String,
        type: TransactionType,
        amountXof: Long,
        accountId: String,
        categoryId: String,
        tagIds: List<String>,
        note: String?,
        frequency: RecurrenceFrequency,
        nextDueEpochDay: Long,
        active: Boolean
    ): Result<Unit> {
        var path = "users/recurring_rules"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            require(cleanTitle.isNotEmpty() && cleanTitle.length <= 100) {
                "Le titre doit contenir entre 1 et 100 caractères."
            }
            require(type == TransactionType.EXPENSE || type == TransactionType.INCOME) {
                "Une opération récurrente doit être un revenu ou une dépense."
            }
            require(amountXof in 1L..999_999_999_999L) {
                "Le montant doit être strictement positif."
            }
            require(accountId.isNotBlank() && categoryId.isNotBlank()) {
                "Sélectionnez un compte et une catégorie."
            }
            val cleanNote = note?.trim()?.take(300)?.takeIf { it.isNotEmpty() }
            val boundedTags = tagIds.filter { it.isNotBlank() }.distinct().take(10)
            val collection = userDoc(uid).collection("recurring_rules")

            if (id.isNullOrBlank()) {
                val docRef = collection.document()
                path = docRef.path
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "type" to type.name,
                    "amountXof" to amountXof,
                    "accountId" to accountId,
                    "categoryId" to categoryId,
                    "tagIds" to boundedTags,
                    "note" to cleanNote,
                    "frequency" to frequency.name,
                    "nextDueEpochDay" to nextDueEpochDay,
                    "active" to active,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val docRef = collection.document(id)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "title" to cleanTitle,
                        "type" to type.name,
                        "amountXof" to amountXof,
                        "accountId" to accountId,
                        "categoryId" to categoryId,
                        "tagIds" to boundedTags,
                        "note" to cleanNote,
                        "frequency" to frequency.name,
                        "nextDueEpochDay" to nextDueEpochDay,
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (id.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleRecurringRule(ruleId: String, active: Boolean): Result<Unit> {
        var path = "users/recurring_rules/$ruleId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("recurring_rules").document(ruleId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Atomically books a due recurring rule as a transaction and advances nextDueEpochDay.
     */
    suspend fun executeRecurringRule(rule: RecurringRule): Result<Unit> {
        var path = "users/recurring_rules/${rule.id}"
        return try {
            val uid = requireUserId()
            require(rule.id.isNotBlank()) { "Identifiant de règle invalide." }
            val currentDue = KoraDate.fromEpochDay(rule.nextDueEpochDay)
            val nextDue = when (rule.recurrenceFrequency) {
                RecurrenceFrequency.WEEKLY -> currentDue.plusDays(7)
                RecurrenceFrequency.MONTHLY -> currentDue.plusMonths(1)
                RecurrenceFrequency.YEARLY -> currentDue.plusYears(1)
            }

            val txRef = userDoc(uid).collection("transactions").document()
            val ruleRef = userDoc(uid).collection("recurring_rules").document(rule.id)
            path = ruleRef.path

            val txPayload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "type" to rule.type,
                "amountXof" to rule.amountXof,
                "title" to rule.title,
                "note" to rule.note?.takeIf { it.isNotBlank() },
                "accountId" to rule.accountId,
                "categoryId" to rule.categoryId,
                "tagIds" to rule.tagIds.take(10),
                "dateEpochDay" to rule.nextDueEpochDay,
                "recurringRuleId" to rule.id,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val batch = db.batch()
            batch.set(txRef, txPayload)
            batch.update(
                ruleRef,
                mapOf(
                    "nextDueEpochDay" to nextDue.toEpochDay(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRecurringRule(ruleId: String): Result<Unit> =
        deleteDocument("recurring_rules", ruleId)

    // --- Shared Delete Helper ---

    private suspend fun deleteDocument(subcollection: String, docId: String): Result<Unit> {
        var path = "users/$subcollection/$docId"
        return try {
            val uid = requireUserId()
            require(docId.isNotBlank()) { "Identifiant requis pour la suppression." }
            val docRef = userDoc(uid).collection(subcollection).document(docId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Permanent Account & Cloud Data Deletion ---

    suspend fun deleteAllUserDataAndAccount(): Result<Unit> {
        var path = "users"
        return try {
            val user = auth.currentUser
                ?: throw IllegalStateException("Utilisateur non authentifié.")
            val uid = user.uid
            val userRef = userDoc(uid)
            path = userRef.path

            val subcollections = listOf(
                "transactions",
                "recurring_rules",
                "tags",
                "categories",
                "accounts"
            )

            for (sub in subcollections) {
                val subPath = "users/$uid/$sub"
                path = subPath
                val snapshot = userRef.collection(sub).get().await()
                val docs = snapshot.documents
                var index = 0
                while (index < docs.size) {
                    val batch = db.batch()
                    val end = minOf(index + 400, docs.size)
                    for (i in index until end) {
                        batch.delete(docs[i].reference)
                    }
                    batch.commit().await()
                    index = end
                }
            }

            path = userRef.path
            userRef.delete().await()

            try {
                user.delete().await()
            } catch (e: com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException) {
                return Result.failure(
                    IllegalStateException(
                        "Toutes vos données cloud ont été effacées. Par sécurité, reconnectez-vous avec Google puis réessayez pour supprimer définitivement l'identifiant d'accès."
                    )
                )
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun normalizeHex(hex: String): String {
        val candidate = if (hex.startsWith("#")) hex else "#$hex"
        return if (candidate.matches(Regex("^#[0-9A-Fa-f]{6}$"))) candidate else "#10B981"
    }
}

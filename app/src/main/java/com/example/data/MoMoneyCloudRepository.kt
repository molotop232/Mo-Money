package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Cloud persistence repository backed by the named Firestore Enterprise Edition database.
 * All operations strictly scope under /users/{uid}/... and use real-time snapshots so Android
 * and PC companion clients stay synchronized instantaneously.
 */
class MoMoneyCloudRepository(context: Context) {

    private val databaseId: String = context.applicationContext.getString(R.string.firestore_database_id)
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(databaseId)

    private fun requireUserId(): String {
        val uid = Firebase.auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "Debes iniciar sesión con Google para sincronizar." }
        return uid
    }

    fun currentDatabaseId(): String = databaseId

    fun observeUserConfig(userId: String): Flow<UserConfigDoc?> {
        val path = "users/$userId"
        return firestore.document(path)
            .snapshots()
            .map { snap ->
                if (!snap.exists()) null
                else snap.toObject(UserConfigDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { e ->
                if (e is CancellationException) throw e
                val cause = e.cause
                if (cause is CancellationException) throw cause
                handleFirestoreError(e, FirestoreOperationType.GET, path)
                emit(null)
            }
    }

    fun observeTransactions(userId: String): Flow<List<TransactionDoc>> {
        val path = "users/$userId/transactions"
        return firestore.collection(path)
            .orderBy("dateISO", Query.Direction.DESCENDING)
            .snapshots()
            .map { qs ->
                qs.documents.mapNotNull { doc ->
                    doc.toObject(TransactionDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedWith(compareByDescending<TransactionDoc> { it.dateISO }.thenByDescending { it.time }.thenByDescending { it.txIdNum })
            }
            .catch { e ->
                if (e is CancellationException) throw e
                val cause = e.cause
                if (cause is CancellationException) throw cause
                handleFirestoreError(e, FirestoreOperationType.LIST, path)
                emit(emptyList())
            }
    }

    fun observeGoals(userId: String): Flow<List<GoalDoc>> {
        val path = "users/$userId/goals"
        return firestore.collection(path)
            .snapshots()
            .map { qs ->
                qs.documents.mapNotNull { doc ->
                    doc.toObject(GoalDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                val cause = e.cause
                if (cause is CancellationException) throw cause
                handleFirestoreError(e, FirestoreOperationType.LIST, path)
                emit(emptyList())
            }
    }

    fun observeLoans(userId: String): Flow<List<LoanDoc>> {
        val path = "users/$userId/loans"
        return firestore.collection(path)
            .snapshots()
            .map { qs ->
                qs.documents.mapNotNull { doc ->
                    doc.toObject(LoanDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                val cause = e.cause
                if (cause is CancellationException) throw cause
                handleFirestoreError(e, FirestoreOperationType.LIST, path)
                emit(emptyList())
            }
    }

    fun observeCreditCards(userId: String): Flow<List<CreditCardDoc>> {
        val path = "users/$userId/creditCards"
        return firestore.collection(path)
            .snapshots()
            .map { qs ->
                qs.documents.mapNotNull { doc ->
                    doc.toObject(CreditCardDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                val cause = e.cause
                if (cause is CancellationException) throw cause
                handleFirestoreError(e, FirestoreOperationType.LIST, path)
                emit(emptyList())
            }
    }

    fun observeSubscriptions(userId: String): Flow<List<SubscriptionDoc>> {
        val path = "users/$userId/subscriptions"
        return firestore.collection(path)
            .snapshots()
            .map { qs ->
                qs.documents.mapNotNull { doc ->
                    doc.toObject(SubscriptionDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedBy { it.billingDay }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                val cause = e.cause
                if (cause is CancellationException) throw cause
                handleFirestoreError(e, FirestoreOperationType.LIST, path)
                emit(emptyList())
            }
    }

    suspend fun hasRemoteConfig(userId: String): Result<Boolean> {
        val path = "users/$userId"
        return try {
            val snap = firestore.document(path).get().await()
            Result.success(snap.exists())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun upsertUserConfig(displayName: String, email: String, state: MoMoneyState): Result<Unit> {
        val userId = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "users/$userId"
        return try {
            val ref = firestore.document(path)
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(FirestoreMappers.configUpdateMap(displayName, email, state)).await()
            } else {
                ref.set(FirestoreMappers.configCreateMap(userId, displayName, email, state)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun pushFullState(displayName: String, email: String, state: MoMoneyState): Result<Unit> {
        val userId = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val userPath = "users/$userId"
        return try {
            // Upsert user config first
            upsertUserConfig(displayName, email, state).getOrThrow()

            // Batch upload transactions, goals, loans, and credit cards
            val batch = firestore.batch()
            val existingTxIds = firestore.collection("$userPath/transactions").get().await().documents.map { it.id }.toSet()
            val targetTxIds = mutableSetOf<String>()
            state.transactions.forEach { tx ->
                val id = FirestoreMappers.txDocId(tx)
                targetTxIds.add(id)
                val ref = firestore.document("$userPath/transactions/$id")
                if (existingTxIds.contains(id)) {
                    batch.update(ref, FirestoreMappers.txUpdateFields(tx))
                } else {
                    batch.set(ref, FirestoreMappers.txCreateMap(userId, tx))
                }
            }
            existingTxIds.filterNot { targetTxIds.contains(it) }.forEach { staleId ->
                batch.delete(firestore.document("$userPath/transactions/$staleId"))
            }

            val existingGoalIds = firestore.collection("$userPath/goals").get().await().documents.map { it.id }.toSet()
            val targetGoalIds = mutableSetOf<String>()
            state.goals.forEach { g ->
                val id = FirestoreMappers.sanitizeDocId(g.id, "g")
                targetGoalIds.add(id)
                val ref = firestore.document("$userPath/goals/$id")
                if (existingGoalIds.contains(id)) {
                    batch.update(ref, FirestoreMappers.goalUpdateFields(g))
                } else {
                    batch.set(ref, FirestoreMappers.goalCreateMap(userId, g))
                }
            }
            existingGoalIds.filterNot { targetGoalIds.contains(it) }.forEach { staleId ->
                batch.delete(firestore.document("$userPath/goals/$staleId"))
            }

            val existingLoanIds = firestore.collection("$userPath/loans").get().await().documents.map { it.id }.toSet()
            val targetLoanIds = mutableSetOf<String>()
            state.loans.forEach { l ->
                val id = FirestoreMappers.sanitizeDocId(l.id, "ln")
                targetLoanIds.add(id)
                val ref = firestore.document("$userPath/loans/$id")
                if (existingLoanIds.contains(id)) {
                    batch.update(
                        ref,
                        mapOf(
                            "type" to if (l.type == "borrowed") "borrowed" else "lent",
                            "person" to l.person.trim().ifEmpty { "Contacto" }.take(100),
                            "amount" to l.amount.coerceAtLeast(0.01),
                            "paid" to l.paid.coerceAtLeast(0.0),
                            "dueDate" to l.dueDate.ifBlank { MoMoneyCalculations.addDaysIso(MoMoneyCalculations.todayIso(), 30) }.take(20),
                            "note" to l.note.take(160),
                            "settled" to l.settled,
                            "personAvatar" to when (l.personAvatar) {
                                "male", "female" -> l.personAvatar
                                else -> "neutral"
                            },
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    batch.set(ref, FirestoreMappers.loanCreateMap(userId, l))
                }
            }
            existingLoanIds.filterNot { targetLoanIds.contains(it) }.forEach { staleId ->
                batch.delete(firestore.document("$userPath/loans/$staleId"))
            }

            val existingCardIds = firestore.collection("$userPath/creditCards").get().await().documents.map { it.id }.toSet()
            val targetCardIds = mutableSetOf<String>()
            state.creditCards.forEach { c ->
                val id = FirestoreMappers.sanitizeDocId(c.id, "cc")
                targetCardIds.add(id)
                val ref = firestore.document("$userPath/creditCards/$id")
                if (existingCardIds.contains(id)) {
                    val cleanLast4 = c.last4.filter { it.isDigit() }.takeLast(4).padStart(4, '0')
                    batch.update(
                        ref,
                        mapOf(
                            "alias" to c.alias.trim().ifEmpty { "Tarjeta" }.take(80),
                            "bank" to c.bank.trim().ifEmpty { "Banco" }.take(80),
                            "network" to c.network.ifBlank { "Visa" }.take(30),
                            "last4" to cleanLast4,
                            "expiry" to c.expiry.ifBlank { "12/30" }.take(10),
                            "limit" to c.limit.coerceAtLeast(1.0),
                            "balance" to c.balance.coerceAtLeast(0.0),
                            "cutoffDay" to c.cutoffDay.coerceIn(1, 31),
                            "dueDay" to c.dueDay.coerceIn(1, 31),
                            "frozen" to c.frozen,
                            "paletteKey" to c.paletteKey.ifBlank { "indigo" }.take(30),
                            "cardType" to if (c.cardType == "debit") "debit" else "credit",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    batch.set(ref, FirestoreMappers.creditCardCreateMap(userId, c))
                }
            }
            existingCardIds.filterNot { targetCardIds.contains(it) }.forEach { staleId ->
                batch.delete(firestore.document("$userPath/creditCards/$staleId"))
            }

            val existingSubIds = firestore.collection("$userPath/subscriptions").get().await().documents.map { it.id }.toSet()
            val targetSubIds = mutableSetOf<String>()
            state.subscriptions.forEach { s ->
                val id = FirestoreMappers.sanitizeDocId(s.id, "sub")
                targetSubIds.add(id)
                val ref = firestore.document("$userPath/subscriptions/$id")
                if (existingSubIds.contains(id)) {
                    batch.update(ref, FirestoreMappers.subscriptionUpdateFields(s))
                } else {
                    batch.set(ref, FirestoreMappers.subscriptionCreateMap(userId, s))
                }
            }
            existingSubIds.filterNot { targetSubIds.contains(it) }.forEach { staleId ->
                batch.delete(firestore.document("$userPath/subscriptions/$staleId"))
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.WRITE, userPath)
            Result.failure(e)
        }
    }

    suspend fun upsertTransaction(tx: TransactionItem): Result<Unit> {
        val userId = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "users/$userId/transactions/${FirestoreMappers.txDocId(tx)}"
        return try {
            val ref = firestore.document(path)
            if (ref.get().await().exists()) {
                ref.update(FirestoreMappers.txUpdateFields(tx)).await()
            } else {
                ref.set(FirestoreMappers.txCreateMap(userId, tx)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTransaction(txId: Long): Result<Unit> {
        val userId = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "users/$userId/transactions/tx-$txId"
        return try {
            firestore.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertGoal(goal: GoalItem): Result<Unit> {
        val userId = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val id = FirestoreMappers.sanitizeDocId(goal.id, "g")
        val path = "users/$userId/goals/$id"
        return try {
            val ref = firestore.document(path)
            if (ref.get().await().exists()) {
                ref.update(FirestoreMappers.goalUpdateFields(goal)).await()
            } else {
                ref.set(FirestoreMappers.goalCreateMap(userId, goal)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteGoal(goalId: String): Result<Unit> {
        val userId = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val id = FirestoreMappers.sanitizeDocId(goalId, "g")
        val path = "users/$userId/goals/$id"
        return try {
            firestore.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertLoan(loan: LoanItem): Result<Unit> {
        val userId = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val id = FirestoreMappers.sanitizeDocId(loan.id, "ln")
        val path = "users/$userId/loans/$id"
        return try {
            val ref = firestore.document(path)
            if (ref.get().await().exists()) {
                ref.update(
                    mapOf(
                        "type" to if (loan.type == "borrowed") "borrowed" else "lent",
                        "person" to loan.person.trim().ifEmpty { "Contacto" }.take(100),
                        "amount" to loan.amount.coerceAtLeast(0.01),
                        "paid" to loan.paid.coerceAtLeast(0.0),
                        "dueDate" to loan.dueDate.ifBlank { MoMoneyCalculations.addDaysIso(MoMoneyCalculations.todayIso(), 30) }.take(20),
                        "note" to loan.note.take(160),
                        "settled" to loan.settled,
                        "personAvatar" to when (loan.personAvatar) {
                            "male", "female" -> loan.personAvatar
                            else -> "neutral"
                        },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(FirestoreMappers.loanCreateMap(userId, loan)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteLoan(loanId: String): Result<Unit> {
        val userId = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val id = FirestoreMappers.sanitizeDocId(loanId, "ln")
        val path = "users/$userId/loans/$id"
        return try {
            firestore.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertCreditCard(card: CreditCardItem): Result<Unit> {
        val userId = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val id = FirestoreMappers.sanitizeDocId(card.id, "cc")
        val path = "users/$userId/creditCards/$id"
        return try {
            val ref = firestore.document(path)
            if (ref.get().await().exists()) {
                val cleanLast4 = card.last4.filter { it.isDigit() }.takeLast(4).padStart(4, '0')
                ref.update(
                    mapOf(
                        "alias" to card.alias.trim().ifEmpty { "Tarjeta" }.take(80),
                        "bank" to card.bank.trim().ifEmpty { "Banco" }.take(80),
                        "network" to card.network.ifBlank { "Visa" }.take(30),
                        "last4" to cleanLast4,
                        "expiry" to card.expiry.ifBlank { "12/30" }.take(10),
                        "limit" to card.limit.coerceAtLeast(1.0),
                        "balance" to card.balance.coerceAtLeast(0.0),
                        "cutoffDay" to card.cutoffDay.coerceIn(1, 31),
                        "dueDay" to card.dueDay.coerceIn(1, 31),
                        "frozen" to card.frozen,
                        "paletteKey" to card.paletteKey.ifBlank { "indigo" }.take(30),
                        "cardType" to if (card.cardType == "debit") "debit" else "credit",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(FirestoreMappers.creditCardCreateMap(userId, card)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCreditCard(cardId: String): Result<Unit> {
        val userId = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val id = FirestoreMappers.sanitizeDocId(cardId, "cc")
        val path = "users/$userId/creditCards/$id"
        return try {
            firestore.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertSubscription(sub: SubscriptionItem): Result<Unit> {
        val userId = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val id = FirestoreMappers.sanitizeDocId(sub.id, "sub")
        val path = "users/$userId/subscriptions/$id"
        return try {
            val ref = firestore.document(path)
            if (ref.get().await().exists()) {
                ref.update(FirestoreMappers.subscriptionUpdateFields(sub)).await()
            } else {
                ref.set(FirestoreMappers.subscriptionCreateMap(userId, sub)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSubscription(subId: String): Result<Unit> {
        val userId = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val id = FirestoreMappers.sanitizeDocId(subId, "sub")
        val path = "users/$userId/subscriptions/$id"
        return try {
            firestore.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.DELETE, path)
            Result.failure(e)
        }
    }
}

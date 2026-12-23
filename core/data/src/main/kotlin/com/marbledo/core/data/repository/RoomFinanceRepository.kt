package com.marbledo.core.data.repository

import com.marbledo.core.data.db.CheckEntity
import com.marbledo.core.data.db.DebtEntity
import com.marbledo.core.data.db.MarbleDatabase
import androidx.room.withTransaction
import com.marbledo.domain.model.Check
import com.marbledo.domain.model.Debt
import com.marbledo.domain.repository.FinanceRepository
import com.marbledo.domain.repository.FinanceSnapshot
import com.marbledo.domain.util.FinanceAmountParser
import com.marbledo.domain.util.FinancePayments
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class RoomFinanceRepository(
    private val database: MarbleDatabase,
) : FinanceRepository {
    private val debtDao get() = database.debtDao()
    private val checkDao get() = database.checkDao()

    override fun observe(): Flow<FinanceSnapshot> = combine(
        debtDao.observeAll(),
        checkDao.observeAll(),
    ) { debts, checks ->
        FinanceSnapshot(
            debts = debts.map { it.toDomain() },
            checks = checks.map { it.toDomain() },
        )
    }

    override suspend fun snapshot(): FinanceSnapshot = FinanceSnapshot(
        debts = debtDao.snapshot().map { it.toDomain() },
        checks = checkDao.snapshot().map { it.toDomain() },
    )

    /**
     * The update time of a settled record is the day it was settled, which is what "settled this
     * month" counts. Correcting a typo in an old record must not move it into this month.
     */
    override suspend fun saveDebt(debt: Debt): Long = database.withTransaction {
        val before = debtDao.getById(debt.id)
        val savedAt = before?.updatedAtEpochMillis?.takeIf { before.isPaid && debt.isPaid } ?: System.currentTimeMillis()
        debtDao.insert(debt.copy(updatedAtEpochMillis = savedAt).toEntity())
    }

    override suspend fun saveNewDebts(debts: List<Debt>): List<Long> =
        debtDao.insertNewDebts(debts.map { it.copy(id = 0).toEntity() })

    override suspend fun saveCheck(check: Check): Long = database.withTransaction {
        val before = checkDao.getById(check.id)
        val savedAt = before?.updatedAtEpochMillis?.takeIf { before.isCleared && check.isCleared } ?: System.currentTimeMillis()
        checkDao.insert(check.copy(updatedAtEpochMillis = savedAt).toEntity())
    }

    override suspend fun recordDebtPayment(id: Long, amount: Double) {
        if (!amount.isFinite() || amount <= 0.0) return
        database.withTransaction {
            val debt = debtDao.getById(id)?.toDomain() ?: return@withTransaction
            if (debt.isPaid) return@withTransaction
            val paid = FinancePayments.add(debt, amount)
            // The stored row may still be in Rial; saving the folded record keeps both amounts in one unit.
            debtDao.insert(paid.copy(updatedAtEpochMillis = System.currentTimeMillis()).toEntity())
        }
    }

    override suspend fun setDebtPaid(id: Long, paid: Boolean) {
        debtDao.setPaid(id, paid, System.currentTimeMillis())
    }

    override suspend fun setCheckCleared(id: Long, cleared: Boolean) {
        checkDao.setCleared(id, cleared, System.currentTimeMillis())
    }

    override suspend fun deleteDebt(id: Long) = debtDao.delete(id)

    override suspend fun deleteCheck(id: Long) = checkDao.delete(id)

    override suspend fun replaceAll(snapshot: FinanceSnapshot) = database.withTransaction {
        debtDao.replaceAll(snapshot.debts.map { it.toEntity() })
        checkDao.replaceAll(snapshot.checks.map { it.toEntity() })
    }

    private fun Debt.toEntity(): DebtEntity {
        val (tomanAmount, tomanCurrency) = taman(amount, currency)
        val (tomanPaid, _) = taman(paidAmount, currency)
        return DebtEntity(
        id = id,
        title = title.trim(),
        amount = tomanAmount,
        currency = tomanCurrency.trim().uppercase(),
        dueAtEpochMillis = dueAtEpochMillis,
        isPaid = isPaid,
        creditor = creditor.trim(),
        description = description.trim(),
        createdAtEpochMillis = createdAtEpochMillis,
        updatedAtEpochMillis = updatedAtEpochMillis,
        isReceivable = isReceivable,
        paidAmount = tomanPaid,
        )
    }

    private fun Check.toEntity(): CheckEntity {
        val (tomanAmount, tomanCurrency) = taman(amount, currency)
        return CheckEntity(
        id = id,
        title = title.trim(),
        amount = tomanAmount,
        currency = tomanCurrency.trim().uppercase(),
        dueAtEpochMillis = dueAtEpochMillis,
        isCleared = isCleared,
        bankName = bankName.trim(),
        accountNumber = accountNumber.trim(),
        description = description.trim(),
        createdAtEpochMillis = createdAtEpochMillis,
        updatedAtEpochMillis = updatedAtEpochMillis,
        isReceivable = isReceivable,
        )
    }

    /**
     * Rial left the ledger when Toman became the only Iranian currency. Legacy rows are folded
     * into Toman at the fixed ten-to-one rate at this boundary — reads, saves and restored
     * backups all pass through here — so a stored Rial amount keeps its real value and the UI
     * never meets the old code again.
     */
    private fun taman(amount: Double, currency: String): Pair<Double, String> =
        FinanceAmountParser.taman(amount, currency)

    private fun DebtEntity.toDomain(): Debt {
        val (tomanAmount, tomanCurrency) = taman(amount, currency)
        val (tomanPaid, _) = taman(paidAmount, currency)
        return Debt(
        id = id,
        title = title,
        amount = tomanAmount,
        currency = tomanCurrency,
        dueAtEpochMillis = dueAtEpochMillis,
        isPaid = isPaid,
        creditor = creditor,
        description = description,
        createdAtEpochMillis = createdAtEpochMillis,
        updatedAtEpochMillis = updatedAtEpochMillis,
        isReceivable = isReceivable,
        paidAmount = tomanPaid,
        )
    }

    private fun CheckEntity.toDomain(): Check {
        val (tomanAmount, tomanCurrency) = taman(amount, currency)
        return Check(
        id = id,
        title = title,
        amount = tomanAmount,
        currency = tomanCurrency,
        dueAtEpochMillis = dueAtEpochMillis,
        isCleared = isCleared,
        bankName = bankName,
        accountNumber = accountNumber,
        description = description,
        createdAtEpochMillis = createdAtEpochMillis,
        updatedAtEpochMillis = updatedAtEpochMillis,
        isReceivable = isReceivable,
        )
    }
}

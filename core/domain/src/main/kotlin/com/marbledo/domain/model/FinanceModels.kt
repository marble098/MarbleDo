package com.marbledo.domain.model

import java.math.BigDecimal
import kotlinx.serialization.Serializable

@Serializable
data class Debt(
    val id: Long = 0,
    val title: String,
    val amount: Double = 0.0,
    val currency: String = "IRT",
    val dueAtEpochMillis: Long? = null,
    val isPaid: Boolean = false,
    val creditor: String = "",
    val description: String = "",
    val createdAtEpochMillis: Long = System.currentTimeMillis(),
    val updatedAtEpochMillis: Long = System.currentTimeMillis(),
    /** True when somebody owes this money to the user; false when the user owes it. */
    val isReceivable: Boolean = false,
    /** What has been handed over so far. A part payment keeps the record open for the rest. */
    val paidAmount: Double = 0.0,
) {
    /** What is still open: nothing once the record is settled, otherwise the amount minus the part payments. */
    val remainingAmount: Double
        get() = if (isPaid) {
            0.0
        } else {
            BigDecimal.valueOf(amount).subtract(BigDecimal.valueOf(paidAmount)).max(BigDecimal.ZERO).toDouble()
        }

    /** True while some, but not all, of the amount has been paid. */
    val isPartlyPaid: Boolean get() = !isPaid && paidAmount > 0.0

    init {
        require(title.isNotBlank()) { "Debt title cannot be blank" }
        require(amount.isFinite() && amount >= 0.0) { "Debt amount must be finite and cannot be negative" }
        require(paidAmount.isFinite() && paidAmount >= 0.0) { "Paid amount must be finite and cannot be negative" }
    }
}

@Serializable
data class Check(
    val id: Long = 0,
    val title: String,
    val amount: Double = 0.0,
    val currency: String = "IRT",
    val dueAtEpochMillis: Long? = null,
    val isCleared: Boolean = false,
    val bankName: String = "",
    val accountNumber: String = "",
    val description: String = "",
    val createdAtEpochMillis: Long = System.currentTimeMillis(),
    val updatedAtEpochMillis: Long = System.currentTimeMillis(),
    /** True for a cheque the user will cash; false for one the user has written. */
    val isReceivable: Boolean = false,
) {
    init {
        require(title.isNotBlank()) { "Check title cannot be blank" }
        require(amount.isFinite() && amount >= 0.0) { "Check amount must be finite and cannot be negative" }
    }
}

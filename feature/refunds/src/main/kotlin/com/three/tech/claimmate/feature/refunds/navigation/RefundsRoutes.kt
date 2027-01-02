package com.three.tech.claimmate.feature.refunds.navigation

import kotlinx.serialization.Serializable

@Serializable
data object RefundsListRoute

@Serializable
data class AddRefundRoute(
    val editRefundId: String? = null,
    val purchaseId: String? = null,
    val returnId: String? = null,
    val merchant: String? = null,
)

@Serializable
data class RefundDetailRoute(val refundId: String)

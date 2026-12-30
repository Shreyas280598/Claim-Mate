package com.three.tech.claimmate.feature.refunds.navigation

import kotlinx.serialization.Serializable

@Serializable
data object RefundsListRoute

@Serializable
data object AddRefundRoute

@Serializable
data class RefundDetailRoute(val refundId: String)

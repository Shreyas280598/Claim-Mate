package com.three.tech.claimmate.feature.claims.navigation

import kotlinx.serialization.Serializable

@Serializable
data class ComplaintDraftRoute(
    val purchaseId: String? = null,
    val refundId: String? = null,
)

package com.three.tech.claimmate.feature.purchases.navigation

import kotlinx.serialization.Serializable

@Serializable
data object PurchasesListRoute

@Serializable
data class AddPurchaseRoute(
    val editPurchaseId: String? = null,
    val sharedUri: String? = null,
)

@Serializable
data class PurchaseDetailRoute(val purchaseId: String)

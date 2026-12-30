package com.three.tech.claimmate.feature.purchases.navigation

import kotlinx.serialization.Serializable

@Serializable
data object PurchasesListRoute

@Serializable
data object AddPurchaseRoute

@Serializable
data class PurchaseDetailRoute(val purchaseId: String)

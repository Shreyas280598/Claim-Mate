package com.three.tech.claimmate.data.mapper

import com.three.tech.claimmate.core.common.Money
import com.three.tech.claimmate.core.database.entity.PurchaseEntity
import com.three.tech.claimmate.core.model.Purchase

fun PurchaseEntity.toDomain(): Purchase {
    val minor = amountMinor
    val currency = currencyCode
    val money = if (minor != null && currency != null) {
        Money(amountMinor = minor, currencyCode = currency)
    } else {
        null
    }
    return Purchase(
        id = id,
        name = name,
        purchaseDate = purchaseDate,
        amount = money,
        retailer = retailer,
        category = category,
        brand = brand,
        model = model,
        serialNumber = serialNumber,
        orderReference = orderReference,
        invoiceNumber = invoiceNumber,
        notes = notes,
        archivedAt = archivedAt,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}

fun Purchase.toEntity(): PurchaseEntity = PurchaseEntity(
    id = id,
    name = name,
    purchaseDate = purchaseDate,
    amountMinor = amount?.amountMinor,
    currencyCode = amount?.currencyCode,
    retailer = retailer,
    category = category,
    brand = brand,
    model = model,
    serialNumber = serialNumber,
    orderReference = orderReference,
    invoiceNumber = invoiceNumber,
    notes = notes,
    archivedAt = archivedAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

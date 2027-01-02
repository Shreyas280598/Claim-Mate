package com.three.tech.claimmate.domain.usecase

import com.three.tech.claimmate.core.model.FollowUpCategory
import com.three.tech.claimmate.core.model.MaintenanceRecurrence
import com.three.tech.claimmate.core.model.Purchase
import com.three.tech.claimmate.core.model.RecurrenceUnit
import com.three.tech.claimmate.core.model.Refund
import com.three.tech.claimmate.domain.service.OcrExtractionResult
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

/**
 * Calculates the next maintenance date using calendar arithmetic (never 30-day approximations).
 */
class CalculateNextMaintenanceDateUseCase @Inject constructor() {
    operator fun invoke(baseDate: LocalDate, recurrence: MaintenanceRecurrence): LocalDate =
        when (recurrence.unit) {
            RecurrenceUnit.DAYS -> baseDate.plusDays(recurrence.interval.toLong())
            RecurrenceUnit.MONTHS -> baseDate.plusMonths(recurrence.interval.toLong())
            RecurrenceUnit.YEARS -> baseDate.plusYears(recurrence.interval.toLong())
        }
}

data class ComplaintDraft(
    val subject: String,
    val body: String,
)

/**
 * Generates an editable offline follow-up/complaint draft from confirmed facts only.
 * Missing fields are clearly labelled with placeholders and never fabricated.
 */
class GenerateComplaintDraftUseCase @Inject constructor() {
    operator fun invoke(
        category: FollowUpCategory,
        purchase: Purchase?,
        refund: Refund?,
        outstandingFormatted: String?,
        requestedResolution: String,
        description: String,
        today: LocalDate,
    ): ComplaintDraft {
        val merchant = refund?.merchant
            ?.takeIf { it.isNotBlank() }
            ?: purchase?.retailer?.takeIf { it.isNotBlank() }
            ?: "[Merchant Name]"
        val itemName = purchase?.name?.takeIf { it.isNotBlank() } ?: "[Product / Service Name]"
        val orderRef = refund?.orderReference?.takeIf { it.isNotBlank() }
            ?: purchase?.orderReference?.takeIf { it.isNotBlank() }
            ?: purchase?.invoiceNumber?.takeIf { it.isNotBlank() }
            ?: "[Order / Invoice Reference]"
        val refundRef = refund?.refundReference?.takeIf { it.isNotBlank() }

        val categoryLabel = when (category) {
            FollowUpCategory.MISSING_REFUND -> "Pending Refund Follow-up"
            FollowUpCategory.DAMAGED_PRODUCT -> "Damaged Product Report"
            FollowUpCategory.REJECTED_WARRANTY -> "Warranty Claim Review Request"
            FollowUpCategory.REJECTED_RETURN -> "Return Request Follow-up"
            FollowUpCategory.DELAYED_SERVICE -> "Delayed Service Follow-up"
            FollowUpCategory.WRONG_ITEM -> "Incorrect Item Delivered"
            FollowUpCategory.OTHER -> "Customer Support Follow-up"
        }

        val subject = "$categoryLabel — $itemName ($orderRef)"

        val body = buildString {
            appendLine("Hello $merchant Support Team,")
            appendLine()
            appendLine("I am writing to follow up regarding the following order:")
            appendLine()
            appendLine("• Item / Service: $itemName")
            appendLine("• Order / Invoice Reference: $orderRef")
            if (purchase != null) {
                appendLine("• Purchase Date: ${purchase.purchaseDate}")
            }
            if (refund != null) {
                appendLine("• Refund Request Date: ${refund.requestDate}")
                if (refundRef != null) {
                    appendLine("• Refund Reference: $refundRef")
                }
                if (outstandingFormatted != null) {
                    appendLine("• Expected / Outstanding Amount: $outstandingFormatted")
                }
                if (refund.expectedDate != null) {
                    appendLine("• Expected Refund Date: ${refund.expectedDate}")
                }
            }
            appendLine("• Follow-up Date: $today")
            appendLine()
            appendLine("Issue Details:")
            appendLine(description.trim().ifEmpty { "[Describe the issue clearly here]" })
            appendLine()
            appendLine("Requested Resolution:")
            appendLine(requestedResolution.trim().ifEmpty { "[State the resolution you are requesting]" })
            appendLine()
            appendLine("Please confirm receipt of this message and share the next update or timeline.")
            appendLine()
            appendLine("Regards,")
            appendLine("[Your Name]")
            appendLine("[Your Phone / Email]")
        }.trimEnd()

        return ComplaintDraft(subject = subject, body = body)
    }
}

/**
 * Conservative local parser for OCR text. Extracts only clear candidate fields and
 * leaves ambiguous values blank so the user confirms every value manually.
 */
class ParseInvoiceTextUseCase @Inject constructor() {
    private val invoiceRegex = Regex("""(?i)(?:invoice|inv|bill)\s*(?:no\.?|number|#)?\s*:?\s*([A-Z0-9][A-Z0-9\-/]{2,24})""")
    private val orderRegex = Regex("""(?i)(?:order)\s*(?:id|no\.?|number|#)?\s*:?\s*([A-Z0-9][A-Z0-9\-/]{3,28})""")
    private val totalRegex = Regex("""(?i)(?:grand\s+total|total\s+amount|amount\s+paid|total)\s*[:\-]?\s*(?:₹|INR|Rs\.?|\$|USD|€|EUR|£|GBP)?\s*([0-9][0-9,]{0,12}(?:\.[0-9]{1,2})?)""")
    private val isoDateRegex = Regex("""\b(20[0-9]{2}-[0-1][0-9]-[0-3][0-9])\b""")
    private val slashDateRegex = Regex("""\b([0-3]?[0-9]/[0-1]?[0-9]/(20[0-9]{2}))\b""")

    operator fun invoke(rawText: String): OcrExtractionResult {
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotBlank() }
        val candidateMerchant = lines.firstOrNull { line ->
            line.length in 3..45 &&
                !line.contains("invoice", ignoreCase = true) &&
                !line.contains("tax", ignoreCase = true) &&
                !line.all { it.isDigit() || it == '-' || it == '/' }
        }
        val candidateInvoice = invoiceRegex.find(rawText)?.groupValues?.getOrNull(1)
        val candidateOrder = orderRegex.find(rawText)?.groupValues?.getOrNull(1)
        val candidateAmount = totalRegex.findAll(rawText).lastOrNull()?.groupValues?.getOrNull(1)?.replace(",", "")
        val candidateCurrency = when {
            rawText.contains("₹") || Regex("""\bINR\b|\bRs\.?\b""", RegexOption.IGNORE_CASE).containsMatchIn(rawText) -> "INR"
            rawText.contains("$") || Regex("""\bUSD\b""", RegexOption.IGNORE_CASE).containsMatchIn(rawText) -> "USD"
            rawText.contains("€") || Regex("""\bEUR\b""", RegexOption.IGNORE_CASE).containsMatchIn(rawText) -> "EUR"
            rawText.contains("£") || Regex("""\bGBP\b""", RegexOption.IGNORE_CASE).containsMatchIn(rawText) -> "GBP"
            else -> null
        }
        val candidateDate = parseCandidateDate(rawText)

        return OcrExtractionResult(
            rawText = rawText,
            candidateMerchant = candidateMerchant,
            candidateInvoiceNumber = candidateInvoice,
            candidateOrderReference = candidateOrder,
            candidatePurchaseDate = candidateDate,
            candidateAmountText = candidateAmount,
            candidateCurrencyCode = candidateCurrency,
        )
    }

    private fun parseCandidateDate(rawText: String): LocalDate? {
        isoDateRegex.find(rawText)?.groupValues?.getOrNull(1)?.let { iso ->
            try {
                return LocalDate.parse(iso)
            } catch (_: Exception) {
                // ignore malformed candidate
            }
        }
        slashDateRegex.find(rawText)?.groupValues?.getOrNull(1)?.let { dmy ->
            try {
                return LocalDate.parse(dmy, DateTimeFormatter.ofPattern("d/M/yyyy", Locale.ROOT))
            } catch (_: Exception) {
                // ignore malformed candidate
            }
        }
        return null
    }
}

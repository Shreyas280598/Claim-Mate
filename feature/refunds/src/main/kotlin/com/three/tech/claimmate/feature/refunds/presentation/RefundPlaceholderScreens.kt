package com.three.tech.claimmate.feature.refunds.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.three.tech.claimmate.core.designsystem.component.BlueprintFeatureRow
import com.three.tech.claimmate.core.designsystem.component.ExpressiveBackHeader
import com.three.tech.claimmate.core.designsystem.component.ExpressiveBackdrop
import com.three.tech.claimmate.core.designsystem.component.ReceiptDivider
import com.three.tech.claimmate.feature.refunds.R

@Composable
fun AddRefundPlaceholderScreen(
    onBack: () -> Unit,
) {
    ExpressiveBackdrop {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            ExpressiveBackHeader(
                title = stringResource(R.string.refunds_add),
                backContentDescription = stringResource(R.string.refunds_back),
                onBack = onBack,
            )
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    BlueprintFeatureRow(
                        icon = Icons.Outlined.AccountBalanceWallet,
                        title = stringResource(R.string.refunds_add),
                        description = stringResource(R.string.refunds_add_phase_note),
                    )
                    ReceiptDivider()
                    Text(
                        text = stringResource(R.string.refunds_hero_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

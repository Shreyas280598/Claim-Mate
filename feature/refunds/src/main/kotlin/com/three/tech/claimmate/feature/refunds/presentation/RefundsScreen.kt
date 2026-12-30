package com.three.tech.claimmate.feature.refunds.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.three.tech.claimmate.core.designsystem.component.BentoActionTile
import com.three.tech.claimmate.core.designsystem.component.EditorialHeader
import com.three.tech.claimmate.core.designsystem.component.ExpressiveBackdrop
import com.three.tech.claimmate.core.designsystem.component.FloatingDockBottomPadding
import com.three.tech.claimmate.core.designsystem.component.ReceiptDivider
import com.three.tech.claimmate.core.designsystem.component.VaultHeroCard
import com.three.tech.claimmate.core.designsystem.theme.ClaimMateTheme
import com.three.tech.claimmate.feature.refunds.R

@Composable
fun RefundsRouteScreen(
    onAddRefund: () -> Unit,
    onPrepareFollowUp: () -> Unit,
) {
    ExpressiveBackdrop {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = FloatingDockBottomPadding),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item {
                EditorialHeader(
                    title = stringResource(R.string.claims_title),
                    subtitle = stringResource(R.string.claims_subtitle),
                    badgeLabel = stringResource(R.string.claims_badge),
                )
            }

            item {
                VaultHeroCard(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    usePrimaryGradient = false,
                ) {
                    Text(
                        text = stringResource(R.string.refunds_hero_title),
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.refunds_hero_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    ReceiptDivider(
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.25f),
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = CircleShape,
                        onClick = onAddRefund,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.refunds_add))
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max)
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    BentoActionTile(
                        title = stringResource(R.string.refunds_add),
                        subtitle = stringResource(R.string.refunds_tile_add_sub),
                        icon = Icons.Outlined.AccountBalanceWallet,
                        onClick = onAddRefund,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        accentContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        accentContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    BentoActionTile(
                        title = stringResource(R.string.claims_draft_complaint),
                        subtitle = stringResource(R.string.refunds_tile_draft_sub),
                        icon = Icons.Outlined.Description,
                        onClick = onPrepareFollowUp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        accentContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        accentContentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                }
            }

            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.94f),
                    border = BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.refunds_flow_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            FlowStepPill(text = stringResource(R.string.refunds_step_pending))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                            FlowStepPill(text = stringResource(R.string.refunds_step_processing))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                            FlowStepPill(text = stringResource(R.string.refunds_step_received))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlowStepPill(text: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

@Preview(name = "Claims Expressive")
@Composable
private fun RefundsEmptyPreview() {
    ClaimMateTheme(dynamicColor = false) {
        RefundsRouteScreen(
            onAddRefund = {},
            onPrepareFollowUp = {},
        )
    }
}

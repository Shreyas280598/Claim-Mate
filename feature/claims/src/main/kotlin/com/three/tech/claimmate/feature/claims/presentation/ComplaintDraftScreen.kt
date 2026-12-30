package com.three.tech.claimmate.feature.claims.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.three.tech.claimmate.core.designsystem.component.BlueprintFeatureRow
import com.three.tech.claimmate.core.designsystem.component.ExpressiveBackHeader
import com.three.tech.claimmate.core.designsystem.component.ExpressiveBackdrop
import com.three.tech.claimmate.feature.claims.R

@Composable
fun ComplaintDraftRouteScreen(
    onBack: () -> Unit,
) {
    ExpressiveBackdrop {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            ExpressiveBackHeader(
                title = stringResource(R.string.claims_draft_title),
                backContentDescription = stringResource(R.string.claims_back),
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
                BlueprintFeatureRow(
                    icon = Icons.Outlined.Description,
                    title = stringResource(R.string.claims_draft_title),
                    description = stringResource(R.string.claims_draft_body),
                    modifier = Modifier.padding(22.dp),
                )
            }
        }
    }
}

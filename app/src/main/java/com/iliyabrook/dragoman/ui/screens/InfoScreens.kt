package com.iliyabrook.dragoman.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.iliyabrook.dragoman.R
import com.iliyabrook.dragoman.ui.components.PaperBackground
import com.iliyabrook.dragoman.ui.components.Wordmark
import com.iliyabrook.dragoman.ui.theme.Coral
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    val date = remember {
        SimpleDateFormat("d MMMM yyyy", Locale.getDefault()).format(Date())
    }
    InfoScaffold(title = stringResource(R.string.privacy_title), onBack = onBack) {
        Text(
            text = stringResource(R.string.privacy_updated, date),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(18.dp))
        PrivacySection(
            title = stringResource(R.string.privacy_section_1_title),
            body = stringResource(R.string.privacy_section_1_body),
        )
        PrivacySection(
            title = stringResource(R.string.privacy_section_2_title),
            body = stringResource(R.string.privacy_section_2_body),
        )
        PrivacySection(
            title = stringResource(R.string.privacy_section_3_title),
            body = stringResource(R.string.privacy_section_3_body),
        )
        PrivacySection(
            title = stringResource(R.string.privacy_section_4_title),
            body = stringResource(R.string.privacy_section_4_body),
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.privacy_contact),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(30.dp))
    }
}

@Composable
fun LicensesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var licenseAsset by remember { mutableStateOf<String?>(null) }
    var licenseTitle by remember { mutableStateOf("") }

    InfoScaffold(title = stringResource(R.string.licenses_title), onBack = onBack) {
        Text(
            text = stringResource(R.string.licenses_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(20.dp))
        LicenseRow("Kotlin", "Apache License 2.0")
        LicenseRow("Jetpack Compose", "Apache License 2.0")
        LicenseRow("Sherpa-ONNX", "Apache License 2.0")
        LicenseRow("ONNX Runtime", "MIT License")
        LicenseRow("OkHttp", "Apache License 2.0")
        LicenseRow("Apache Commons Compress", "Apache License 2.0")
        LicenseRow("Google ML Kit", "Google ML Kit Terms of Service")
        LicenseRow(
            title = "Fraunces",
            subtitle = "SIL Open Font License 1.1",
            onClick = {
                licenseTitle = "Fraunces · SIL OFL 1.1"
                licenseAsset = "licenses/OFL-Fraunces.txt"
            }
        )
        LicenseRow(
            title = "Manrope",
            subtitle = "SIL Open Font License 1.1",
            onClick = {
                licenseTitle = "Manrope · SIL OFL 1.1"
                licenseAsset = "licenses/OFL-Manrope.txt"
            }
        )
        LicenseRow("Material Icons", "Apache License 2.0")
        Spacer(modifier = Modifier.height(30.dp))
    }

    val asset = licenseAsset
    if (asset != null) {
        val text = remember(asset) {
            runCatching {
                context.assets.open(asset).bufferedReader().use { it.readText() }
            }.getOrElse { "License file unavailable." }
        }
        AlertDialog(
            onDismissRequest = { licenseAsset = null },
            title = { Text(licenseTitle) },
            text = {
                Column(
                    modifier = Modifier
                        .height(420.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { licenseAsset = null }) {
                    Text(stringResource(R.string.close))
                }
            },
        )
    }
}

@Composable
private fun InfoScaffold(
    title: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    PaperBackground(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Wordmark()
            }
            Text(
                text = title,
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 10.dp, bottom = 18.dp),
            )
            content()
        }
    }
}

@Composable
private fun PrivacySection(title: String, body: String) {
    Column(modifier = Modifier.padding(bottom = 18.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LicenseRow(
    title: String,
    subtitle: String,
    onClick: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick)
                else Modifier
            )
            .padding(vertical = 10.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = if (onClick != null) Coral else MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

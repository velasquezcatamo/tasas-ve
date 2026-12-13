package com.carlosv.tasasve.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.carlosv.tasasve.data.ExchangeRateParser
import com.carlosv.tasasve.domain.CurrencyCalculator
import com.carlosv.tasasve.model.ExchangeRatesSnapshot
import com.carlosv.tasasve.model.RateType
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasasScreen(
    viewModel: MainViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    fun copyWithToast(label: String, text: String) {
        if (text.isBlank()) return
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar("Copiado: $text")
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                ),
                title = {
                    Column {
                        Text(
                            text = "Tasas VE",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        StatusSubtitle(state = state)
                    }
                },
                actions = {
                    RefreshActionButton(
                        isRefreshing = state.isRefreshing,
                        onClick = { viewModel.refreshRates(isManual = true) }
                    )
                }
            )
        }
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.refreshRates(isManual = true) },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AnimatedVisibility(visible = state.errorMessage != null) {
                    ErrorBanner(
                        message = state.errorMessage.orEmpty(),
                        hasCachedData = state.snapshot != null,
                        onRetry = { viewModel.refreshRates(isManual = true) }
                    )
                }

                if (state.isInitialLoading && state.snapshot == null) {
                    LoadingPlaceholderCard()
                } else if (state.snapshot != null) {
                    val snapshot = state.snapshot!!

                    SectionLabel(text = "Tasas del día")

                    // Row 1: Dólar BCV + Dólar Paralelo
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RateCard(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            title = "Dólar BCV",
                            badgeText = "Oficial",
                            badgeContainer = MaterialTheme.colorScheme.secondaryContainer,
                            badgeContent = MaterialTheme.colorScheme.onSecondaryContainer,
                            accentColor = MaterialTheme.colorScheme.secondary,
                            rate = snapshot.usdBcv,
                            subtitle = ExchangeRateParser.formatTimestamp(snapshot.bcvUpdatedAt)
                                ?: "Banco Central",
                            isSelected = state.selectedRateType == RateType.USD_BCV,
                            onSelect = { viewModel.selectRateType(RateType.USD_BCV) },
                            onCopy = {
                                val raw = snapshot.usdBcv?.let {
                                    CurrencyCalculator.formatAmountVe(it, 2)
                                }
                                if (raw != null) copyWithToast("Dólar BCV", raw)
                            }
                        )

                        val spread = snapshot.spreadPercent()
                        val spreadBadge = spread?.let {
                            val sign = if (it >= 0) "+" else ""
                            "$sign${String.format(java.util.Locale("es", "VE"), "%.1f", it)}%"
                        } ?: "Mercado"

                        RateCard(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            title = "USD Paralelo",
                            badgeText = spreadBadge,
                            badgeContainer = MaterialTheme.colorScheme.primaryContainer,
                            badgeContent = MaterialTheme.colorScheme.onPrimaryContainer,
                            accentColor = MaterialTheme.colorScheme.primary,
                            rate = snapshot.usdParalelo,
                            subtitle = ExchangeRateParser.formatTimestamp(snapshot.paraleloUpdatedAt)
                                ?: "Referencia mercado",
                            isSelected = state.selectedRateType == RateType.USD_PARALELO,
                            onSelect = { viewModel.selectRateType(RateType.USD_PARALELO) },
                            onCopy = {
                                val raw = snapshot.usdParalelo?.let {
                                    CurrencyCalculator.formatAmountVe(it, 2)
                                }
                                if (raw != null) copyWithToast("USD Paralelo", raw)
                            }
                        )
                    }

                    // Row 2: Euro BCV (full width)
                    EuroRateCard(
                        rateBcv = snapshot.eurBcv,
                        rateParalelo = snapshot.eurParalelo,
                        updatedAt = ExchangeRateParser.formatTimestamp(snapshot.bcvUpdatedAt),
                        isSelected = state.selectedRateType == RateType.EUR_BCV,
                        onSelect = { viewModel.selectRateType(RateType.EUR_BCV) },
                        onCopy = {
                            val raw = snapshot.eurBcv?.let {
                                CurrencyCalculator.formatAmountVe(it, 2)
                            }
                            if (raw != null) copyWithToast("Euro BCV", raw)
                        }
                    )

                    Spacer(modifier = Modifier.height(2.dp))
                    SectionLabel(text = "Calculadora en Bolívares")

                    CalculatorCard(
                        state = state,
                        snapshot = snapshot,
                        onSelectRate = viewModel::selectRateType,
                        onForeignChange = viewModel::onForeignInputChange,
                        onVesChange = viewModel::onVesInputChange,
                        onQuickAmount = viewModel::setQuickForeignAmount,
                        onClear = {
                            focusManager.clearFocus()
                            viewModel.clearInputs()
                        },
                        onCopyAmount = { label, value -> copyWithToast(label, value) }
                    )

                    // Comparison strip when user has entered an amount > 0
                    val parsedForeign = CurrencyCalculator.parseDecimal(state.foreignInput)
                    if (parsedForeign != null && parsedForeign > java.math.BigDecimal.ZERO) {
                        ComparisonCard(
                            foreignAmountInput = state.foreignInput,
                            selectedType = state.selectedRateType,
                            snapshot = snapshot,
                            onCopy = { label, text -> copyWithToast(label, text) }
                        )
                    }

                    Text(
                        text = "Fuente: ${snapshot.sourceName} · Toca una tarjeta para calcular con esa tasa",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun StatusSubtitle(state: MainUiState) {
    val snapshot = state.snapshot
    val dotColor: Color
    val label: String

    when {
        state.isRefreshing && snapshot == null -> {
            dotColor = MaterialTheme.colorScheme.primary
            label = "Consultando tasas..."
        }
        snapshot == null -> {
            dotColor = MaterialTheme.colorScheme.error
            label = "Sin datos disponibles"
        }
        snapshot.isFromCache -> {
            dotColor = Color(0xFFD97706)
            label = "Caché · ${ExchangeRateParser.formatShortTime(snapshot.fetchedAtMillis)}"
        }
        else -> {
            dotColor = MaterialTheme.colorScheme.primary
            label = "En línea · ${ExchangeRateParser.formatShortTime(snapshot.fetchedAtMillis)}"
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun RefreshActionButton(
    isRefreshing: Boolean,
    onClick: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "refreshSpin")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    IconButton(
        onClick = onClick,
        enabled = !isRefreshing
    ) {
        Icon(
            imageVector = AppIcons.Refresh,
            contentDescription = "Actualizar tasas",
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = if (isRefreshing) Modifier.rotate(angle) else Modifier
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(horizontal = 2.dp)
    )
}

@Composable
private fun ErrorBanner(
    message: String,
    hasCachedData: Boolean,
    onRetry: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                if (hasCachedData) {
                    Text(
                        text = "Mostrando últimas tasas guardadas.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                    )
                }
            }
            TextButton(
                onClick = onRetry,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                )
            ) {
                Text("Reintentar", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun LoadingPlaceholderCard() {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(26.dp),
                strokeWidth = 2.5.dp
            )
            Column {
                Text(
                    text = "Obteniendo tasas actualizadas...",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Consultando Dólar BCV, Paralelo y Euro",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun RateCard(
    modifier: Modifier = Modifier,
    title: String,
    badgeText: String,
    badgeContainer: Color,
    badgeContent: Color,
    accentColor: Color,
    rate: Double?,
    subtitle: String,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onCopy: () -> Unit
) {
    val isEnabled = rate != null && rate > 0.0
    val border = if (isSelected) {
        BorderStroke(2.dp, accentColor)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    Card(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = isEnabled, onClick = onSelect),
        shape = RoundedCornerShape(18.dp),
        border = border,
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                accentColor.copy(alpha = 0.07f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeContainer
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeContent,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = if (isEnabled) "Bs. ${CurrencyCalculator.formatAmountVe(rate, 2)}" else "No disp.",
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp),
                color = if (isEnabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isEnabled) {
                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.Copy,
                            contentDescription = "Copiar $title",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EuroRateCard(
    rateBcv: Double?,
    rateParalelo: Double?,
    updatedAt: String?,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onCopy: () -> Unit
) {
    val isEnabled = rateBcv != null && rateBcv > 0.0
    val accent = MaterialTheme.colorScheme.tertiary
    val border = if (isSelected) {
        BorderStroke(2.dp, accent)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = isEnabled, onClick = onSelect),
        shape = RoundedCornerShape(18.dp),
        border = border,
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                accent.copy(alpha = 0.07f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Euro BCV",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Text(
                            text = "Oficial €",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }

                val detailText = buildString {
                    if (rateParalelo != null && rateParalelo > 0.0) {
                        append("Paralelo: Bs. ${CurrencyCalculator.formatAmountVe(rateParalelo, 2)}")
                    } else if (!updatedAt.isNullOrBlank()) {
                        append(updatedAt)
                    } else {
                        append("Banco Central de Venezuela")
                    }
                }
                Text(
                    text = detailText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (isEnabled) "Bs. ${CurrencyCalculator.formatAmountVe(rateBcv, 2)}" else "No disp.",
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (isEnabled) {
                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.Copy,
                            contentDescription = "Copiar Euro BCV",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalculatorCard(
    state: MainUiState,
    snapshot: ExchangeRatesSnapshot,
    onSelectRate: (RateType) -> Unit,
    onForeignChange: (String) -> Unit,
    onVesChange: (String) -> Unit,
    onQuickAmount: (Int) -> Unit,
    onClear: () -> Unit,
    onCopyAmount: (String, String) -> Unit
) {
    val activeRate = state.activeRate
    val focusManager = LocalFocusManager.current
    val rateType = state.selectedRateType

    Card(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Segmented selector row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                RateType.entries.forEach { option ->
                    val available = snapshot.rateFor(option) != null
                    val selected = option == rateType
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable(enabled = available) { onSelectRate(option) },
                        shape = RoundedCornerShape(9.dp),
                        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                        shadowElevation = if (selected) 1.dp else 0.dp
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                        ) {
                            Text(
                                text = option.chipLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = when {
                                    !available -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                    selected -> MaterialTheme.colorScheme.onSurface
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Active rate summary + Clear button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val rateLabel = if (activeRate != null) {
                    "1 ${rateType.currencyCode} = Bs. ${CurrencyCalculator.formatAmountVe(activeRate, 2)}"
                } else {
                    "Tasa no disponible"
                }
                Text(
                    text = rateLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                if (state.foreignInput.isNotEmpty() || state.vesInput.isNotEmpty()) {
                    Text(
                        text = "Limpiar",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onClear)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            // Foreign currency input
            OutlinedTextField(
                value = state.foreignInput,
                onValueChange = onForeignChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = activeRate != null,
                label = { Text("Monto en ${rateType.currencyCode} (${rateType.title})") },
                placeholder = { Text("0.00") },
                prefix = {
                    Text(
                        text = "${rateType.symbol} ",
                        fontWeight = FontWeight.SemiBold
                    )
                },
                trailingIcon = {
                    val parsed = CurrencyCalculator.parseDecimal(state.foreignInput)
                    if (parsed != null) {
                        IconButton(
                            onClick = {
                                onCopyAmount(
                                    rateType.currencyCode,
                                    CurrencyCalculator.formatPlainCopy(parsed)
                                )
                            }
                        ) {
                            Icon(
                                imageVector = AppIcons.Copy,
                                contentDescription = "Copiar monto en ${rateType.currencyCode}",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { focusManager.clearFocus() }
                ),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                )
            )

            // Bidirectional indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                Icon(
                    imageVector = AppIcons.SwapVert,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Escribe en cualquiera",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
            }

            // Bolívares input
            OutlinedTextField(
                value = state.vesInput,
                onValueChange = onVesChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = activeRate != null,
                label = { Text("Monto en Bolívares (VES)") },
                placeholder = { Text("0.00") },
                prefix = {
                    Text(
                        text = "Bs. ",
                        fontWeight = FontWeight.SemiBold
                    )
                },
                trailingIcon = {
                    val parsed = CurrencyCalculator.parseDecimal(state.vesInput)
                    if (parsed != null) {
                        IconButton(
                            onClick = {
                                onCopyAmount(
                                    "Bolívares",
                                    CurrencyCalculator.formatPlainCopy(parsed)
                                )
                            }
                        ) {
                            Icon(
                                imageVector = AppIcons.Copy,
                                contentDescription = "Copiar Bolívares",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                supportingText = {
                    val parsedVes = CurrencyCalculator.parseDecimal(state.vesInput)
                    if (parsedVes != null) {
                        Text(
                            text = "Total: Bs. ${CurrencyCalculator.formatAmountVe(parsedVes, 2)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { focusManager.clearFocus() }
                ),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                )
            )

            // Quick amount chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(1, 5, 10, 20, 50, 100).forEach { amount ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = activeRate != null) {
                                onQuickAmount(amount)
                            }
                    ) {
                        Text(
                            text = "${rateType.symbol}$amount",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ComparisonCard(
    foreignAmountInput: String,
    selectedType: RateType,
    snapshot: ExchangeRatesSnapshot,
    onCopy: (String, String) -> Unit
) {
    val parsedForeign = CurrencyCalculator.parseDecimal(foreignAmountInput) ?: return
    val formattedForeign = CurrencyCalculator.formatAmountVe(parsedForeign, 2)

    Card(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(PaddingValues(16.dp)),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Comparativa para $formattedForeign unidades",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            RateType.entries.forEachIndexed { index, type ->
                val rate = snapshot.rateFor(type)
                val resultVes = CurrencyCalculator.foreignToVes(foreignAmountInput, rate)
                if (resultVes != null) {
                    if (index > 0) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                onCopy(type.title, CurrencyCalculator.formatPlainCopy(resultVes))
                            }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${type.symbol}$formattedForeign ${type.title}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (type == selectedType) FontWeight.Bold else FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Bs. ${CurrencyCalculator.formatAmountVe(resultVes, 2)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (type == selectedType) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }
        }
    }
}

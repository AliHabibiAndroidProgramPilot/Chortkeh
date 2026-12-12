package info.alihabibi.home

import android.Manifest
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastMapIndexed
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import info.alihabibi.common.PersianDateFormatter
import info.alihabibi.common.Utils
import info.alihabibi.common_android.AndroidUtils
import info.alihabibi.common_android.RequestNotificationPermission
import info.alihabibi.common_android.snackbar.SnackBarController
import info.alihabibi.common_android.snackbar.SnackBarEvent
import info.alihabibi.designsystem.R
import info.alihabibi.designsystem.theme.Gray8
import info.alihabibi.designsystem.theme.NeutralGray
import info.alihabibi.designsystem.theme.Primary
import info.alihabibi.model.ui_model.transaction.TransactionUiModel
import info.alihabibi.ui.buttons.AppFeatureBotton
import info.alihabibi.ui.buttons.AppFeatures
import info.alihabibi.ui.buttons.AppOutlinedButton
import info.alihabibi.ui.charts.gauge_chart.GaugeChart
import info.alihabibi.ui.charts.gauge_chart.GaugeChartData
import info.alihabibi.ui.charts.gauge_chart.GaugeChartState
import info.alihabibi.ui.charts.pie_chart.AppPieChart
import info.alihabibi.ui.charts.pie_chart.PieChartData
import info.alihabibi.ui.dialogs.AppDialog
import info.alihabibi.ui.dialogs.ChannelListedBottomSheet
import info.alihabibi.ui.dialogs.TransactionDetailsBottomSheet
import info.alihabibi.ui.headrs.HomePageHeader
import info.alihabibi.ui.items.TransactionItem
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

@Composable
fun HomeDestination(
    viewModel: HomeViewModel = koinViewModel(),
    onAnnouncements: () -> Unit = {},
    onNewChannel: () -> Unit = {},
    onChannels: () -> Unit = {},
    onEditTransaction: (Long) -> Unit = {}
) {

    val content = LocalContext.current
    val scope = rememberCoroutineScope()

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    HomeScreen(
        uiState = uiState,
        onAppFeature = {
            scope.launch {
                SnackBarController.sendEvent(
                    SnackBarEvent(Utils.getStringResources(content, R.string.not_available))
                )
            }
        },
        onAnnouncements = onAnnouncements,
        onNewChannel = onNewChannel,
        onChannels = onChannels,
        onEditTransaction = onEditTransaction,
        onDeleteTransaction = { transactionId ->
            viewModel.onEvent(HomeUiIntent.DeleteTransaction(transactionId))
        }
    )

}

@OptIn(ExperimentalPermissionsApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(
    uiState: HomeUiState,
    onAnnouncements: () -> Unit = {},
    onNewChannel: () -> Unit = {},
    onChannels: () -> Unit = {},
    onAppFeature: () -> Unit = {},
    onEditTransaction: (Long) -> Unit = {},
    onDeleteTransaction: (Long) -> Unit = {}
) {

    val notificationPermission =
        rememberPermissionState(permission = Manifest.permission.POST_NOTIFICATIONS)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationPermission.status.isGranted)
        RequestNotificationPermission(notificationPermission = notificationPermission)

    var showChannelsBottomSheet by remember { mutableStateOf(false) }
    if (showChannelsBottomSheet)
        ChannelListedBottomSheet(
            items = uiState.channels,
            itemTitle = { it.channelName },
            itemSubTitle = { it.channelBalance },
            itemIcon = { it.icon.iconResId },
            itemKey = { it.id },
            onDismissRequest = { showChannelsBottomSheet = false },
            onAddNewItem = onNewChannel,
            onChannelsEdit = onChannels,
            onSelectItem = {
                // change selected channel and update home screen
            }
        )

    val windowAdaptiveInfo = currentWindowAdaptiveInfoV2()
    val isCompact =
        !windowAdaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(widthDpBreakpoint = 600)

    val scrollState = rememberScrollState()

    if (isCompact) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(state = scrollState),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            HomePageHeader(
                isBadgeAvailable = uiState.isAnnouncementRedBadgeEnabled,
                onNavigationClick = onAnnouncements
            )

            AccountSelectorRow(
                uiState = uiState,
                onShowChannels = { showChannelsBottomSheet = true }
            )

            Spacer(modifier = Modifier.height(height = 16.dp))

            GaugeChartCard(uiState = uiState)

            GaugeSummaryCard(uiState = uiState)

            Spacer(modifier = Modifier.height(height = 16.dp))

            AppFeaturesRow(onFeatureClick = onAppFeature)

            Spacer(modifier = Modifier.height(height = 16.dp))

            PieChartSection(uiState = uiState)

            Spacer(modifier = Modifier.height(height = 16.dp))

            LastTransactionsSection(
                lastTransactions = uiState.lastTransactions,
                onEditTransaction = onEditTransaction,
                onDeleteTransaction = onDeleteTransaction
            )

        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(state = scrollState),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            HomePageHeader(
                isBadgeAvailable = false,
                onNavigationClick = onAnnouncements
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {

                // Left Column: Account selector & gauge chart dashboard
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {

                    AccountSelectorRow(
                        uiState = uiState,
                        onShowChannels = { showChannelsBottomSheet = true }
                    )

                    Spacer(modifier = Modifier.height(height = 16.dp))

                    GaugeChartCard(uiState = uiState)

                    GaugeSummaryCard(uiState = uiState)

                    Spacer(modifier = Modifier.height(height = 16.dp))

                    AppFeaturesRow(onFeatureClick = onAppFeature)

                    Spacer(modifier = Modifier.height(height = 16.dp))

                }

                // Right Column: App features, pie chart, and last transactions
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {

                    PieChartSection(uiState = uiState)

                    Spacer(modifier = Modifier.height(height = 16.dp))

                    LastTransactionsSection(
                        lastTransactions = uiState.lastTransactions,
                        onEditTransaction = onEditTransaction,
                        onDeleteTransaction = onDeleteTransaction
                    )

                }

            }

        }
    }

}

@Composable
private fun AccountSelectorRow(
    uiState: HomeUiState,
    onShowChannels: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {

        AppOutlinedButton(
            modifier = Modifier.width(width = 135.dp),
            onClick = onShowChannels,
            text = stringResource(id = R.string.all_accounts),
            startIcon = {
                Icon(
                    painter = painterResource(id = R.drawable.short_arrow_down),
                    contentDescription = null,
                    tint = Primary
                )
            }
        )

        Text(
            text = "${stringResource(id = R.string.bookkeeping)} ${uiState.persianMonthName} ${
                stringResource(
                    id = R.string.month
                )
            }",
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp),
            overflow = TextOverflow.Ellipsis
        )

    }
}

@Composable
private fun GaugeChartCard(uiState: HomeUiState) {

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(topStartPercent = 6, topEndPercent = 6),
        border = BorderStroke(width = 1.4.dp, color = NeutralGray),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
    ) {

        GaugeChart(
            modifier = Modifier
                .size(size = 230.dp)
                .align(alignment = Alignment.CenterHorizontally)
                .padding(top = 12.dp),
            progress = uiState.gaugeChartProgress,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                textDirection = TextDirection.Ltr
            ),
            data = GaugeChartData(
                totalIncome = uiState.monthTotalIncome.ifEmpty { "0" },
                remainedBalance = uiState.remainedBalance.ifEmpty { "0" },
                bottomMessage = when (uiState.gaugeChartState) {
                    GaugeChartState.EMPTY -> stringResource(id = R.string.empty_balance_state)
                    GaugeChartState.GREEN -> stringResource(id = R.string.good_balance_state)
                    GaugeChartState.RED -> stringResource(id = R.string.bad_balance_state)
                },
                iconResId = when (uiState.gaugeChartState) {
                    GaugeChartState.EMPTY, GaugeChartState.RED -> R.drawable.warnign_red_2
                    GaugeChartState.GREEN -> R.drawable.green_tick
                }
            )
        )

    }

}

@Composable
private fun GaugeSummaryCard(uiState: HomeUiState) {

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(bottomStartPercent = 8, bottomEndPercent = 8),
        border = BorderStroke(width = 1.4.dp, color = NeutralGray),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Column(
                modifier = Modifier.weight(weight = 1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Top
            ) {

                Row(verticalAlignment = Alignment.CenterVertically) {

                    Text(
                        text = stringResource(id = R.string.outcome2),
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp)
                    )

                    Spacer(modifier = Modifier.padding(horizontal = 3.dp))

                    Icon(
                        modifier = Modifier.size(size = 24.dp),
                        painter = painterResource(id = R.drawable.card_send),
                        contentDescription = null,
                        tint = Color.Unspecified
                    )

                }

                Spacer(modifier = Modifier.padding(vertical = 4.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {

                    Text(
                        text = stringResource(id = R.string.toman),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            color = Gray8,
                            fontSize = 16.sp
                        )
                    )

                    Spacer(modifier = Modifier.padding(horizontal = 3.dp))

                    Text(
                        text = uiState.monthTotalExpenses.ifEmpty { "0" },
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp)
                    )

                }

            }

            VerticalDivider(
                modifier = Modifier.height(32.dp),
                thickness = 1.dp,
                color = NeutralGray
            )

            Column(
                modifier = Modifier.weight(weight = 1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Top
            ) {

                Row(verticalAlignment = Alignment.CenterVertically) {

                    Text(
                        text = stringResource(id = R.string.income2),
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp)
                    )

                    Spacer(modifier = Modifier.padding(horizontal = 3.dp))

                    Icon(
                        modifier = Modifier.size(size = 24.dp),
                        painter = painterResource(id = R.drawable.card_receive),
                        contentDescription = null,
                        tint = Color.Unspecified
                    )

                }

                Spacer(modifier = Modifier.padding(vertical = 4.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {

                    Text(
                        text = stringResource(id = R.string.toman),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            color = Gray8,
                            fontSize = 16.sp
                        )
                    )

                    Spacer(modifier = Modifier.padding(horizontal = 3.dp))

                    Text(
                        text = uiState.monthTotalIncome.ifEmpty { "0" },
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp)
                    )

                }

            }

        }

    }

}

@Composable
private fun AppFeaturesRow(
    modifier: Modifier = Modifier,
    onFeatureClick: () -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        AppFeatures.appFeatures.forEachIndexed { index, item ->
            AppFeatureBotton(
                modifier = Modifier
                    .weight(weight = 1f)
                    .align(Alignment.CenterVertically)
                    .padding(
                        start = when (index) {
                            1, 2 -> 4.dp
                            else -> 0.dp
                        }
                    )
                    .height(height = 140.dp),
                iconResId = item.iconResId,
                title = stringResource(id = item.title),
                subtitle = stringResource(id = item.subTitle),
                onClick = onFeatureClick
            )
        }

    }
}

@Composable
private fun PieChartSection(uiState: HomeUiState) {

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Text(
                modifier = Modifier.fillMaxWidth(),
                text = "${stringResource(id = R.string.last_actions)} ${uiState.persianMonthName} ${
                    stringResource(
                        id = R.string.month
                    )
                }",
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 18.sp,
                    textAlign = TextAlign.Right
                ),
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(height = 8.dp))

            if (!uiState.hasOutcomeTransaction)
                Image(
                    modifier = Modifier
                        .size(width = 154.dp, height = 184.dp)
                        .padding(top = 24.dp, bottom = 40.dp),
                    painter = painterResource(id = R.drawable.empty_transaction),
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds
                )
            else
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(percent = 8),
                    border = BorderStroke(width = 1.5.dp, color = NeutralGray),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {

                    val data = remember(key1 = uiState.expensesByCategories) {
                        val colorsList =
                            AndroidUtils.generateDistinctColors(uiState.expensesByCategories.size)
                        uiState.expensesByCategories.fastMapIndexed { index, category ->
                            PieChartData(
                                category.categoryTitle,
                                category.totalAmount,
                                colorsList[index]
                            )
                        }
                    }

                    AppPieChart(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(all = 8.dp),
                        segments = data
                    )

                }

        }

    }

}

@Composable
private fun LastTransactionsSection(
    lastTransactions: List<TransactionUiModel>,
    onEditTransaction: (Long) -> Unit = {},
    onDeleteTransaction: (Long) -> Unit = {}
) {

    val state = remember { LastTransactionsSectionState() }

    var showTransactionDeleteDialog by remember { mutableStateOf(false) }
    var transactionIdToDelete by remember { mutableLongStateOf(-1) }

    val formattedDates = remember(lastTransactions) {
        lastTransactions.map { transaction ->
            PersianDateFormatter.format(
                transaction.year,
                transaction.month,
                transaction.dayOfWeekName,
                transaction.day,
                transaction.time
            )
        }
    }

    if (state.isDetailsSheetVisible && state.selectedIndex > -1) {
        val transaction = lastTransactions[state.selectedIndex]
        val dateAndTime = formattedDates[state.selectedIndex]

        val categoryLabel = stringResource(id = R.string.category_title)
        val priceLabel = stringResource(id = R.string.price_title)
        val depositFromLabel = stringResource(id = R.string.deposit_from)
        val dateTimeLabel = stringResource(id = R.string.date_and_time)

        val sheetItems = remember(
            transaction,
            dateAndTime,
            categoryLabel,
            priceLabel,
            depositFromLabel,
            dateTimeLabel
        ) {
            listOf(
                categoryLabel to transaction.category?.title.orEmpty(),
                priceLabel to transaction.amount,
                depositFromLabel to transaction.channel?.channelName.orEmpty(),
                dateTimeLabel to dateAndTime
            )
        }

        TransactionDetailsBottomSheet(
            items = sheetItems,
            onDismissRequest = state::dismiss,
            onDelete = {
                transactionIdToDelete = transaction.id
                showTransactionDeleteDialog = true
            },
            onEdit = {
                state.dismiss()
                onEditTransaction(transaction.id)
            }
        )
    }

    if (showTransactionDeleteDialog) {
        AppDialog(
            title = stringResource(id = R.string.delete_transaction),
            message = stringResource(id = R.string.delete_transaction_description),
            confirmButtonText = stringResource(id = R.string.delete),
            cancelButtonText = stringResource(id = R.string.cancel),
            onConfirmClicked = {
                if (transactionIdToDelete > -1)
                    onDeleteTransaction(transactionIdToDelete)
                showTransactionDeleteDialog = false
                state.dismiss()
            },
            onCancelClicked = { showTransactionDeleteDialog = false },
            onDismissRequest = { showTransactionDeleteDialog = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        lastTransactions.forEachIndexed { index, transaction ->
            key(transaction.id) {
                val onItemClick = remember(state, index) {
                    { state.openDialog(index) }
                }
                TransactionItem(
                    title = transaction.category?.title.orEmpty(),
                    transactionAmount = transaction.amount,
                    subTitle = formattedDates[index],
                    iconResId = transaction.category?.icon?.iconResId
                        ?: R.drawable.category_ic_others,
                    clickable = true,
                    onClick = onItemClick
                )
            }
        }

    }

}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun HomeDestinationPreview() {

    HomeScreen(uiState = HomeUiState())

}
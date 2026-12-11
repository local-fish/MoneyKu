package com.example.moneyku.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.moneyku.data.model.AppNotification
import com.example.moneyku.data.model.NotificationKind
import com.example.moneyku.ui.components.ErrorCard
import com.example.moneyku.ui.components.LoadingRow
import com.example.moneyku.ui.components.appViewModel
import com.example.moneyku.ui.theme.dm
import com.example.moneyku.ui.viewmodel.NotificationsViewModel
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val NotifTimeFormat = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)
private val NotifDateFormat = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH)

private data class NotifStyle(val icon: ImageVector, val background: Color, val tint: Color)

private fun notifStyle(kind: NotificationKind): NotifStyle = when (kind) {
    NotificationKind.TRANSACTION -> NotifStyle(Icons.Outlined.Payments, Color(0xFFDCFCE7).dm(), Color(0xFF10B981).dm())
    NotificationKind.SPLIT_BILL -> NotifStyle(Icons.Outlined.Groups, Color(0xFFFEF3C7).dm(), Color(0xFFB45309).dm())
    NotificationKind.SPLIT_PAYMENT -> NotifStyle(Icons.Outlined.CheckCircle, Color(0xFFDCFCE7).dm(), Color(0xFF10B981).dm())
    NotificationKind.LOW_BALANCE -> NotifStyle(Icons.Outlined.WarningAmber, Color(0xFFFEE2E2).dm(), Color(0xFFDC2626).dm())
    NotificationKind.OTHER -> NotifStyle(Icons.Outlined.NotificationsNone, Color(0xFFE2E8F0).dm(), Color(0xFF475569).dm())
}

private fun notifSection(dateTime: LocalDateTime): String {
    val date = dateTime.toLocalDate()
    val today = LocalDate.now()
    return when (date) {
        today -> "TODAY"
        today.minusDays(1) -> "YESTERDAY"
        else -> "EARLIER"
    }
}

private fun notifTimeLabel(dateTime: LocalDateTime): String {
    val minutes = Duration.between(dateTime, LocalDateTime.now()).toMinutes()
    val date = dateTime.toLocalDate()
    return when {
        minutes < 1 -> "Just now"
        minutes < 60 -> "$minutes mins ago"
        date == LocalDate.now() -> "Today, " + dateTime.format(NotifTimeFormat)
        date == LocalDate.now().minusDays(1) -> "Yesterday, " + dateTime.format(NotifTimeFormat)
        else -> dateTime.format(NotifDateFormat)
    }
}

@Composable
fun NotificationsScreen(
    onBackClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val viewModel = appViewModel(key = "notifications") { NotificationsViewModel(it.notificationRepository) }
    val uiState by viewModel.state.collectAsState()

    LaunchedEffect(Unit) { viewModel.refresh() }

    val sections = uiState.items.groupBy { notifSection(it.createdAt) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "Notifications",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f)
                )
                if (uiState.unreadCount > 0) {
                    TextButton(onClick = { viewModel.markAllRead() }) {
                        Text("Read all", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        uiState.error?.let { message ->
            item { ErrorCard(message = message, onRetry = { viewModel.refresh() }) }
        }

        if (uiState.items.isEmpty()) {
            item {
                if (uiState.isLoading) {
                    LoadingRow()
                } else if (uiState.error == null) {
                    Text(
                        text = "No notifications yet",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp)
                    )
                }
            }
        }

        listOf("TODAY", "YESTERDAY", "EARLIER").forEach { section ->
            val sectionItems = sections[section].orEmpty()
            if (sectionItems.isNotEmpty()) {
                item(key = "header_$section") {
                    Text(
                        section,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(sectionItems, key = { it.id }) { notification ->
                    NotificationCard(
                        notification = notification,
                        onClick = { viewModel.markRead(notification.id) },
                        onDelete = { viewModel.delete(notification.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationCard(
    notification: AppNotification,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val style = notifStyle(notification.kind)
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (notification.isRead) MaterialTheme.colorScheme.surface else Color(0xFFF0FDF4).dm()
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 14.dp, bottom = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(style.background),
                contentAlignment = Alignment.Center
            ) {
                Icon(style.icon, contentDescription = null, tint = style.tint)
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(notification.title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                Text(notification.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    notifTimeLabel(notification.createdAt),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = if (notification.isRead) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
                )
            }

            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Outlined.Close,
                    contentDescription = "Delete notification",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

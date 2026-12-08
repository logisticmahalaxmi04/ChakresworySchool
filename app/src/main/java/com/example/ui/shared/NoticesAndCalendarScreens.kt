package com.example.ui.shared

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppNotification
import com.example.data.model.CalendarEvent
import com.example.data.model.Notice
import com.example.localization.AppLanguage
import com.example.localization.AppStrings
import com.example.ui.components.DemoBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader

@Composable
fun NoticesAndCalendarView(
    language: AppLanguage,
    notices: List<Notice>,
    calendarEvents: List<CalendarEvent>,
    modifier: Modifier = Modifier
) {
    val strings = AppStrings.get(language)
    var showCalendar by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !showCalendar,
                    onClick = { showCalendar = false },
                    label = { Text(strings.schoolNotices) },
                    leadingIcon = { Icon(Icons.Default.Campaign, contentDescription = null) }
                )
                FilterChip(
                    selected = showCalendar,
                    onClick = { showCalendar = true },
                    label = { Text(strings.academicCalendar) },
                    leadingIcon = { Icon(Icons.Default.CalendarMonth, contentDescription = null) }
                )
            }
        }

        if (!showCalendar) {
            item { SectionHeader(title = strings.schoolNotices) }
            if (notices.isEmpty()) {
                item { EmptyStateCard(Icons.Default.Campaign, strings.noData) }
            } else {
                items(notices, key = { it.id }) { notice ->
                    NoticeCard(notice = notice)
                }
            }
        } else {
            item { SectionHeader(title = strings.academicCalendar) }
            if (calendarEvents.isEmpty()) {
                item { EmptyStateCard(Icons.Default.CalendarMonth, strings.noData) }
            } else {
                items(calendarEvents, key = { it.id }) { event ->
                    CalendarEventCard(event = event)
                }
            }
        }
    }
}

@Composable
fun NoticeCard(notice: Notice) {
    val isUrgent = notice.priority == "URGENT"
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isUrgent) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (isUrgent) {
                        Icon(Icons.Default.PriorityHigh, contentDescription = "Urgent", tint = MaterialTheme.colorScheme.error)
                    }
                    Text(notice.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                DemoBadge(notice.demo)
            }
            Text(notice.body, style = MaterialTheme.typography.bodyMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${notice.targetAudience} • ${notice.authorName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun CalendarEventCard(event: CalendarEvent) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.small
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(event.dateBs, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text(event.dateAd, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(event.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    DemoBadge(event.demo)
                }
                Text(event.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                AssistChip(onClick = {}, label = { Text(event.category) })
            }
        }
    }
}

@Composable
fun NotificationsScreen(
    language: AppLanguage,
    currentUid: String,
    notifications: List<AppNotification>,
    onMarkRead: (AppNotification) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = AppStrings.get(language)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(title = strings.notificationsTitle)
        }
        if (notifications.isEmpty()) {
            item { EmptyStateCard(Icons.Default.NotificationsNone, strings.noData) }
        } else {
            items(notifications, key = { it.id }) { notif ->
                val isRead = currentUid in notif.readByUids
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (isRead) MaterialTheme.colorScheme.surface
                        else MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(notif.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            DemoBadge(notif.demo)
                        }
                        Text(notif.message, style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(notif.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            if (!isRead) {
                                TextButton(onClick = { onMarkRead(notif) }) {
                                    Icon(Icons.Default.MarkEmailRead, contentDescription = null)
                                    Text(if (language == AppLanguage.NE) "पढियो" else "Mark Read")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

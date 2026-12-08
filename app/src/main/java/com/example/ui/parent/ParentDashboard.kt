package com.example.ui.parent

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Grading
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppUser
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.CalendarEvent
import com.example.data.model.ExamResult
import com.example.data.model.Homework
import com.example.data.model.LeaveRequest
import com.example.data.model.Notice
import com.example.data.model.SchoolSettings
import com.example.data.model.Student
import com.example.data.model.TeacherFeedback
import com.example.localization.AppLanguage
import com.example.localization.AppStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatSummaryCard
import com.example.ui.shared.NoticesAndCalendarView
import com.example.ui.student.AttendanceRecordCard
import com.example.ui.student.ExamResultCard
import com.example.ui.student.HomeworkCard
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess

@Composable
fun ParentDashboard(
    language: AppLanguage,
    user: AppUser,
    settings: SchoolSettings,
    linkedChildren: List<Student>,
    attendance: List<AttendanceRecord>,
    results: List<ExamResult>,
    homework: List<Homework>,
    feedbackList: List<TeacherFeedback>,
    leaveRequests: List<LeaveRequest>,
    notices: List<Notice>,
    calendarEvents: List<CalendarEvent>,
    onSubmitLeaveRequest: (Student, String, String, String, String) -> Unit,
    onSendParentInquiry: (Student, String, String, String) -> Unit
) {
    val strings = AppStrings.get(language)
    val isNepali = language == AppLanguage.NE
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedChildId by remember(linkedChildren) {
        mutableStateOf(linkedChildren.firstOrNull()?.id.orEmpty())
    }
    val activeChild = linkedChildren.firstOrNull { it.id == selectedChildId } ?: linkedChildren.firstOrNull()

    val childAttendance = remember(attendance, activeChild) {
        if (activeChild == null) emptyList() else attendance.filter { it.studentId == activeChild.id }
    }
    val childResults = remember(results, activeChild) {
        if (activeChild == null) emptyList() else results.filter { it.studentId == activeChild.id }
    }
    val childHomework = remember(homework, activeChild) {
        if (activeChild == null) emptyList() else homework.filter { it.classId == activeChild.classId }
    }
    val childFeedback = remember(feedbackList, activeChild) {
        if (activeChild == null) emptyList() else feedbackList.filter { it.studentId == activeChild.id }
    }
    val ptmEvents = remember(calendarEvents) {
        calendarEvents.filter { it.category == "PTM" }
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Home, contentDescription = strings.tabHome) },
                    label = { Text(strings.tabHome) },
                    modifier = Modifier.testTag("parent_nav_home")
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.School, contentDescription = strings.tabAcademics) },
                    label = { Text(strings.tabAcademics) },
                    modifier = Modifier.testTag("parent_nav_academics")
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.EventAvailable, contentDescription = strings.leaveRequests) },
                    label = { Text(strings.leaveRequests) },
                    modifier = Modifier.testTag("parent_nav_requests")
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.Campaign, contentDescription = strings.tabNotices) },
                    label = { Text(strings.tabNotices) },
                    modifier = Modifier.testTag("parent_nav_notices")
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Multi-child verified selector
            if (linkedChildren.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(linkedChildren, key = { it.id }) { child ->
                        FilterChip(
                            selected = activeChild?.id == child.id,
                            onClick = { selectedChildId = child.id },
                            label = { Text("${child.displayName(isNepali)} (${child.className})") },
                            leadingIcon = { Icon(Icons.Default.ChildCare, contentDescription = null) }
                        )
                    }
                }
            }

            when (selectedTab) {
                0 -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item { SectionHeader(title = strings.myChildren) }
                    if (activeChild == null) {
                        item {
                            EmptyStateCard(
                                Icons.Default.ChildCare,
                                if (isNepali) "तपाईंको खातामा कुनै प्रमाणित विद्यार्थी लिङ्क गरिएको छैन। कृपया विद्यालय प्रशासनसँग सम्पर्क गर्नुहोस्।"
                                else "No verified children are linked to your parent account yet. Please contact the school administration."
                            )
                        }
                    } else {
                        val presentCount = childAttendance.count { it.resolvedStatus() == AttendanceStatus.PRESENT }
                        val pct = if (childAttendance.isEmpty()) 0 else (presentCount * 100 / childAttendance.size)
                        val avgGp = if (childResults.isEmpty()) 0.0 else childResults.map { it.gradePoint }.average()

                        item {
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(activeChild.displayName(isNepali), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    Text("${activeChild.className} • Roll ${activeChild.rollNumber} • ${activeChild.admissionNo}")
                                }
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                StatSummaryCard(strings.childAttendance, "$pct%", Icons.Default.FactCheck, modifier = Modifier.weight(1f))
                                StatSummaryCard(strings.academicProgress, String.format("%.2f GPA", avgGp), Icons.Default.Grading, modifier = Modifier.weight(1f))
                            }
                        }
                        item { SectionHeader(title = strings.ptmInfo) }
                        if (ptmEvents.isEmpty()) {
                            item { EmptyStateCard(Icons.Default.EventAvailable, strings.noData) }
                        } else {
                            items(ptmEvents, key = { it.id }) { ptm ->
                                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text("${ptm.title} (${ptm.dateBs})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(ptm.description, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                        item { SectionHeader(title = strings.contactSchool) }
                        item {
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Default.ContactPhone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column {
                                        Text(settings.schoolNameNe, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("Phone: ${settings.phone.ifBlank { "Not configured" }} • Email: ${settings.email.ifBlank { "Not configured" }}", style = MaterialTheme.typography.bodySmall)
                                        if (settings.address.isNotBlank()) Text(settings.address, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item { SectionHeader(title = strings.childAttendance) }
                    if (childAttendance.isEmpty()) item { EmptyStateCard(Icons.Default.FactCheck, strings.noData) }
                    else items(childAttendance, key = { it.id }) { AttendanceRecordCard(it, isNepali) }

                    item { SectionHeader(title = strings.examResults) }
                    if (childResults.isEmpty()) item { EmptyStateCard(Icons.Default.Grading, strings.noData) }
                    else items(childResults, key = { it.id }) { ExamResultCard(it) }

                    item { SectionHeader(title = strings.homeworkInfo) }
                    if (childHomework.isEmpty()) item { EmptyStateCard(Icons.AutoMirrored.Filled.Assignment, strings.noData) }
                    else items(childHomework, key = { it.id }) { HomeworkCard(it) }

                    item { SectionHeader(title = strings.teacherFeedback) }
                    if (childFeedback.isEmpty()) item { EmptyStateCard(Icons.Default.School, strings.noData) }
                    else items(childFeedback, key = { it.id }) { fb ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${fb.category} • ${fb.teacherName}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Text(fb.message, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }

                2 -> ParentRequestsAndContactTab(
                    language = language,
                    user = user,
                    activeChild = activeChild,
                    leaveRequests = leaveRequests,
                    onSubmitLeaveRequest = onSubmitLeaveRequest,
                    onSendParentInquiry = onSendParentInquiry
                )

                3 -> NoticesAndCalendarView(language = language, notices = notices, calendarEvents = calendarEvents)
            }
        }
    }
}

@Composable
private fun ParentRequestsAndContactTab(
    language: AppLanguage,
    user: AppUser,
    activeChild: Student?,
    leaveRequests: List<LeaveRequest>,
    onSubmitLeaveRequest: (Student, String, String, String, String) -> Unit,
    onSendParentInquiry: (Student, String, String, String) -> Unit
) {
    val strings = AppStrings.get(language)
    val isNepali = language == AppLanguage.NE
    var fromDate by remember { mutableStateOf("") }
    var toDate by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var inquiryText by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (activeChild == null) {
            item { EmptyStateCard(Icons.Default.ChildCare, strings.noData) }
            return@LazyColumn
        }
        item { SectionHeader(title = strings.leaveRequests) }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = fromDate,
                        onValueChange = { fromDate = it },
                        label = { Text(if (isNepali) "देखि मिति (उदा. 2083-08-25)" else "From Date (e.g. 2083-08-25)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = toDate,
                        onValueChange = { toDate = it },
                        label = { Text(if (isNepali) "सम्म मिति" else "To Date") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text(if (isNepali) "बिदाको कारण" else "Reason for Leave") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    Button(
                        onClick = {
                            onSubmitLeaveRequest(activeChild, user.displayName, fromDate, toDate, reason)
                            fromDate = ""
                            toDate = ""
                            reason = ""
                        },
                        enabled = fromDate.isNotBlank() && reason.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().testTag("submit_leave_request_button")
                    ) {
                        Text(strings.submit)
                    }
                }
            }
        }
        items(leaveRequests.filter { it.studentId == activeChild.id }, key = { it.id }) { req ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${req.fromDate} → ${req.toDate}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Surface(
                            color = if (req.status == "APPROVED") EmeraldSoft else MaterialTheme.colorScheme.secondaryContainer,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                req.status,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (req.status == "APPROVED") EmeraldSuccess else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(req.reason, style = MaterialTheme.typography.bodySmall)
                    if (req.reviewNote.isNotBlank()) {
                        Text("Note: ${req.reviewNote}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        item { SectionHeader(title = strings.contactSchool) }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = inquiryText,
                        onValueChange = { inquiryText = it },
                        label = { Text(if (isNepali) "शिक्षक / विद्यालयलाई सन्देश" else "Message to Class Teacher / School") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    Button(
                        onClick = {
                            onSendParentInquiry(activeChild, user.displayName, "PARENT_INQUIRY", inquiryText)
                            inquiryText = ""
                        },
                        enabled = inquiryText.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().testTag("send_parent_inquiry_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
                        Spacer(Modifier.height(4.dp))
                        Text(strings.submit)
                    }
                }
            }
        }
    }
}

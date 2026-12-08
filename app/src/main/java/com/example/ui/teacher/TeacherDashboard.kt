package com.example.ui.teacher

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppUser
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.CalendarEvent
import com.example.data.model.ExamResult
import com.example.data.model.Examination
import com.example.data.model.Homework
import com.example.data.model.LeaveRequest
import com.example.data.model.Notice
import com.example.data.model.QuizQuestion
import com.example.data.model.ResourceType
import com.example.data.model.SchoolClass
import com.example.data.model.SchoolSettings
import com.example.data.model.Student
import com.example.data.model.Subject
import com.example.data.model.TeacherFeedback
import com.example.data.model.TimetableEntry
import com.example.localization.AppLanguage
import com.example.localization.AppStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatSummaryCard
import com.example.ui.shared.NoticesAndCalendarView
import com.example.ui.student.HomeworkCard

@Composable
fun TeacherDashboard(
    language: AppLanguage,
    user: AppUser,
    settings: SchoolSettings,
    classes: List<SchoolClass>,
    subjects: List<Subject>,
    students: List<Student>,
    attendanceRecords: List<AttendanceRecord>,
    homeworkList: List<Homework>,
    timetable: List<TimetableEntry>,
    examinations: List<Examination>,
    results: List<ExamResult>,
    leaveRequests: List<LeaveRequest>,
    feedbackList: List<TeacherFeedback>,
    notices: List<Notice>,
    calendarEvents: List<CalendarEvent>,
    onConfirmAttendance: (SchoolClass, String, List<Pair<Student, AttendanceStatus>>) -> Unit,
    onSaveHomework: (SchoolClass, String, String, String, String, String) -> Unit,
    onSaveStudyMaterial: (String, String, Long, String, String, String, String, String, String, String) -> Unit,
    onSaveQuiz: (String, Long, String, String, Long, List<QuizQuestion>) -> Unit,
    onSaveExamResult: (Examination, Student, Subject, Double, String, String, SchoolSettings, Boolean) -> Unit,
    onReviewLeave: (String, String, String) -> Unit,
    onSendFeedback: (Student, String, String, String) -> Unit,
    onPublishNotice: (String, String, String, String, String) -> Unit
) {
    val strings = AppStrings.get(language)
    val isNepali = language == AppLanguage.NE
    var selectedTab by remember { mutableIntStateOf(0) }

    val assignedClasses = remember(classes, user) {
        if (user.assignedClassIds.isEmpty()) classes.filter { it.classTeacherUid == user.userId }
        else classes.filter { it.id in user.assignedClassIds }
    }
    val assignedSubjects = remember(subjects, user) {
        subjects.filter { it.teacherUid == user.userId || it.classId in user.assignedClassIds }
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Home, contentDescription = strings.tabHome) },
                    label = { Text(strings.tabHome) },
                    modifier = Modifier.testTag("teacher_nav_home")
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.FactCheck, contentDescription = strings.tabAttendance) },
                    label = { Text(strings.tabAttendance) },
                    modifier = Modifier.testTag("teacher_nav_attendance")
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.School, contentDescription = strings.tabAcademics) },
                    label = { Text(strings.tabAcademics) },
                    modifier = Modifier.testTag("teacher_nav_academics")
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.Forum, contentDescription = strings.parentComm) },
                    label = { Text(strings.parentComm) },
                    modifier = Modifier.testTag("teacher_nav_comm")
                )
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (selectedTab) {
                0 -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            StatSummaryCard(strings.myClasses, assignedClasses.size.toString(), Icons.Default.Class, modifier = Modifier.weight(1f))
                            StatSummaryCard(strings.studentLists, students.size.toString(), Icons.Default.People, modifier = Modifier.weight(1f))
                        }
                    }
                    item { SectionHeader(title = strings.myClasses) }
                    if (assignedClasses.isEmpty()) item { EmptyStateCard(Icons.Default.Class, strings.noData) }
                    else items(assignedClasses, key = { it.id }) { sc ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(sc.displayName(isNepali), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Academic Year: ${sc.academicYear}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    item { SectionHeader(title = strings.mySubjects) }
                    if (assignedSubjects.isEmpty()) item { EmptyStateCard(Icons.Default.School, strings.noData) }
                    else items(assignedSubjects, key = { it.id }) { sub ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(sub.displayName(isNepali), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Full: ${sub.fullMarks} • Pass: ${sub.passMarks}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    item { SectionHeader(title = strings.studentLists) }
                    items(students, key = { it.id }) { stu ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("Roll ${stu.rollNumber} • ${stu.displayName(isNepali)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${stu.className} • Guardian: ${stu.guardianName}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    item { SectionHeader(title = strings.dailyTimetable) }
                    items(timetable.filter { it.teacherUid == user.userId || it.classId in user.assignedClassIds }, key = { it.id }) { tt ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Text("${tt.dayOfWeek} P${tt.periodNumber} (${tt.timeRange}) • ${tt.className} • ${tt.subjectName}", modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                1 -> DigitalAttendanceScreen(
                    language = language,
                    user = user,
                    assignedClasses = assignedClasses,
                    students = students,
                    attendanceRecords = attendanceRecords,
                    onConfirmAttendance = onConfirmAttendance
                )

                2 -> TeacherAcademicsTab(
                    language = language,
                    user = user,
                    settings = settings,
                    assignedClasses = assignedClasses,
                    subjects = assignedSubjects,
                    examinations = examinations,
                    students = students,
                    homeworkList = homeworkList,
                    results = results,
                    onSaveHomework = onSaveHomework,
                    onSaveStudyMaterial = onSaveStudyMaterial,
                    onSaveQuiz = onSaveQuiz,
                    onSaveExamResult = onSaveExamResult
                )

                3 -> TeacherCommTab(
                    language = language,
                    user = user,
                    students = students,
                    leaveRequests = leaveRequests,
                    feedbackList = feedbackList,
                    notices = notices,
                    calendarEvents = calendarEvents,
                    onReviewLeave = onReviewLeave,
                    onSendFeedback = onSendFeedback,
                    onPublishNotice = onPublishNotice
                )
            }
        }
    }
}

@Composable
private fun TeacherAcademicsTab(
    language: AppLanguage,
    user: AppUser,
    settings: SchoolSettings,
    assignedClasses: List<SchoolClass>,
    subjects: List<Subject>,
    examinations: List<Examination>,
    students: List<Student>,
    homeworkList: List<Homework>,
    results: List<ExamResult>,
    onSaveHomework: (SchoolClass, String, String, String, String, String) -> Unit,
    onSaveStudyMaterial: (String, String, Long, String, String, String, String, String, String, String) -> Unit,
    onSaveQuiz: (String, Long, String, String, Long, List<QuizQuestion>) -> Unit,
    onSaveExamResult: (Examination, Student, Subject, Double, String, String, SchoolSettings, Boolean) -> Unit
) {
    val strings = AppStrings.get(language)
    val isNepali = language == AppLanguage.NE
    var selectedClass by remember(assignedClasses) { mutableStateOf(assignedClasses.firstOrNull()) }
    var hwSubject by remember { mutableStateOf("") }
    var hwTitle by remember { mutableStateOf("") }
    var hwDesc by remember { mutableStateOf("") }
    var hwDue by remember { mutableStateOf("") }

    var matTitle by remember { mutableStateOf("") }
    var matSubject by remember { mutableStateOf("") }
    var matChapter by remember { mutableStateOf("") }
    var matBody by remember { mutableStateOf("") }
    var matUrl by remember { mutableStateOf("") }
    var matType by remember { mutableStateOf(ResourceType.NOTE) }

    var quizTitle by remember { mutableStateOf("") }
    var quizSubject by remember { mutableStateOf("") }
    var quizPrompt by remember { mutableStateOf("") }
    var quizOptA by remember { mutableStateOf("") }
    var quizOptB by remember { mutableStateOf("") }
    var quizOptC by remember { mutableStateOf("") }
    var quizCorrectIdx by remember { mutableIntStateOf(0) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = strings.homeworkMgmt)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(assignedClasses, key = { it.id }) { sc ->
                            FilterChip(selected = selectedClass?.id == sc.id, onClick = { selectedClass = sc }, label = { Text(sc.displayName(isNepali)) })
                        }
                    }
                    OutlinedTextField(value = hwSubject, onValueChange = { hwSubject = it }, label = { Text("Subject") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = hwTitle, onValueChange = { hwTitle = it }, label = { Text("Homework Title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = hwDesc, onValueChange = { hwDesc = it }, label = { Text("Instructions") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                    OutlinedTextField(value = hwDue, onValueChange = { hwDue = it }, label = { Text("Due Date (e.g. 2083-08-30)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Button(
                        onClick = {
                            val sc = selectedClass ?: return@Button
                            onSaveHomework(sc, hwSubject, hwTitle, hwDesc, hwDue, user.displayName)
                            hwTitle = ""; hwDesc = ""; hwDue = ""
                        },
                        enabled = selectedClass != null && hwTitle.isNotBlank() && hwDesc.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(strings.save) }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = strings.uploadMaterial)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ResourceType.entries) { rt ->
                            FilterChip(selected = matType == rt, onClick = { matType = rt }, label = { Text(if (isNepali) rt.labelNe else rt.labelEn) })
                        }
                    }
                    OutlinedTextField(value = matTitle, onValueChange = { matTitle = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = matSubject, onValueChange = { matSubject = it }, label = { Text("Subject") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = matChapter, onValueChange = { matChapter = it }, label = { Text("Chapter") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = matBody, onValueChange = { matBody = it }, label = { Text("Offline Reading Notes / Summary") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                    OutlinedTextField(value = matUrl, onValueChange = { matUrl = it }, label = { Text("PDF / Video URL (Optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Button(
                        onClick = {
                            onSaveStudyMaterial(
                                matTitle, matTitle, selectedClass?.gradeLevel ?: 0L, matSubject, matChapter,
                                matType.name, matBody, matUrl, "10 KB", user.displayName
                            )
                            matTitle = ""; matBody = ""; matUrl = ""
                        },
                        enabled = matTitle.isNotBlank() && matBody.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(strings.save) }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = strings.practiceQuiz)
                    OutlinedTextField(value = quizTitle, onValueChange = { quizTitle = it }, label = { Text("Quiz Title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = quizSubject, onValueChange = { quizSubject = it }, label = { Text("Subject") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = quizPrompt, onValueChange = { quizPrompt = it }, label = { Text("Question Prompt") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = quizOptA, onValueChange = { quizOptA = it }, label = { Text("Option A") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = quizOptB, onValueChange = { quizOptB = it }, label = { Text("Option B") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = quizOptC, onValueChange = { quizOptC = it }, label = { Text("Option C") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0 to "A", 1 to "B", 2 to "C").forEach { (idx, lbl) ->
                            FilterChip(selected = quizCorrectIdx == idx, onClick = { quizCorrectIdx = idx }, label = { Text("Correct: $lbl") })
                        }
                    }
                    Button(
                        onClick = {
                            onSaveQuiz(
                                quizTitle, selectedClass?.gradeLevel ?: 0L, quizSubject, "Practice", 10L,
                                listOf(QuizQuestion(quizPrompt, listOf(quizOptA, quizOptB, quizOptC), quizCorrectIdx.toLong(), ""))
                            )
                            quizTitle = ""; quizPrompt = ""; quizOptA = ""; quizOptB = ""; quizOptC = ""
                        },
                        enabled = quizTitle.isNotBlank() && quizPrompt.isNotBlank() && quizOptA.isNotBlank() && quizOptB.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(strings.save) }
                }
            }
        }

        item {
            MarksEntrySection(
                language = language,
                settings = settings,
                classes = assignedClasses,
                subjects = subjects,
                examinations = examinations,
                students = students,
                onSaveExamResult = onSaveExamResult
            )
        }

        item { SectionHeader(title = strings.studentProgress) }
        items(results, key = { it.id }) { res ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Text("${res.studentName} • ${res.subjectName}: ${res.obtainedMarks}/${res.fullMarks} (${res.grade})", modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
            }
        }
        items(homeworkList.filter { it.teacherUid == user.userId }, key = { it.id }) { hw -> HomeworkCard(hw) }
    }
}

@Composable
private fun TeacherCommTab(
    language: AppLanguage,
    user: AppUser,
    students: List<Student>,
    leaveRequests: List<LeaveRequest>,
    feedbackList: List<TeacherFeedback>,
    notices: List<Notice>,
    calendarEvents: List<CalendarEvent>,
    onReviewLeave: (String, String, String) -> Unit,
    onSendFeedback: (Student, String, String, String) -> Unit,
    onPublishNotice: (String, String, String, String, String) -> Unit
) {
    val strings = AppStrings.get(language)
    var selectedStudent by remember(students) { mutableStateOf(students.firstOrNull()) }
    var fbMsg by remember { mutableStateOf("") }
    var fbCat by remember { mutableStateOf("ACADEMIC") }
    var noticeTitle by remember { mutableStateOf("") }
    var noticeBody by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SectionHeader(title = strings.leaveRequests) }
        if (leaveRequests.isEmpty()) item { EmptyStateCard(Icons.Default.Forum, strings.noData) }
        else items(leaveRequests, key = { it.id }) { req ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${req.studentName} (${req.className}) • ${req.fromDate} - ${req.toDate}", fontWeight = FontWeight.Bold)
                    Text(req.reason, style = MaterialTheme.typography.bodySmall)
                    Text("Status: ${req.status}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    if (req.status == "PENDING") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { onReviewLeave(req.id, "APPROVED", "Approved by ${user.displayName}") }, modifier = Modifier.weight(1f)) {
                                Text("Approve")
                            }
                            OutlinedButton(onClick = { onReviewLeave(req.id, "REJECTED", "Reviewed by ${user.displayName}") }, modifier = Modifier.weight(1f)) {
                                Text("Reject")
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = strings.teacherFeedback)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(students, key = { it.id }) { s ->
                            FilterChip(selected = selectedStudent?.id == s.id, onClick = { selectedStudent = s }, label = { Text(s.fullNameEn) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("ACADEMIC", "BEHAVIOR", "ACHIEVEMENT").forEach { cat ->
                            FilterChip(selected = fbCat == cat, onClick = { fbCat = cat }, label = { Text(cat) })
                        }
                    }
                    OutlinedTextField(value = fbMsg, onValueChange = { fbMsg = it }, label = { Text("Feedback / Achievement Note") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                    Button(
                        onClick = {
                            val s = selectedStudent ?: return@Button
                            onSendFeedback(s, user.displayName, fbCat, fbMsg)
                            fbMsg = ""
                        },
                        enabled = selectedStudent != null && fbMsg.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(strings.submit) }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = strings.classNotices)
                    OutlinedTextField(value = noticeTitle, onValueChange = { noticeTitle = it }, label = { Text("Notice Title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = noticeBody, onValueChange = { noticeBody = it }, label = { Text("Notice Message") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                    Button(
                        onClick = {
                            onPublishNotice(noticeTitle, noticeBody, "CLASS", "NORMAL", user.displayName)
                            noticeTitle = ""; noticeBody = ""
                        },
                        enabled = noticeTitle.isNotBlank() && noticeBody.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Campaign, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.submit)
                    }
                }
            }
        }

        items(feedbackList, key = { it.id }) { fb ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("${fb.studentName} • ${fb.category}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text(fb.message, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        item { SectionHeader(title = strings.schoolNotices) }
        items(notices, key = { it.id }) { notice ->
            com.example.ui.shared.NoticeCard(notice)
        }
    }
}

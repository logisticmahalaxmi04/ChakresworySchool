package com.example.ui.teacher

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Grading
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import com.example.data.model.Examination
import com.example.data.model.SchoolClass
import com.example.data.model.SchoolSettings
import com.example.data.model.Student
import com.example.data.model.Subject
import com.example.localization.AppLanguage
import com.example.localization.AppStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DigitalAttendanceScreen(
    language: AppLanguage,
    user: AppUser,
    assignedClasses: List<SchoolClass>,
    students: List<Student>,
    attendanceRecords: List<AttendanceRecord>,
    onConfirmAttendance: (SchoolClass, String, List<Pair<Student, AttendanceStatus>>) -> Unit
) {
    val strings = AppStrings.get(language)
    val isNepali = language == AppLanguage.NE
    val todayKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var dateKey by remember { mutableStateOf(todayKey) }
    var selectedClass by remember(assignedClasses) { mutableStateOf(assignedClasses.firstOrNull()) }
    val statusMap = remember { mutableStateMapOf<String, AttendanceStatus>() }
    var showConfirmDialog by remember { mutableStateOf(false) }

    val classStudents = remember(students, selectedClass) {
        val c = selectedClass ?: return@remember emptyList()
        students.filter { it.classId == c.id && it.status == "ACTIVE" }
            .sortedBy { it.rollNumber.toIntOrNull() ?: 999 }
    }

    // Preload existing attendance statuses for selected class & date
    val existingToday = remember(attendanceRecords, selectedClass, dateKey) {
        val cId = selectedClass?.id ?: return@remember emptyMap()
        attendanceRecords.filter { it.classId == cId && it.dateKey == dateKey }
            .associateBy { it.studentId }
    }

    if (showConfirmDialog && selectedClass != null) {
        val entries = classStudents.map { stu ->
            stu to (statusMap[stu.id] ?: existingToday[stu.id]?.resolvedStatus() ?: AttendanceStatus.PRESENT)
        }
        val pCount = entries.count { it.second == AttendanceStatus.PRESENT }
        val aCount = entries.count { it.second == AttendanceStatus.ABSENT }
        val lCount = entries.count { it.second == AttendanceStatus.LEAVE }
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = { Text(strings.confirmAttendance) },
            text = {
                Text(
                    "${selectedClass!!.displayName(isNepali)} • $dateKey\n" +
                        "Present: $pCount | Absent: $aCount | Leave: $lCount"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onConfirmAttendance(selectedClass!!, dateKey, entries)
                        showConfirmDialog = false
                    }
                ) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SectionHeader(title = strings.digitalAttendance) }
        if (assignedClasses.isEmpty()) {
            item { EmptyStateCard(Icons.Default.FactCheck, strings.noData) }
            return@LazyColumn
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(assignedClasses, key = { it.id }) { sc ->
                    FilterChip(
                        selected = selectedClass?.id == sc.id,
                        onClick = { selectedClass = sc },
                        label = { Text(sc.displayName(isNepali)) }
                    )
                }
            }
        }
        item {
            OutlinedTextField(
                value = dateKey,
                onValueChange = { dateKey = it },
                label = { Text(if (isNepali) "मिति (YYYY-MM-DD)" else "Date (YYYY-MM-DD)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }
        if (existingToday.isNotEmpty()) {
            item {
                Surface(color = EmeraldSoft, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (isNepali) "यस मितिको हाजिरी पहिले नै सुरक्षित गरिएको छ (अद्यावधिक गर्न सकिन्छ)।"
                        else "Attendance already recorded for $dateKey (editing updates existing record without duplicates).",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldSuccess,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
        item {
            OutlinedButton(
                onClick = {
                    classStudents.forEach { stu -> statusMap[stu.id] = AttendanceStatus.PRESENT }
                },
                modifier = Modifier.fillMaxWidth().testTag("mark_all_present_button")
            ) {
                Icon(Icons.Default.DoneAll, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(strings.markAllPresent)
            }
        }
        if (classStudents.isEmpty()) {
            item { EmptyStateCard(Icons.Default.FactCheck, strings.noData) }
        } else {
            items(classStudents, key = { it.id }) { stu ->
                val currentStatus = statusMap[stu.id] ?: existingToday[stu.id]?.resolvedStatus() ?: AttendanceStatus.PRESENT
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Roll ${stu.rollNumber} • ${stu.displayName(isNepali)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AttendanceStatus.entries.forEach { st ->
                                FilterChip(
                                    selected = currentStatus == st,
                                    onClick = { statusMap[stu.id] = st },
                                    label = { Text(if (isNepali) st.labelNe else st.labelEn) }
                                )
                            }
                        }
                    }
                }
            }
            item {
                Button(
                    onClick = { showConfirmDialog = true },
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("confirm_attendance_button")
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.confirmAttendance)
                }
            }
        }

        // Class-wise attendance summary report
        item {
            val classRecords = attendanceRecords.filter { it.classId == selectedClass?.id }
            val present = classRecords.count { it.resolvedStatus() == AttendanceStatus.PRESENT }
            val pct = if (classRecords.isEmpty()) 0 else (present * 100 / classRecords.size)
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        if (isNepali) "कक्षा हाजिरी प्रतिवेदन: $pct% उपस्थिति (${classRecords.size} अभिलेख)"
                        else "Class Attendance Report: $pct% Present (${classRecords.size} records)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun MarksEntrySection(
    language: AppLanguage,
    settings: SchoolSettings,
    classes: List<SchoolClass>,
    subjects: List<Subject>,
    examinations: List<Examination>,
    students: List<Student>,
    onSaveExamResult: (Examination, Student, Subject, Double, String, String, SchoolSettings, Boolean) -> Unit
) {
    val strings = AppStrings.get(language)
    val isNepali = language == AppLanguage.NE
    var selectedExam by remember(examinations) { mutableStateOf(examinations.firstOrNull()) }
    var selectedSubject by remember(subjects) { mutableStateOf(subjects.firstOrNull()) }
    var selectedStudent by remember(students) { mutableStateOf(students.firstOrNull()) }
    var marksInput by remember { mutableStateOf("") }
    var descriptiveInput by remember { mutableStateOf("") }
    var remarksInput by remember { mutableStateOf("") }

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader(title = strings.marksEntry)
            if (examinations.isEmpty() || subjects.isEmpty() || students.isEmpty()) {
                Text(strings.noData, style = MaterialTheme.typography.bodySmall)
            } else {
                val eligibleSubjects = subjects.filter { selectedExam == null || it.classId == selectedExam?.classId }
                    .ifEmpty { subjects }
                val activeSubject = eligibleSubjects.firstOrNull { it.id == selectedSubject?.id } ?: eligibleSubjects.firstOrNull()
                val eligibleStudents = students.filter { selectedExam == null || it.classId == selectedExam?.classId }
                val activeStudent = eligibleStudents.firstOrNull { it.id == selectedStudent?.id } ?: eligibleStudents.firstOrNull()

                Text(if (isNepali) "परीक्षा छान्नुहोस्:" else "Select Exam:", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(examinations, key = { it.id }) { ex ->
                        FilterChip(selected = selectedExam?.id == ex.id, onClick = { selectedExam = ex }, label = { Text(ex.displayName(isNepali)) })
                    }
                }
                Text(if (isNepali) "विषय छान्नुहोस्:" else "Select Subject:", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(eligibleSubjects, key = { it.id }) { sub ->
                        FilterChip(selected = activeSubject?.id == sub.id, onClick = { selectedSubject = sub }, label = { Text(sub.displayName(isNepali)) })
                    }
                }
                Text(if (isNepali) "विद्यार्थी छान्नुहोस्:" else "Select Student:", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(eligibleStudents, key = { it.id }) { stu ->
                        FilterChip(selected = activeStudent?.id == stu.id, onClick = { selectedStudent = stu }, label = { Text("${stu.rollNumber}. ${stu.displayName(isNepali)}") })
                    }
                }

                val isDescriptive = activeSubject?.descriptiveOnly == true || (activeStudent?.gradeLevel ?: 1L) == 0L
                if (isDescriptive) {
                    OutlinedTextField(
                        value = descriptiveInput,
                        onValueChange = { descriptiveInput = it },
                        label = { Text(if (isNepali) "वर्णनात्मक मूल्याङ्कन (ECD/आधारभूत)" else "Descriptive Assessment (ECD/Early Grade)") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                } else {
                    OutlinedTextField(
                        value = marksInput,
                        onValueChange = { marksInput = it },
                        label = { Text("Obtained Marks (Full: ${activeSubject?.fullMarks ?: 100})") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
                OutlinedTextField(
                    value = remarksInput,
                    onValueChange = { remarksInput = it },
                    label = { Text(if (isNepali) "टिप्पणी / Remarks" else "Remarks") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Button(
                    onClick = {
                        val ex = selectedExam ?: return@Button
                        val sub = activeSubject ?: return@Button
                        val stu = activeStudent ?: return@Button
                        val numeric = marksInput.toDoubleOrNull() ?: if (isDescriptive) sub.fullMarks.toDouble() else 0.0
                        onSaveExamResult(ex, stu, sub, numeric, descriptiveInput, remarksInput, settings, ex.published)
                        marksInput = ""
                        descriptiveInput = ""
                        remarksInput = ""
                    },
                    enabled = selectedExam != null && activeSubject != null && activeStudent != null &&
                        (isDescriptive || marksInput.toDoubleOrNull() != null),
                    modifier = Modifier.fillMaxWidth().testTag("save_exam_marks_button")
                ) {
                    Icon(Icons.Default.Grading, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(strings.save)
                }
            }
        }
    }
}

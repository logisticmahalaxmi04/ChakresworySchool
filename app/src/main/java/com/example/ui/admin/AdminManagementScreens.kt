package com.example.ui.admin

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AcademicYear
import com.example.data.model.AppUser
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.AuditLog
import com.example.data.model.AuthorizedAccount
import com.example.data.model.ExamResult
import com.example.data.model.SchoolClass
import com.example.data.model.SchoolSettings
import com.example.data.model.StaffMember
import com.example.data.model.Student
import com.example.data.model.Subject
import com.example.data.model.UserRole
import com.example.localization.AppLanguage
import com.example.localization.AppStrings
import com.example.localization.gradeLabel
import com.example.ui.components.DemoBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ExportCsvButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.shareCsvReport

@Composable
fun AdminPeopleAndAccountsTab(
    language: AppLanguage,
    classes: List<SchoolClass>,
    students: List<Student>,
    users: List<AppUser>,
    authorizedAccounts: List<AuthorizedAccount>,
    staffMembers: List<StaffMember>,
    onSaveStudent: (String?, String, String, String, String, String, SchoolClass, String, String, List<String>, String, Long) -> Unit,
    onArchiveStudent: (String) -> Unit,
    onLinkParent: (Student, AppUser) -> Unit,
    onCreateAuthorizedAccount: (String, String, UserRole, String, List<String>, List<String>, List<String>, String) -> Unit,
    onUpdateUserAssignments: (String, UserRole, List<String>, List<String>, Boolean) -> Unit,
    onSaveStaff: (String, String, String, String) -> Unit
) {
    val strings = AppStrings.get(language)
    val isNepali = language == AppLanguage.NE
    var sectionIndex by remember { mutableStateOf(0) } // 0=Students, 1=Accounts/Teachers, 2=Parent Link, 3=Staff & Scholarships

    var selectedClass by remember(classes) { mutableStateOf(classes.firstOrNull()) }
    var stuNameNe by remember { mutableStateOf("") }
    var stuNameEn by remember { mutableStateOf("") }
    var stuRoll by remember { mutableStateOf("") }
    var stuAdm by remember { mutableStateOf("") }
    var stuGuardian by remember { mutableStateOf("") }
    var stuPhone by remember { mutableStateOf("") }
    var stuScholarship by remember { mutableStateOf("") }
    var stuScholarshipAmt by remember { mutableStateOf("") }

    var accEmail by remember { mutableStateOf("") }
    var accName by remember { mutableStateOf("") }
    var accLoginId by remember { mutableStateOf("") }
    var accRole by remember { mutableStateOf(UserRole.TEACHER) }
    var accClassId by remember(classes) { mutableStateOf(classes.firstOrNull()?.id.orEmpty()) }

    var linkStudent by remember(students) { mutableStateOf(students.firstOrNull()) }
    var linkParent by remember(users) { mutableStateOf(users.firstOrNull { it.resolvedRole() == UserRole.PARENT }) }

    var staffName by remember { mutableStateOf("") }
    var staffDesig by remember { mutableStateOf("") }
    var staffDept by remember { mutableStateOf("") }
    var staffPhone by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { FilterChip(selected = sectionIndex == 0, onClick = { sectionIndex = 0 }, label = { Text(strings.studentMgmt) }) }
                item { FilterChip(selected = sectionIndex == 1, onClick = { sectionIndex = 1 }, label = { Text(strings.userAccountMgmt) }) }
                item { FilterChip(selected = sectionIndex == 2, onClick = { sectionIndex = 2 }, label = { Text(strings.parentMgmt) }) }
                item { FilterChip(selected = sectionIndex == 3, onClick = { sectionIndex = 3 }, label = { Text("${strings.staffMgmt} & ${strings.scholarshipRecords}") }) }
            }
        }

        when (sectionIndex) {
            0 -> {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionHeader(title = strings.studentAdmission)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(classes, key = { it.id }) { sc ->
                                    FilterChip(selected = selectedClass?.id == sc.id, onClick = { selectedClass = sc }, label = { Text(sc.displayName(isNepali)) })
                                }
                            }
                            OutlinedTextField(value = stuNameNe, onValueChange = { stuNameNe = it }, label = { Text("नाम (नेपाली)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(value = stuNameEn, onValueChange = { stuNameEn = it }, label = { Text("Full Name (English)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = stuRoll, onValueChange = { stuRoll = it }, label = { Text("Roll No") }, modifier = Modifier.weight(1f), singleLine = true)
                                OutlinedTextField(value = stuAdm, onValueChange = { stuAdm = it }, label = { Text("Admission No") }, modifier = Modifier.weight(1f), singleLine = true)
                            }
                            OutlinedTextField(value = stuGuardian, onValueChange = { stuGuardian = it }, label = { Text("Guardian Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(value = stuPhone, onValueChange = { stuPhone = it }, label = { Text("Guardian Phone") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = stuScholarship, onValueChange = { stuScholarship = it }, label = { Text("Scholarship (Optional)") }, modifier = Modifier.weight(1f), singleLine = true)
                                OutlinedTextField(value = stuScholarshipAmt, onValueChange = { stuScholarshipAmt = it }, label = { Text("Amount NPR") }, modifier = Modifier.weight(1f), singleLine = true)
                            }
                            Button(
                                onClick = {
                                    val sc = selectedClass ?: return@Button
                                    onSaveStudent(
                                        null, "", stuRoll, stuAdm, stuNameNe, stuNameEn, sc,
                                        stuGuardian, stuPhone, emptyList(), stuScholarship,
                                        stuScholarshipAmt.toLongOrNull() ?: 0L
                                    )
                                    stuNameNe = ""; stuNameEn = ""; stuRoll = ""; stuAdm = ""; stuGuardian = ""; stuPhone = ""; stuScholarship = ""; stuScholarshipAmt = ""
                                },
                                enabled = selectedClass != null && stuNameEn.isNotBlank() && stuRoll.isNotBlank() && stuAdm.isNotBlank(),
                                modifier = Modifier.fillMaxWidth().testTag("admit_student_button")
                            ) {
                                Icon(Icons.Default.PersonAdd, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.save)
                            }
                        }
                    }
                }
                item { SectionHeader(title = "${strings.studentMgmt} (${students.size})") }
                items(students, key = { it.id }) { stu ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("${stu.displayName(isNepali)} (Roll ${stu.rollNumber})", fontWeight = FontWeight.Bold)
                                    DemoBadge(stu.demo)
                                }
                                Text("${stu.className} • ${stu.admissionNo} • ${stu.status}", style = MaterialTheme.typography.bodySmall)
                            }
                            if (stu.status == "ACTIVE") {
                                OutlinedButton(onClick = { onArchiveStudent(stu.id) }) { Text("Archive") }
                            }
                        }
                    }
                }
            }

            1 -> {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionHeader(title = strings.userAccountMgmt)
                            OutlinedTextField(value = accEmail, onValueChange = { accEmail = it }, label = { Text("Google Email") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(value = accName, onValueChange = { accName = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(value = accLoginId, onValueChange = { accLoginId = it }, label = { Text("School Login ID (e.g. SCSS-T-01)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(UserRole.entries) { role ->
                                    FilterChip(selected = accRole == role, onClick = { accRole = role }, label = { Text(if (isNepali) role.labelNe else role.labelEn) })
                                }
                            }
                            if (accRole == UserRole.TEACHER && classes.isNotEmpty()) {
                                Text("Assign Class:", style = MaterialTheme.typography.labelMedium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(classes, key = { it.id }) { sc ->
                                        FilterChip(selected = accClassId == sc.id, onClick = { accClassId = sc.id }, label = { Text(sc.displayName(isNepali)) })
                                    }
                                }
                            }
                            Button(
                                onClick = {
                                    val classList = if (accRole == UserRole.TEACHER && accClassId.isNotBlank()) listOf(accClassId) else emptyList()
                                    onCreateAuthorizedAccount(accEmail, accName, accRole, accLoginId, classList, emptyList(), emptyList(), "")
                                    accEmail = ""; accName = ""; accLoginId = ""
                                },
                                enabled = accEmail.contains("@") && accName.isNotBlank() && accLoginId.isNotBlank(),
                                modifier = Modifier.fillMaxWidth().testTag("create_authorized_account_button")
                            ) { Text(strings.add) }
                        }
                    }
                }
                item { SectionHeader(title = "Authorized Invites (${authorizedAccounts.size})") }
                items(authorizedAccounts, key = { it.id }) { acc ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("${acc.displayName} • ${acc.role}", fontWeight = FontWeight.Bold)
                            Text("${acc.email} • ID: ${acc.loginId} • ${acc.status}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                item { SectionHeader(title = "${strings.teacherMgmt} & Active Users (${users.size})") }
                items(users, key = { it.id }) { u ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${u.displayName} (${u.role})", fontWeight = FontWeight.Bold)
                                Text("${u.email} • Classes: ${u.assignedClassIds.size}", style = MaterialTheme.typography.bodySmall)
                            }
                            if (u.resolvedRole() == UserRole.TEACHER && classes.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = {
                                        onUpdateUserAssignments(u.userId, UserRole.TEACHER, classes.map { it.id }, u.assignedSubjects, u.active)
                                    }
                                ) { Text("Assign All") }
                            }
                        }
                    }
                }
            }

            2 -> {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionHeader(title = strings.parentMgmt)
                            Text("Select Student:", style = MaterialTheme.typography.labelMedium)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(students, key = { it.id }) { s ->
                                    FilterChip(selected = linkStudent?.id == s.id, onClick = { linkStudent = s }, label = { Text(s.displayName(isNepali)) })
                                }
                            }
                            Text("Select Parent Account:", style = MaterialTheme.typography.labelMedium)
                            val parents = users.filter { it.resolvedRole() == UserRole.PARENT }
                            if (parents.isEmpty()) {
                                Text("Create and activate a PARENT user account first.", style = MaterialTheme.typography.bodySmall)
                            } else {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(parents, key = { it.id }) { p ->
                                        FilterChip(selected = linkParent?.id == p.id, onClick = { linkParent = p }, label = { Text("${p.displayName} (${p.email})") })
                                    }
                                }
                            }
                            Button(
                                onClick = {
                                    val s = linkStudent ?: return@Button
                                    val p = linkParent ?: return@Button
                                    onLinkParent(s, p)
                                },
                                enabled = linkStudent != null && linkParent != null,
                                modifier = Modifier.fillMaxWidth().testTag("link_parent_student_button")
                            ) {
                                Icon(Icons.Default.Link, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.save)
                            }
                        }
                    }
                }
            }

            3 -> {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionHeader(title = strings.staffMgmt)
                            OutlinedTextField(value = staffName, onValueChange = { staffName = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(value = staffDesig, onValueChange = { staffDesig = it }, label = { Text("Designation") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(value = staffDept, onValueChange = { staffDept = it }, label = { Text("Department") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(value = staffPhone, onValueChange = { staffPhone = it }, label = { Text("Phone") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            Button(
                                onClick = {
                                    onSaveStaff(staffName, staffDesig, staffDept, staffPhone)
                                    staffName = ""; staffDesig = ""; staffDept = ""; staffPhone = ""
                                },
                                enabled = staffName.isNotBlank() && staffDesig.isNotBlank(),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(strings.save) }
                        }
                    }
                }
                items(staffMembers, key = { it.id }) { st ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Text("${st.fullName} • ${st.designation} (${st.department})", modifier = Modifier.padding(12.dp))
                    }
                }
                item { SectionHeader(title = strings.scholarshipRecords) }
                val scholars = students.filter { it.scholarshipName.isNotBlank() || it.scholarshipAmount > 0 }
                if (scholars.isEmpty()) item { EmptyStateCard(Icons.Default.Add, strings.noData) }
                else items(scholars, key = { it.id }) { s ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Text("${s.displayName(isNepali)} (${s.className}) • ${s.scholarshipName}: NPR ${s.scholarshipAmount}", modifier = Modifier.padding(12.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun AdminReportsAndSettingsTab(
    language: AppLanguage,
    settings: SchoolSettings,
    classes: List<SchoolClass>,
    subjects: List<Subject>,
    students: List<Student>,
    attendance: List<AttendanceRecord>,
    results: List<ExamResult>,
    academicYears: List<AcademicYear>,
    auditLogs: List<AuditLog>,
    onUpdateSchoolSettings: (SchoolSettings) -> Unit,
    onSaveAcademicYear: (String, String, String, Boolean) -> Unit
) {
    val strings = AppStrings.get(language)
    val isNepali = language == AppLanguage.NE
    val context = LocalContext.current
    var subTab by remember { mutableStateOf(0) } // 0=Reports, 1=Settings, 2=Audit Logs

    var filterClassId by remember { mutableStateOf<String?>(null) }
    var nameNe by remember(settings) { mutableStateOf(settings.schoolNameNe) }
    var nameEn by remember(settings) { mutableStateOf(settings.schoolNameEn) }
    var address by remember(settings) { mutableStateOf(settings.address) }
    var phone by remember(settings) { mutableStateOf(settings.phone) }
    var email by remember(settings) { mutableStateOf(settings.email) }
    var established by remember(settings) { mutableStateOf(settings.establishedYear) }
    var academicYear by remember(settings) { mutableStateOf(settings.currentAcademicYear) }
    var newYearName by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = subTab == 0, onClick = { subTab = 0 }, label = { Text(strings.reportsAnalytics) }, leadingIcon = { Icon(Icons.Default.Analytics, null) })
                FilterChip(selected = subTab == 1, onClick = { subTab = 1 }, label = { Text(strings.schoolSettings) }, leadingIcon = { Icon(Icons.Default.Settings, null) })
                FilterChip(selected = subTab == 2, onClick = { subTab = 2 }, label = { Text(strings.auditLogs) }, leadingIcon = { Icon(Icons.Default.History, null) })
            }
        }

        when (subTab) {
            0 -> {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item { FilterChip(selected = filterClassId == null, onClick = { filterClassId = null }, label = { Text(strings.allGrades) }) }
                        items(classes, key = { it.id }) { sc ->
                            FilterChip(selected = filterClassId == sc.id, onClick = { filterClassId = sc.id }, label = { Text(sc.displayName(isNepali)) })
                        }
                    }
                }
                val fStudents = if (filterClassId == null) students else students.filter { it.classId == filterClassId }
                val fAttendance = if (filterClassId == null) attendance else attendance.filter { it.classId == filterClassId }
                val fResults = if (filterClassId == null) results else results.filter { it.classId == filterClassId }
                val present = fAttendance.count { it.resolvedStatus() == AttendanceStatus.PRESENT }
                val attPct = if (fAttendance.isEmpty()) 0 else (present * 100 / fAttendance.size)
                val lowSupport = fResults.filter { it.obtainedMarks < it.passMarks }.distinctBy { it.studentId }

                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            SectionHeader(title = strings.reportsAnalytics)
                            Text("Total Enrolled Students: ${fStudents.size}")
                            Text("Attendance Rate: $attPct% (${fAttendance.size} logs)")
                            Text("Exam Results Recorded: ${fResults.size}")
                            Text("Students Needing Support: ${lowSupport.size}")
                            ExportCsvButton(
                                label = strings.exportCsv,
                                onClick = {
                                    val header = "AdmissionNo,Roll,Name,Class,Guardian,Scholarship\n"
                                    val rows = fStudents.joinToString("\n") {
                                        "${it.admissionNo},${it.rollNumber},\"${it.fullNameEn}\",\"${it.className}\",\"${it.guardianName}\",${it.scholarshipAmount}"
                                    }
                                    shareCsvReport(context, "Chakreswory_School_Report.csv", header + rows)
                                }
                            )
                        }
                    }
                }
                item { SectionHeader(title = "Class-wise Student Count") }
                items(classes, key = { it.id }) { sc ->
                    val count = students.count { it.classId == sc.id }
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${sc.displayName(isNepali)} (${gradeLabel(sc.gradeLevel, isNepali)})")
                            Text("$count students", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            1 -> {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionHeader(title = strings.schoolSettings)
                            OutlinedTextField(value = nameNe, onValueChange = { nameNe = it }, label = { Text("School Name (Nepali)") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text("School Name (English)") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = established, onValueChange = { established = it }, label = { Text("Established Year") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = academicYear, onValueChange = { academicYear = it }, label = { Text("Current Academic Year") }, modifier = Modifier.fillMaxWidth())
                            Text("Configured Grading Scale (${settings.gradingScale.size} bands):", style = MaterialTheme.typography.labelMedium)
                            settings.gradingScale.forEach { g ->
                                Text("• ${g.grade} (${g.minPercent}%–${g.maxPercent}%): GPA ${g.gradePoint}", style = MaterialTheme.typography.bodySmall)
                            }
                            Button(
                                onClick = {
                                    onUpdateSchoolSettings(
                                        settings.copy(
                                            schoolNameNe = nameNe,
                                            schoolNameEn = nameEn,
                                            address = address,
                                            phone = phone,
                                            email = email,
                                            establishedYear = established,
                                            currentAcademicYear = academicYear
                                        )
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().testTag("save_school_settings_button")
                            ) { Text(strings.save) }
                        }
                    }
                }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionHeader(title = strings.academicYearMgmt)
                            OutlinedTextField(value = newYearName, onValueChange = { newYearName = it }, label = { Text("New Academic Year (e.g. 2084 BS)") }, modifier = Modifier.fillMaxWidth())
                            Button(
                                onClick = { onSaveAcademicYear(newYearName, "", "", true); newYearName = "" },
                                enabled = newYearName.isNotBlank(),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(strings.add) }
                            academicYears.forEach { y ->
                                Text("• ${y.name} (${if (y.active) "Active" else "Closed"})", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            2 -> {
                item { SectionHeader(title = strings.auditLogs) }
                if (auditLogs.isEmpty()) item { EmptyStateCard(Icons.Default.History, strings.noData) }
                else items(auditLogs, key = { it.id }) { log ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("${log.action} • ${log.actorName} (${log.actorRole})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Text(log.summary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

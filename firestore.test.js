const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_001";
const TEACHER_UID = "teacher_001";
const PARENT_UID = "parent_001";
const OTHER_PARENT_UID = "parent_999";
const STUDENT_UID = "student_001";
const STRANGER_UID = "stranger_001";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

async function seedSchoolMembers() {
  const now = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("schoolSettings").doc("main").set({
      schoolNameNe: "श्री चक्रेश्वरी माध्यमिक विद्यालय",
      schoolNameEn: "Shree Chakreswory Secondary School",
      currentAcademicYear: "2083 BS",
      updatedByUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("admins").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      email: "admin@chakreswory.edu.np",
      displayName: "Principal Admin",
      createdAt: now,
    });
    await db.collection("users").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      email: "admin@chakreswory.edu.np",
      displayName: "Principal Admin",
      role: "ADMIN",
      preferredLanguage: "ne",
      active: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(TEACHER_UID).set({
      userId: TEACHER_UID,
      email: "teacher@chakreswory.edu.np",
      displayName: "Ram Sharma",
      role: "TEACHER",
      preferredLanguage: "ne",
      assignedClassIds: ["grade_5_a"],
      assignedSubjects: ["Mathematics"],
      active: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(PARENT_UID).set({
      userId: PARENT_UID,
      email: "parent@example.com",
      displayName: "Sita Gurung",
      role: "PARENT",
      preferredLanguage: "ne",
      linkedStudentIds: ["stu_1"],
      active: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(STUDENT_UID).set({
      userId: STUDENT_UID,
      email: "student@example.com",
      displayName: "Aarav Gurung",
      role: "STUDENT",
      preferredLanguage: "ne",
      studentDocId: "stu_1",
      active: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("students").doc("stu_1").set({
      userUid: STUDENT_UID,
      rollNumber: "1",
      admissionNo: "SCSS-2083-001",
      fullNameNe: "आरभ गुरुङ",
      fullNameEn: "Aarav Gurung",
      classId: "grade_5_a",
      className: "Grade 5 - A",
      gradeLevel: 5,
      section: "A",
      guardianName: "Sita Gurung",
      parentUids: [PARENT_UID],
      status: "ACTIVE",
      demo: false,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("students").doc("stu_2").set({
      userUid: "other_student_uid",
      rollNumber: "2",
      admissionNo: "SCSS-2083-002",
      fullNameNe: "अर्को विद्यार्थी",
      fullNameEn: "Other Student",
      classId: "grade_8_a",
      className: "Grade 8 - A",
      gradeLevel: 8,
      section: "A",
      guardianName: "Other Parent",
      parentUids: [OTHER_PARENT_UID],
      status: "ACTIVE",
      demo: false,
      createdAt: now,
      updatedAt: now,
    });
  });
}

test("Unauthenticated users cannot read or write school data", async () => {
  await seedSchoolMembers();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("schoolSettings").doc("main").get());
  await assertFails(unauthDb.collection("students").get());
  await assertFails(unauthDb.collection("notices").get());
});

test("First admin bootstrap works once, then self-promotion is blocked", async () => {
  const now = new Date(Date.now() - 1000);
  const firstDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "first@school.edu.np",
    email_verified: true,
  }).firestore();

  // First user can claim admin when schoolSettings/main does not exist
  await assertSucceeds(
    firstDb.collection("admins").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      email: "first@school.edu.np",
      displayName: "First Admin",
      createdAt: now,
    })
  );
  await assertSucceeds(
    firstDb.collection("users").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      email: "first@school.edu.np",
      displayName: "First Admin",
      role: "ADMIN",
      preferredLanguage: "ne",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    firstDb.collection("schoolSettings").doc("main").set({
      schoolNameNe: "श्री चक्रेश्वरी माध्यमिक विद्यालय",
      schoolNameEn: "Shree Chakreswory Secondary School",
      currentAcademicYear: "2083 BS",
      updatedByUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Subsequent stranger cannot self-promote to ADMIN
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID, {
    email: "stranger@example.com",
    email_verified: true,
  }).firestore();
  await assertFails(
    strangerDb.collection("admins").doc(STRANGER_UID).set({
      userId: STRANGER_UID,
      email: "stranger@example.com",
      displayName: "Hacker",
      createdAt: now,
    })
  );
  await assertFails(
    strangerDb.collection("users").doc(STRANGER_UID).set({
      userId: STRANGER_UID,
      email: "stranger@example.com",
      displayName: "Hacker",
      role: "ADMIN",
      preferredLanguage: "ne",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Email spoofing test: unverified admin email is rejected", async () => {
  await seedSchoolMembers();
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: "logisticmahalaxmi04@gmail.com",
    email_verified: false,
  }).firestore();
  await assertFails(spoofDb.collection("students").get());
});

test("Parent can only query linked children and cannot read other students", async () => {
  await seedSchoolMembers();
  const parentDb = testEnv.authenticatedContext(PARENT_UID).firestore();

  await assertSucceeds(
    parentDb.collection("students").where("parentUids", "array-contains", PARENT_UID).get()
  );
  await assertSucceeds(parentDb.collection("students").doc("stu_1").get());
  await assertFails(parentDb.collection("students").doc("stu_2").get());
  await assertFails(parentDb.collection("students").get());
});

test("Teacher can mark attendance only for assigned class and cannot access unassigned class", async () => {
  await seedSchoolMembers();
  const now = new Date(Date.now() - 1000);
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();

  await assertSucceeds(
    teacherDb.collection("students").where("classId", "==", "grade_5_a").get()
  );
  await assertFails(
    teacherDb.collection("students").where("classId", "==", "grade_8_a").get()
  );

  await assertSucceeds(
    teacherDb.collection("attendance").doc("grade_5_a_2026-12-08_stu_1").set({
      classId: "grade_5_a",
      className: "Grade 5 - A",
      dateKey: "2026-12-08",
      studentId: "stu_1",
      studentName: "Aarav Gurung",
      rollNumber: "1",
      status: "PRESENT",
      parentUids: [PARENT_UID],
      studentUid: STUDENT_UID,
      markedByUid: TEACHER_UID,
      markedByName: "Ram Sharma",
      demo: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    teacherDb.collection("attendance").doc("grade_8_a_2026-12-08_stu_2").set({
      classId: "grade_8_a",
      className: "Grade 8 - A",
      dateKey: "2026-12-08",
      studentId: "stu_2",
      studentName: "Other Student",
      rollNumber: "2",
      status: "PRESENT",
      parentUids: [OTHER_PARENT_UID],
      studentUid: "other_student_uid",
      markedByUid: TEACHER_UID,
      markedByName: "Ram Sharma",
      demo: false,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Exam results: students and parents only see published results for themselves/children", async () => {
  await seedSchoolMembers();
  const now = new Date(Date.now() - 1000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("results").doc("res_pub").set({
      examId: "term1",
      examName: "First Terminal Exam",
      academicYear: "2083 BS",
      classId: "grade_5_a",
      className: "Grade 5 - A",
      studentId: "stu_1",
      studentName: "Aarav Gurung",
      studentUid: STUDENT_UID,
      parentUids: [PARENT_UID],
      subjectId: "math_5",
      subjectName: "Mathematics",
      fullMarks: 100,
      passMarks: 40,
      obtainedMarks: 86,
      grade: "A+",
      gradePoint: 4.0,
      published: true,
      enteredByUid: TEACHER_UID,
      demo: false,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("results").doc("res_draft").set({
      examId: "term2",
      examName: "Second Terminal Exam",
      academicYear: "2083 BS",
      classId: "grade_5_a",
      className: "Grade 5 - A",
      studentId: "stu_1",
      studentName: "Aarav Gurung",
      studentUid: STUDENT_UID,
      parentUids: [PARENT_UID],
      subjectId: "math_5",
      subjectName: "Mathematics",
      fullMarks: 100,
      passMarks: 40,
      obtainedMarks: 72,
      grade: "B+",
      gradePoint: 3.2,
      published: false,
      enteredByUid: TEACHER_UID,
      demo: false,
      createdAt: now,
      updatedAt: now,
    });
  });

  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID).firestore();

  await assertSucceeds(
    studentDb.collection("results").where("published", "==", true).where("studentUid", "==", STUDENT_UID).get()
  );
  await assertSucceeds(
    parentDb.collection("results").where("published", "==", true).where("parentUids", "array-contains", PARENT_UID).get()
  );
  await assertFails(studentDb.collection("results").doc("res_draft").get());
  await assertFails(parentDb.collection("results").doc("res_draft").get());
});

test("User cannot escalate their own role via profile update or shadow field", async () => {
  await seedSchoolMembers();
  const now = new Date(Date.now() - 1000);
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();

  await assertSucceeds(
    studentDb.collection("users").doc(STUDENT_UID).update({
      preferredLanguage: "en",
      updatedAt: now,
    })
  );

  await assertFails(
    studentDb.collection("users").doc(STUDENT_UID).update({
      role: "ADMIN",
      updatedAt: now,
    })
  );
});

test("Authorized account invite claim enforces verified email and assignedClassIds parity", async () => {
  await seedSchoolMembers();
  const now = new Date(Date.now() - 1000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("authorizedAccounts").doc("invite_t2").set({
      email: "newteacher@chakreswory.edu.np",
      role: "TEACHER",
      displayName: "Sita Khadka",
      loginId: "SCSS-T-02",
      linkedStudentIds: [],
      assignedClassIds: ["grade_5_a"],
      assignedSubjects: ["Nepali"],
      studentDocId: "",
      status: "PENDING",
      createdByUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    });
  });

  const invitedDb = testEnv.authenticatedContext("new_teacher_uid", {
    email: "NewTeacher@Chakreswory.edu.np",
    email_verified: true,
  }).firestore();

  // Attempting to tamper with assignedClassIds is denied
  await assertFails(
    invitedDb.collection("users").doc("new_teacher_uid").set({
      userId: "new_teacher_uid",
      email: "newteacher@chakreswory.edu.np",
      displayName: "Sita Khadka",
      role: "TEACHER",
      loginId: "SCSS-T-02",
      preferredLanguage: "ne",
      inviteId: "invite_t2",
      linkedStudentIds: [],
      assignedClassIds: ["grade_5_a", "grade_10_a"],
      assignedSubjects: ["Nepali"],
      studentDocId: "",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Matching invite payload succeeds
  await assertSucceeds(
    invitedDb.collection("users").doc("new_teacher_uid").set({
      userId: "new_teacher_uid",
      email: "newteacher@chakreswory.edu.np",
      displayName: "Sita Khadka",
      role: "TEACHER",
      loginId: "SCSS-T-02",
      preferredLanguage: "ne",
      inviteId: "invite_t2",
      linkedStudentIds: [],
      assignedClassIds: ["grade_5_a"],
      assignedSubjects: ["Nepali"],
      studentDocId: "",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    invitedDb.collection("authorizedAccounts").doc("invite_t2").update({
      status: "ACTIVE",
      updatedAt: now,
    })
  );
});

test("Leave requests: parent submits for own child and assigned teacher reviews without modifying reason", async () => {
  await seedSchoolMembers();
  const now = new Date(Date.now() - 1000);
  const parentDb = testEnv.authenticatedContext(PARENT_UID).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();

  await assertSucceeds(
    parentDb.collection("leaveRequests").doc("leave_1").set({
      studentId: "stu_1",
      studentName: "Aarav Gurung",
      classId: "grade_5_a",
      className: "Grade 5 - A",
      parentUid: PARENT_UID,
      parentName: "Sita Gurung",
      fromDate: "2083-08-25",
      toDate: "2083-08-26",
      reason: "Family ceremony",
      status: "PENDING",
      demo: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    teacherDb.collection("leaveRequests").doc("leave_1").update({
      status: "APPROVED",
      reviewedByUid: TEACHER_UID,
      reviewNote: "Approved",
      updatedAt: now,
    })
  );

  // Unrelated parent cannot read leave request
  const otherParentDb = testEnv.authenticatedContext(OTHER_PARENT_UID).firestore();
  await assertFails(otherParentDb.collection("leaveRequests").doc("leave_1").get());
});


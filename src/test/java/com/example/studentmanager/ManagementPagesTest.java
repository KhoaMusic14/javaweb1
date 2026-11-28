package com.example.studentmanager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest(properties = {
    "student-manager.database-url=jdbc:sqlite:target/test-management.db",
    "student-manager.bootstrap-admin-email="
})
@AutoConfigureMockMvc
@WithMockUser(username = "admin@example.com", roles = "ADMIN")
class ManagementPagesTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private StudentDao studentDao;

    @Autowired
    private AcademicCatalogDao catalogDao;

    @Autowired
    private AcademicOperationsDao operationsDao;

    @Test
    void managementViewsRenderWithDatabaseBackedModels() throws Exception {
        assertNotNull(getClass().getClassLoader().getResource("templates/catalog.html"));
        mockMvc.perform(get("/")).andExpect(status().isOk()).andExpect(view().name("index"));
        mockMvc.perform(get("/lop-hoc")).andExpect(status().isOk()).andExpect(view().name("catalog"));
        mockMvc.perform(get("/mon-hoc")).andExpect(status().isOk()).andExpect(view().name("catalog"));
        mockMvc.perform(get("/diem")).andExpect(status().isOk()).andExpect(view().name("operations"));
        mockMvc.perform(get("/diem-danh")).andExpect(status().isOk()).andExpect(view().name("operations"));
        mockMvc.perform(get("/hoc-phi")).andExpect(status().isOk()).andExpect(view().name("operations"));
        mockMvc.perform(get("/bao-cao")).andExpect(status().isOk()).andExpect(view().name("operations"));
        mockMvc.perform(get("/tai-khoan")).andExpect(status().isOk()).andExpect(view().name("accounts"));
        mockMvc.perform(get("/doi-mat-khau")).andExpect(status().isOk()).andExpect(view().name("password"));
    }

    @Test
    void createsCatalogRecordsAndSavesGradesAttendanceAndTuition() throws Exception {
        String suffix = Long.toString(System.nanoTime());
        String studentCode = "SV" + suffix;
        String subjectCode = "MH" + suffix;
        String classCode = "L" + suffix;

        mockMvc.perform(post("/lop-hoc").with(csrf())
                .param("code", classCode).param("name", "Lớp thử").param("homeroomTeacher", "GV thử"))
            .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/lop-hoc"));
        mockMvc.perform(post("/mon-hoc").with(csrf())
                .param("code", subjectCode).param("name", "Môn thử").param("credits", "3")
                .param("department", "Khoa thử").param("prerequisite", ""))
            .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/mon-hoc"));
        mockMvc.perform(post("/sinh-vien").with(csrf())
                .param("studentCode", studentCode).param("fullName", "Sinh viên thử")
                .param("gender", "Khác").param("email", studentCode + "@example.com")
                .param("major", "Công nghệ thông tin").param("gpa", "0")
                .param("faculty", "Khoa thử").param("cohort", "K20")
                .param("address", "Địa chỉ thử").param("phone", "0900000000"))
            .andExpect(status().is3xxRedirection());

        int studentId = studentDao.findByKeyword(studentCode).get(0).getId();
        int subjectId = catalogDao.findSubjects().stream()
            .filter(subject -> subject.code().equals(subjectCode))
            .findFirst()
            .orElseThrow()
            .id();

        mockMvc.perform(post("/hoc-phi/dang-ky").with(csrf())
                .param("studentId", String.valueOf(studentId)).param("subjectId", String.valueOf(subjectId))
                .param("term", "2026-HK1"))
            .andExpect(status().is3xxRedirection());
        assertEquals(1_080_000L, operationsDao.findTuition().stream()
            .filter(summary -> summary.studentId() == studentId && summary.term().equals("2026-HK1"))
            .findFirst().orElseThrow().totalAmount());

        mockMvc.perform(post("/diem").with(csrf()).param("studentId", String.valueOf(studentId))
                .param("subjectId", String.valueOf(subjectId)).param("term", "2026-HK1")
                .param("attendanceScore", "8").param("midtermScore", "7")
                .param("finalScore", "9"))
            .andExpect(status().is3xxRedirection());
        mockMvc.perform(post("/diem-danh").with(csrf()).param("studentId", String.valueOf(studentId))
                .param("subjectId", String.valueOf(subjectId)).param("attendanceDate", "2026-11-28")
                .param("status", "PRESENT").param("note", ""))
            .andExpect(status().is3xxRedirection());
        mockMvc.perform(post("/hoc-phi").with(csrf()).param("studentId", String.valueOf(studentId))
                .param("term", "2026-HK1").param("amount", "360000")
                .param("paidAt", "2026-11-28").param("note", "Thanh toán thử"))
            .andExpect(status().is3xxRedirection());
        assertEquals(720_000L, operationsDao.findTuition().stream()
            .filter(summary -> summary.studentId() == studentId && summary.term().equals("2026-HK1"))
            .findFirst().orElseThrow().remainingAmount());
        mockMvc.perform(get("/bao-cao/xuat")).andExpect(status().isOk());
    }
}

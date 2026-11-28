package com.example.studentmanager;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest(properties = {
    "student-manager.database-url=jdbc:sqlite:target/test-management.db",
    "student-manager.bootstrap-admin-email="
})
@AutoConfigureMockMvc
class StudentPortalAccessTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private StudentDao studentDao;

    @BeforeEach
    void linkStudentProfileToTestAccount() {
        Student existingStudent = studentDao.findByEmail("student@example.com");
        if (existingStudent != null) {
            studentDao.delete(existingStudent.getId());
        }
        Student student = new Student();
        student.setStudentCode("PORTAL-TEST");
        student.setFullName("Sinh viên kiểm thử");
        student.setEmail("student@example.com");
        student.setMajor("Công nghệ thông tin");
        student.setGpa(0);
        studentDao.insert(student);
    }

    @Test
    @WithMockUser(username = "student@example.com", roles = "STUDENT")
    void studentIsRedirectedToPersonalPortalAndCannotOpenAdminViews() throws Exception {
        mockMvc.perform(get("/"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/sinh-vien/cua-toi"));
        mockMvc.perform(get("/sinh-vien/cua-toi"))
            .andExpect(status().isOk())
            .andExpect(view().name("student-portal"));
        mockMvc.perform(get("/tai-khoan")).andExpect(status().isForbidden());
        mockMvc.perform(get("/lop-hoc")).andExpect(status().isForbidden());
    }
}

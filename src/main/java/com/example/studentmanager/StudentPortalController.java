package com.example.studentmanager;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.security.Principal;

@Controller
public class StudentPortalController {
    private final StudentDao studentDao;
    private final AcademicOperationsDao operationsDao;

    public StudentPortalController(StudentDao studentDao, AcademicOperationsDao operationsDao) {
        this.studentDao = studentDao;
        this.operationsDao = operationsDao;
    }

    @GetMapping("/sinh-vien/cua-toi")
    public String portal(Principal principal, Model model) {
        Student student = studentDao.findByEmail(principal.getName());
        model.addAttribute("student", student);
        if (student != null) {
            model.addAttribute("grades", operationsDao.findGradesForStudent(student.getId()));
            model.addAttribute("attendanceSummaries",
                operationsDao.findAttendanceSummariesForStudent(student.getId()));
            model.addAttribute("tuitionSummaries", operationsDao.findTuitionForStudent(student.getId()));
        }
        return "student-portal";
    }
}

package com.example.studentmanager;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;

@Controller
public class StudentController {
    private final StudentDao dao;
    private final AcademicCatalogDao catalogDao;
    private final StudentPhotoStorage photoStorage;

    public StudentController(StudentDao dao, AcademicCatalogDao catalogDao, StudentPhotoStorage photoStorage) {
        this.dao = dao;
        this.catalogDao = catalogDao;
        this.photoStorage = photoStorage;
    }

    @GetMapping("/")
    public String index(@RequestParam(required = false) String keyword,
                        @RequestParam(required = false) Integer classId,
                        @RequestParam(required = false) String faculty,
                        Model model,
                        Principal principal) {
        if (principal instanceof Authentication authentication
            && authentication.getAuthorities().stream().anyMatch(authority -> "ROLE_STUDENT".equals(authority.getAuthority()))) {
            return "redirect:/sinh-vien/cua-toi";
        }
        return showIndex(keyword, classId, faculty, null, model, principal);
    }

    @GetMapping("/sinh-vien/{id}/sua")
    public String edit(@PathVariable int id,
                       @RequestParam(required = false) String keyword,
                       @RequestParam(required = false) Integer classId,
                       @RequestParam(required = false) String faculty,
                       Model model,
                       Principal principal) {
        Student student = dao.findById(id);
        if (student == null) {
            return "redirect:/";
        }
        return showIndex(keyword, classId, faculty, student, model, principal);
    }

    @PostMapping("/sinh-vien")
    public String save(Student student,
                       @RequestParam(required = false) MultipartFile avatar,
                       Model model,
                       Principal principal) {
        try {
            validate(student);
            if (student.getClassId() != null && catalogDao.findClassById(student.getClassId()) == null) {
                throw new IllegalArgumentException("Lớp được chọn không tồn tại.");
            }
            if (avatar != null && !avatar.isEmpty()) {
                student.setAvatarPath(photoStorage.store(avatar));
            } else if (student.getId() != null) {
                Student existing = dao.findById(student.getId());
                if (existing != null) {
                    student.setAvatarPath(existing.getAvatarPath());
                }
            }
            if (student.getId() == null) {
                dao.insert(student);
            } else {
                dao.update(student);
            }
        } catch (IllegalArgumentException exception) {
            model.addAttribute("errorMessage", exception.getMessage());
            return showIndex(null, null, null, student, model, principal);
        }
        return "redirect:/";
    }

    @PostMapping("/sinh-vien/{id}/xoa")
    public String delete(@PathVariable int id) {
        dao.delete(id);
        return "redirect:/";
    }

    private void validate(Student student) {
        if (student.getStudentCode() == null || student.getStudentCode().isBlank()
            || student.getFullName() == null || student.getFullName().isBlank()) {
            throw new IllegalArgumentException("Ma sinh vien va ho ten la bat buoc.");
        }
        if (student.getDateOfBirth() != null && !student.getDateOfBirth().isBlank()) {
            LocalDate.parse(student.getDateOfBirth());
        }
        if (!Double.isFinite(student.getGpa()) || student.getGpa() < 0 || student.getGpa() > 4) {
            throw new IllegalArgumentException("GPA phai nam trong khoang 0 den 4.");
        }
    }

    private void addStatistics(Model model, List<Student> students) {
        double averageGpa = students.stream()
            .mapToDouble(Student::getGpa)
            .average()
            .orElse(0);
        long studentCount = students.size();

        model.addAttribute("studentCount", studentCount);
        model.addAttribute("averageGpa", averageGpa);
    }

    private String showIndex(String keyword, Integer classId, String faculty, Student editingStudent,
                             Model model, Principal principal) {
        List<Student> students = dao.findByFilters(keyword, classId, faculty);
        model.addAttribute("students", students);
        model.addAttribute("keyword", keyword == null ? "" : keyword);
        model.addAttribute("classId", classId);
        model.addAttribute("faculty", faculty == null ? "" : faculty);
        model.addAttribute("classes", catalogDao.findClasses());
        model.addAttribute("faculties", dao.findFaculties());
        model.addAttribute("student", editingStudent == null ? new Student() : editingStudent);
        model.addAttribute("loggedInUser", principal.getName());
        model.addAttribute("isAdmin", principal instanceof Authentication authentication
            && authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority())));
        addStatistics(model, students);
        return "index";
    }
}

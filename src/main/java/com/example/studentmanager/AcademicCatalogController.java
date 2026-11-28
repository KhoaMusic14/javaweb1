package com.example.studentmanager;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AcademicCatalogController {
    private final AcademicCatalogDao catalogDao;

    public AcademicCatalogController(AcademicCatalogDao catalogDao) {
        this.catalogDao = catalogDao;
    }

    @GetMapping("/lop-hoc")
    public String classes(@RequestParam(required = false) Integer edit, Model model) {
        model.addAttribute("catalogType", "classes");
        model.addAttribute("classes", catalogDao.findClasses());
        model.addAttribute("editingClass", edit == null ? null : catalogDao.findClassById(edit));
        return "catalog";
    }

    @PostMapping("/lop-hoc")
    public String saveClass(@RequestParam(required = false) Integer id,
                            @RequestParam String code,
                            @RequestParam String name,
    @RequestParam(required = false) String homeroomTeacher,
    Model model,
    RedirectAttributes redirect) {
        if (code.isBlank() || name.isBlank()) {
            model.addAttribute("catalogType", "classes");
            model.addAttribute("classes", catalogDao.findClasses());
            model.addAttribute("errorMessage", "Mã lớp và tên lớp không được để trống.");
            model.addAttribute("editingClass", new AcademicClass(id, code, name, homeroomTeacher, 0));
            return "catalog";
        }
        try {
            catalogDao.saveClass(new AcademicClass(id, code, name, homeroomTeacher, 0));
        } catch (IllegalArgumentException exception) {
            redirect.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/lop-hoc";
    }

    @PostMapping("/lop-hoc/{id}/xoa")
    public String deleteClass(@PathVariable int id, RedirectAttributes redirect) {
        try {
            catalogDao.deleteClass(id);
        } catch (IllegalArgumentException exception) {
            redirect.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/lop-hoc";
    }

    @GetMapping("/mon-hoc")
    public String subjects(@RequestParam(required = false) Integer edit, Model model) {
        model.addAttribute("catalogType", "subjects");
        model.addAttribute("subjects", catalogDao.findSubjects());
        model.addAttribute("editingSubject", edit == null ? null : catalogDao.findSubjectById(edit));
        return "catalog";
    }

    @PostMapping("/mon-hoc")
    public String saveSubject(@RequestParam(required = false) Integer id,
                              @RequestParam String code,
                              @RequestParam String name,
                              @RequestParam int credits,
                              @RequestParam(required = false) String department,
                              @RequestParam(required = false) String prerequisite,
                              Model model,
                              RedirectAttributes redirect) {
        if (code.isBlank() || name.isBlank() || credits < 1) {
            model.addAttribute("catalogType", "subjects");
            model.addAttribute("subjects", catalogDao.findSubjects());
            model.addAttribute("errorMessage", "Mã, tên môn học và số tín chỉ hợp lệ là bắt buộc.");
            model.addAttribute("editingSubject", new Subject(id, code, name, credits, department, prerequisite));
            return "catalog";
        }
        try {
            catalogDao.saveSubject(new Subject(id, code, name, credits, department, prerequisite));
        } catch (IllegalArgumentException exception) {
            redirect.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/mon-hoc";
    }

    @PostMapping("/mon-hoc/{id}/xoa")
    public String deleteSubject(@PathVariable int id, RedirectAttributes redirect) {
        try {
            catalogDao.deleteSubject(id);
        } catch (IllegalArgumentException exception) {
            redirect.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/mon-hoc";
    }
}

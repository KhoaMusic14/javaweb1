package com.example.studentmanager;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
public class AcademicOperationsController {
    private final AcademicOperationsDao operationsDao;
    private final StudentDao studentDao;
    private final AcademicCatalogDao catalogDao;

    public AcademicOperationsController(AcademicOperationsDao operationsDao,
                                        StudentDao studentDao,
                                        AcademicCatalogDao catalogDao) {
        this.operationsDao = operationsDao;
        this.studentDao = studentDao;
        this.catalogDao = catalogDao;
    }

    @GetMapping("/diem")
    public String grades(Model model) {
        loadFormOptions(model, "grades");
        model.addAttribute("grades", operationsDao.findGrades());
        return "operations";
    }

    @PostMapping("/diem")
    public String saveGrade(@RequestParam int studentId,
                            @RequestParam int subjectId,
                            @RequestParam String term,
                            @RequestParam double attendanceScore,
                            @RequestParam double midtermScore,
                            @RequestParam double finalScore,
                            Model model) {
        if (term.isBlank() || !validScore(attendanceScore) || !validScore(midtermScore) || !validScore(finalScore)) {
            loadFormOptions(model, "grades");
            model.addAttribute("grades", operationsDao.findGrades());
            model.addAttribute("errorMessage", "Học kỳ không được để trống; mỗi điểm phải nằm trong khoảng 0 đến 10.");
            return "operations";
        }
        operationsDao.saveGrade(studentId, subjectId, term, attendanceScore, midtermScore, finalScore);
        return "redirect:/diem";
    }

    @GetMapping("/diem-danh")
    public String attendance(Model model) {
        loadFormOptions(model, "attendance");
        model.addAttribute("attendanceRecords", operationsDao.findAttendance());
        model.addAttribute("attendanceSummaries", operationsDao.findAttendanceSummaries());
        return "operations";
    }

    @PostMapping("/diem-danh")
    public String saveAttendance(@RequestParam int studentId,
                                 @RequestParam int subjectId,
                                 @RequestParam LocalDate attendanceDate,
                                 @RequestParam String status,
                                 @RequestParam(required = false) String note,
                                 Model model) {
        if (!List.of("PRESENT", "ABSENT", "LATE").contains(status)) {
            loadFormOptions(model, "attendance");
            model.addAttribute("attendanceRecords", operationsDao.findAttendance());
            model.addAttribute("attendanceSummaries", operationsDao.findAttendanceSummaries());
            model.addAttribute("errorMessage", "Trạng thái điểm danh không hợp lệ.");
            return "operations";
        }
        operationsDao.saveAttendance(studentId, subjectId, attendanceDate, status, note);
        return "redirect:/diem-danh";
    }

    @GetMapping("/hoc-phi")
    public String tuition(Model model) {
        loadFormOptions(model, "tuition");
        model.addAttribute("tuitionSummaries", operationsDao.findTuition());
        model.addAttribute("tuitionPayments", operationsDao.findTuitionPayments());
        model.addAttribute("tuitionPerCredit", operationsDao.tuitionPerCredit());
        model.addAttribute("today", LocalDate.now());
        return "operations";
    }

    @PostMapping("/hoc-phi/dang-ky")
    public String registerCourse(@RequestParam int studentId,
                                 @RequestParam int subjectId,
                                 @RequestParam String term,
                                 Model model) {
        if (term.isBlank()) {
            loadFormOptions(model, "tuition");
            model.addAttribute("tuitionSummaries", operationsDao.findTuition());
            model.addAttribute("tuitionPayments", operationsDao.findTuitionPayments());
            model.addAttribute("tuitionPerCredit", operationsDao.tuitionPerCredit());
            model.addAttribute("today", LocalDate.now());
            model.addAttribute("errorMessage", "Học kỳ không được để trống.");
            return "operations";
        }
        operationsDao.registerCourse(studentId, subjectId, term);
        return "redirect:/hoc-phi";
    }

    @PostMapping("/hoc-phi")
    public String addPayment(@RequestParam int studentId,
                             @RequestParam String term,
                             @RequestParam long amount,
                             @RequestParam LocalDate paidAt,
                             @RequestParam(required = false) String note,
                             Model model) {
        TuitionSummary summary = operationsDao.findTuition().stream()
            .filter(item -> item.studentId() == studentId && item.term().equals(term))
            .findFirst()
            .orElse(null);
        if (amount <= 0 || summary == null || amount > summary.remainingAmount()) {
            loadFormOptions(model, "tuition");
            model.addAttribute("tuitionSummaries", operationsDao.findTuition());
            model.addAttribute("tuitionPayments", operationsDao.findTuitionPayments());
            model.addAttribute("tuitionPerCredit", operationsDao.tuitionPerCredit());
            model.addAttribute("today", LocalDate.now());
            model.addAttribute("errorMessage", "Số tiền phải lớn hơn 0 và không vượt quá công nợ của sinh viên.");
            return "operations";
        }
        operationsDao.addTuitionPayment(studentId, term, amount, paidAt, note);
        return "redirect:/hoc-phi";
    }

    @GetMapping("/bao-cao")
    public String reports(Model model) {
        List<Student> students = studentDao.findAll();
        List<GradeRecord> grades = operationsDao.findGrades();
        Map<Integer, Double> studentAverages = grades.stream().collect(
            Collectors.groupingBy(GradeRecord::studentId, Collectors.averagingDouble(GradeRecord::average)));
        long passedCount = studentAverages.values().stream().filter(average -> average >= 5).count();
        long failedCount = studentAverages.size() - passedCount;
        List<AttendanceRecord> attendanceRecords = operationsDao.findAttendance();
        model.addAttribute("studentCount", students.size());
        model.addAttribute("classCount", catalogDao.findClasses().size());
        model.addAttribute("subjectCount", catalogDao.findSubjects().size());
        model.addAttribute("passedCount", passedCount);
        model.addAttribute("failedCount", failedCount);
        model.addAttribute("passedRate", studentAverages.isEmpty()
            ? 0 : passedCount * 100.0 / studentAverages.size());
        model.addAttribute("attendanceCount", attendanceRecords.size());
        model.addAttribute("absenceCount",
            attendanceRecords.stream().filter(record -> "ABSENT".equals(record.status())).count());
        model.addAttribute("grades", grades);
        return "operations";
    }

    @GetMapping("/bao-cao/xuat")
    public ResponseEntity<byte[]> exportGrades() {
        StringBuilder csv = new StringBuilder("\uFEFFMã sinh viên,Họ tên,Mã môn,Tên môn,Học kỳ,Chuyên cần,Giữa kỳ,Cuối kỳ,Trung bình,Xếp loại\r\n");
        for (GradeRecord grade : operationsDao.findGrades()) {
            csv.append(csv(grade.studentCode())).append(',')
                .append(csv(grade.studentName())).append(',')
                .append(csv(grade.subjectCode())).append(',')
                .append(csv(grade.subjectName())).append(',')
                .append(csv(grade.term())).append(',')
                .append(grade.attendanceScore()).append(',')
                .append(grade.midtermScore()).append(',')
                .append(grade.finalScore()).append(',')
                .append(String.format(java.util.Locale.ROOT, "%.2f", grade.average())).append(',')
                .append(csv(grade.classification())).append("\r\n");
        }
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"ket-qua-hoc-tap.csv\"")
            .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
            .body(csv.toString().getBytes(StandardCharsets.UTF_8));
    }

    @PostMapping("/diem/{studentId}/{subjectId}/{term}/xoa")
    public String deleteGrade(@PathVariable int studentId,
                              @PathVariable int subjectId,
                              @PathVariable String term) {
        operationsDao.deleteGrade(studentId, subjectId, term);
        return "redirect:/diem";
    }

    private boolean validScore(double score) {
        return Double.isFinite(score) && score >= 0 && score <= 10;
    }

    private String csv(String value) {
        if (value == null) {
            return "\"\"";
        }
        String safe = value.replace("\r", " ").replace("\n", " ");
        if (!safe.isEmpty() && "=+-@".indexOf(safe.charAt(0)) >= 0) {
            safe = "'" + safe;
        }
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }

    private void loadFormOptions(Model model, String operationType) {
        model.addAttribute("operationType", operationType);
        model.addAttribute("students", studentDao.findAll());
        model.addAttribute("subjects", catalogDao.findSubjects());
    }
}

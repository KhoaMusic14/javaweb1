package com.example.studentmanager;

import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;

import java.security.Principal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StudentControllerTest {
    @Test
    void homePageLoadsStudentManagementForSignedInUser() {
        StudentDao dao = mock(StudentDao.class);
        AcademicCatalogDao catalogDao = mock(AcademicCatalogDao.class);
        StudentPhotoStorage photoStorage = mock(StudentPhotoStorage.class);
        when(dao.findByFilters(null, null, null)).thenReturn(List.of());
        when(dao.findFaculties()).thenReturn(List.of());
        when(catalogDao.findClasses()).thenReturn(List.of());
        StudentController controller = new StudentController(dao, catalogDao, photoStorage);
        ExtendedModelMap model = new ExtendedModelMap();
        Principal principal = () -> "student@example.com";

        String view = controller.index(null, null, null, model, principal);

        assertEquals("index", view);
        assertEquals("student@example.com", model.get("loggedInUser"));
        verify(dao).findByFilters(null, null, null);
    }
}

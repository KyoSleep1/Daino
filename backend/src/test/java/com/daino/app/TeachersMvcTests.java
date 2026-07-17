package com.daino.app;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class TeachersMvcTests {
    @Autowired MockMvc mockMvc;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void addSecondTeacherWhenMissing() {
        Long count = jdbc.queryForObject("SELECT COUNT(*) FROM app_user WHERE id = 20", Long.class);
        if (count != null && count == 0) {
            jdbc.update("""
                    INSERT INTO app_user (id, full_name, email, password_hash, role)
                    VALUES (20, 'Profesora Adicional Prueba', 'adicional@upsin.edu.mx', 'hash', 'teacher')
                    """);
            jdbc.update("""
                    INSERT INTO teacher_profile (user_id, academic_area, biography, contact)
                    VALUES (20, 'Arquitectura', '', '')
                    """);
        }
    }

    @AfterEach
    void restoreSharedTeacherFixtures() {
        jdbc.update("UPDATE course_offering SET teacher_user_id = 2 WHERE id = 1");
        jdbc.update("UPDATE app_user SET full_name = 'Luis Garcia Lopez' WHERE id = 2");
        jdbc.update("""
                UPDATE teacher_profile
                   SET academic_area = 'Tecnologia', biography = NULL, contact = NULL
                 WHERE user_id = 2
                """);
    }

    @Test
    void teacherListAndDetailsAreRenderedWithAssignments() throws Exception {
        mockMvc.perform(get("/teachers").with(user("2023500378@upsin.edu.mx").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Luis Garcia Lopez")))
                .andExpect(content().string(containsString("Bases De Datos")))
                .andExpect(content().string(not(containsString("/bootstrap"))));

        mockMvc.perform(get("/teachers/2").with(user("2023500378@upsin.edu.mx").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Tecnologia")))
                .andExpect(content().string(containsString("Grupo")))
                .andExpect(content().string(containsString("May - August 2026")));
    }

    @Test
    void filtersAndMyTeachersAreResolvedByServerQueries() throws Exception {
        mockMvc.perform(get("/teachers").param("mine", "true")
                        .with(user("2023500378@upsin.edu.mx").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Luis Garcia Lopez")))
                .andExpect(content().string(not(containsString("Profesora Adicional Prueba"))));

        mockMvc.perform(get("/teachers").param("subjectId", "1").param("facultyId", "1")
                        .with(user("admin@upsin.edu.mx").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Luis Garcia Lopez")))
                .andExpect(content().string(not(containsString("Profesora Adicional Prueba"))));
    }

    @Test
    void teacherCanEditOwnProfileButNotAnotherProfile() throws Exception {
        mockMvc.perform(get("/teachers/20/edit")
                        .with(user("luis.garcia@upsin.edu.mx").roles("TEACHER")))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/teachers/2").with(csrf())
                        .with(user("luis.garcia@upsin.edu.mx").roles("TEACHER"))
                        .param("name", "Luis García López")
                        .param("academicArea", "Desarrollo de Software")
                        .param("biography", "Profesor de ingeniería de software.")
                        .param("contact", "Ext. 42"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/teachers/2"));

        mockMvc.perform(get("/teachers/2")
                        .with(user("luis.garcia@upsin.edu.mx").roles("TEACHER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Desarrollo de Software")))
                .andExpect(content().string(containsString("Ext. 42")));
    }

    @Test
    void administratorCanReassignAnOfferingAndStudentsCannot() throws Exception {
        mockMvc.perform(post("/admin/teachers/20/offerings").with(csrf())
                        .with(user("2023500378@upsin.edu.mx").roles("STUDENT"))
                        .param("offeringId", "1"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/admin/teachers/20/offerings").with(csrf())
                        .with(user("admin@upsin.edu.mx").roles("ADMIN"))
                        .param("offeringId", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/teachers/20"));

        Long teacherId = jdbc.queryForObject(
                "SELECT teacher_user_id FROM course_offering WHERE id = 1", Long.class);
        org.assertj.core.api.Assertions.assertThat(teacherId).isEqualTo(20L);
    }

    @Test
    void invalidTeacherProfileShowsFieldErrors() throws Exception {
        mockMvc.perform(post("/teachers/2").with(csrf())
                        .with(user("admin@upsin.edu.mx").roles("ADMIN"))
                        .param("name", "")
                        .param("academicArea", ""))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Escribe el nombre del profesor")))
                .andExpect(content().string(containsString("Indica el área académica")));
    }
}

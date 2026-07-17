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
class SubjectsMvcTests {
    @Autowired MockMvc mockMvc;
    @Autowired JdbcTemplate jdbc;

    @Test
    void subjectsAndDetailsAreRenderedOnTheServerWithRelatedTeacher() throws Exception {
        mockMvc.perform(get("/subjects").with(user("2023500378@upsin.edu.mx").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Bases De Datos")))
                .andExpect(content().string(containsString("BDD-1")))
                .andExpect(content().string(not(containsString("/bootstrap"))))
                .andExpect(content().string(not(containsString("render.js"))));

        mockMvc.perform(get("/subjects/1").with(user("2023500378@upsin.edu.mx").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Luis Garcia Lopez")))
                .andExpect(content().string(containsString("Grupo")));
    }

    @Test
    void mineFilterIsAppliedByTheBackend() throws Exception {
        jdbc.update("INSERT INTO subject (name, code, credits) VALUES ('Materia No Asignada', 'NO-MINE', 4)");

        mockMvc.perform(get("/subjects").param("mine", "true")
                        .with(user("2023500378@upsin.edu.mx").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Bases De Datos")))
                .andExpect(content().string(not(containsString("Materia No Asignada"))));
    }

    @Test
    void facultyFilterAndPaginationAreServerSide() throws Exception {
        for (int index = 1; index <= 13; index++) {
            jdbc.update("INSERT INTO subject (name, code, credits) VALUES (?, ?, 4)",
                    "Materia Paginada " + index, "PAGE-" + index);
        }

        mockMvc.perform(get("/subjects").param("q", "Materia Paginada").param("page", "2")
                        .with(user("admin@upsin.edu.mx").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Página <strong>2</strong>")))
                .andExpect(content().string(containsString("Materia Paginada")));

        mockMvc.perform(get("/subjects").param("facultyId", "2")
                        .with(user("admin@upsin.edu.mx").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Bases De Datos"))));
    }

    @Test
    void administratorsCanCreateAndEditWhileOtherRolesAreDenied() throws Exception {
        mockMvc.perform(get("/admin/subjects/new")
                        .with(user("2023500378@upsin.edu.mx").roles("STUDENT")))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/admin/subjects").with(csrf())
                        .with(user("admin@upsin.edu.mx").roles("ADMIN"))
                        .param("name", "Arquitectura de Software")
                        .param("code", "TI-900")
                        .param("credits", "8")
                        .param("description", "Diseño de sistemas"))
                .andExpect(status().is3xxRedirection());

        Long id = jdbc.queryForObject("SELECT id FROM subject WHERE code = 'TI-900'", Long.class);
        mockMvc.perform(post("/admin/subjects/{id}", id).with(csrf())
                        .with(user("admin@upsin.edu.mx").roles("ADMIN"))
                        .param("name", "Arquitectura de Software Aplicada")
                        .param("code", "TI-900")
                        .param("credits", "9")
                        .param("description", "Diseño aplicado")
                        .param("active", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/subjects/" + id));

        mockMvc.perform(get("/subjects/{id}", id)
                        .with(user("admin@upsin.edu.mx").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Arquitectura de Software Aplicada")));
    }

    @Test
    void invalidSubjectFormRendersFieldErrors() throws Exception {
        mockMvc.perform(post("/admin/subjects").with(csrf())
                        .with(user("admin@upsin.edu.mx").roles("ADMIN"))
                        .param("name", "")
                        .param("code", "")
                        .param("credits", "-1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Escribe el nombre de la materia")))
                .andExpect(content().string(containsString("Los créditos no pueden ser negativos")));
    }
}

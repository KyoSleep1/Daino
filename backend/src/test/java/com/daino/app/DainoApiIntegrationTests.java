package com.daino.app;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class DainoApiIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void registerVerifyAndLoginUseInMemoryUser() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "nombre":"Pedro Antonio Ruiz",
                          "correo":"pedro.ruiz@upsin.edu.mx",
                          "password":"Alumno123",
                          "confirmPassword":"Alumno123"
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("pending_verification"));

        mockMvc.perform(post("/api/auth/verify")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "correo":"pedro.ruiz@upsin.edu.mx",
                          "code":"12345"
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("alumno"));

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "correo":"pedro.ruiz@upsin.edu.mx",
                          "password":"Alumno123"
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.correo").value("pedro.ruiz@upsin.edu.mx"));
    }

    @Test
    void registrationRejectsNonInstitutionalEmail() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "nombre":"Laura Patricia Soto",
                          "correo":"laura@gmail.com",
                          "password":"Alumno123",
                          "confirmPassword":"Alumno123"
                        }
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("@upsin.edu.mx")));
    }

    @Test
    void studentCanEnrollInSubjectGroupAndCareerInMemory() throws Exception {
        mockMvc.perform(put("/api/students/1/subjects/9/enrollment")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "grupoId":6,
                          "carrera":"Tecnologías de la Información e Innovación Digital"
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.alumnoId").value(1))
                .andExpect(jsonPath("$.materiaId").value(9))
                .andExpect(jsonPath("$.grupoId").value(6));

        mockMvc.perform(get("/api/subjects")
                .param("mineOnly", "true")
                .param("alumnoId", "1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Internet De Las Cosas")));
    }

    @Test
    void professorEventsAreScopedToOwnedGroupsAndAllowAnyMinute() throws Exception {
        mockMvc.perform(post("/api/events")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "tipo":"evento",
                          "titulo":"Revisión Proyecto Integrador III",
                          "fecha":"2026-07-09",
                          "hora":"11:07",
                          "grupoId":7,
                          "salon":"B-204",
                          "actorId":2,
                          "actorRole":"profesor"
                        }
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.hora").value("11:07"))
                .andExpect(jsonPath("$.materiaId").value(14))
                .andExpect(jsonPath("$.profesorId").value(2))
                .andExpect(jsonPath("$.salon").value("B-204"));

        mockMvc.perform(get("/api/events")
                .param("role", "profesor")
                .param("userId", "2")
                .param("tipo", "evento"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Revisión Proyecto Integrador III")))
                .andExpect(content().string(not(containsString("Examen Programación Orientada"))));
    }

    @Test
    void professorCannotCreateEventInAnotherTeachersGroup() throws Exception {
        mockMvc.perform(post("/api/events")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "tipo":"evento",
                          "titulo":"Evento inválido",
                          "fecha":"2026-07-09",
                          "hora":"10:13",
                          "grupoId":6,
                          "salon":"A-101",
                          "actorId":2,
                          "actorRole":"profesor"
                        }
                        """))
                .andExpect(status().isForbidden());
    }

    @Test
    void notesAllowAnyMinute() throws Exception {
        mockMvc.perform(post("/api/notes")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "usuarioId":1,
                          "titulo":"Preparar exposición",
                          "fecha":"2026-07-12",
                          "hora":"14:37",
                          "info":"Revisar rúbrica y material."
                        }
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.hora").value("14:37"));
    }
}

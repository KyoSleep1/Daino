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
                          "name":"Pedro Antonio Ruiz",
                          "email":"pedro.ruiz@upsin.edu.mx",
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
                          "email":"pedro.ruiz@upsin.edu.mx",
                          "code":"12345"
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("student"));

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "email":"pedro.ruiz@upsin.edu.mx",
                          "password":"Alumno123"
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.email").value("pedro.ruiz@upsin.edu.mx"));
    }

    @Test
    void registrationRejectsNonInstitutionalEmail() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "name":"Laura Patricia Soto",
                          "email":"laura@gmail.com",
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
                          "groupId":6,
                          "career":"Tecnologías de la Información e Innovación Digital"
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentId").value(1))
                .andExpect(jsonPath("$.subjectId").value(9))
                .andExpect(jsonPath("$.groupId").value(6));

        mockMvc.perform(get("/api/subjects")
                .param("mineOnly", "true")
                .param("studentId", "1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Internet De Las Cosas")));
    }

    @Test
    void professorEventsAreScopedToOwnedGroupsAndAllowAnyMinute() throws Exception {
        mockMvc.perform(post("/api/events")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "type":"event",
                          "title":"Revisión Proyecto Integrador III",
                          "date":"2026-07-09",
                          "time":"11:07",
                          "groupId":7,
                          "room":"B-204",
                          "actorId":2,
                          "actorRole":"teacher"
                        }
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.time").value("11:07"))
                .andExpect(jsonPath("$.subjectId").value(14))
                .andExpect(jsonPath("$.teacherId").value(2))
                .andExpect(jsonPath("$.room").value("B-204"));

        mockMvc.perform(get("/api/events")
                .param("role", "teacher")
                .param("userId", "2")
                .param("type", "event"))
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
                          "type":"event",
                          "title":"Evento inválido",
                          "date":"2026-07-09",
                          "time":"10:13",
                          "groupId":6,
                          "room":"A-101",
                          "actorId":2,
                          "actorRole":"teacher"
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
                          "userId":1,
                          "title":"Preparar exposición",
                          "date":"2026-07-12",
                          "time":"14:37",
                          "info":"Revisar rúbrica y material."
                        }
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.time").value("14:37"));
    }
}

package com.daino.app;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import com.daino.app.model.Role;
import com.daino.app.model.User;
import com.daino.app.security.JwtService;

@SpringBootTest @AutoConfigureMockMvc @DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class DainoApiIntegrationTests {
    @Autowired MockMvc mockMvc;
    @Autowired JwtService jwt;
    @Autowired JdbcTemplate jdbc;

    @Test void registerVerifyAndLoginUseNumericStudentNumberAndFacultyGroup() throws Exception {
        mockMvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                {"name":"Pedro Antonio Ruiz","email":"2023999999@upsin.edu.mx","password":"Alumno123","confirmPassword":"Alumno123","facultyId":1,"groupId":1}
                """)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("pending_verification"));
        String code = jdbc.queryForObject(
                "SELECT verification_code FROM pending_registration WHERE email = ?",
                String.class, "2023999999@upsin.edu.mx");
        mockMvc.perform(post("/auth/verify").contentType(MediaType.APPLICATION_JSON).content("""
                {"email":"2023999999@upsin.edu.mx","code":"%s"}
                """.formatted(code)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.user.studentNumber").value("2023999999"));
        mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                {"email":"2023999999@upsin.edu.mx","password":"Alumno123"}
                """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("student"));
    }

    @Test void registrationRejectsNonNumericStudentEmailAndWrongFacultyGroup() throws Exception {
        mockMvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                {"name":"Laura Patricia Soto","email":"laura.soto@upsin.edu.mx","password":"Alumno123","confirmPassword":"Alumno123","facultyId":1,"groupId":1}
                """)).andExpect(status().isBadRequest()).andExpect(content().string(containsString("matrícula")));
        mockMvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                {"name":"Laura Patricia Soto","email":"2023111111@upsin.edu.mx","password":"Alumno123","confirmPassword":"Alumno123","facultyId":1,"groupId":3}
                """)).andExpect(status().isBadRequest()).andExpect(content().string(containsString("no pertenece")));
    }

    @Test void groupsUseTermThenSectionFormat() throws Exception {
        mockMvc.perform(get("/api/faculties/1/groups").header(HttpHeaders.AUTHORIZATION, token(1, Role.admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].group").value("1-1"))
                .andExpect(jsonPath("$[1].group").value("3-1"));
    }

    @Test void adminCannotCreateDuplicateCourseOfferingAndStudentOnlySeesOwnOfferings() throws Exception {
        mockMvc.perform(post("/course-offerings").header(HttpHeaders.AUTHORIZATION, token(1, Role.admin)).contentType(MediaType.APPLICATION_JSON).content("""
                {"facultyId":1,"groupId":2,"periodId":1,"subjectId":1,"teacherId":2}
                """))
                .andExpect(status().isConflict());
        mockMvc.perform(get("/course-offerings").header(HttpHeaders.AUTHORIZATION, token(3, Role.student)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].subject").value("Bases De Datos"));
    }

    @Test void notificationsExpandGroupTargetAndNotesRemainPersonal() throws Exception {
        mockMvc.perform(post("/api/notifications").header(HttpHeaders.AUTHORIZATION, token(1, Role.admin)).contentType(MediaType.APPLICATION_JSON).content("""
                {"title":"Horario publicado","message":"Ya esta disponible.","type":"system","targets":[{"type":"group","value":"2"}]}
                """)).andExpect(status().isCreated());
        mockMvc.perform(get("/api/notifications").header(HttpHeaders.AUTHORIZATION, token(3, Role.student)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].subject").value("Horario publicado"));
        mockMvc.perform(post("/api/notes").header(HttpHeaders.AUTHORIZATION, token(3, Role.student)).contentType(MediaType.APPLICATION_JSON).content("""
                {"title":"Preparar exposicion","date":"2026-07-12","time":"14:37","info":"Revisar rubrica"}
                """))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.time").value("14:37"));
    }

    @Test void adminIsExcludedFromUserManagementAndRegistrationSettingIsReal() throws Exception {
        mockMvc.perform(get("/api/users").header(HttpHeaders.AUTHORIZATION, token(1, Role.admin)))
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.not(containsString("admin@upsin.edu.mx"))));
        mockMvc.perform(patch("/api/settings").header(HttpHeaders.AUTHORIZATION, token(1, Role.admin))
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"registrationEnabled":false}
                        """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.registrationEnabled").value(false));
        mockMvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                {"name":"Mario Alberto Ruiz","email":"2023222222@upsin.edu.mx","password":"Alumno123","confirmPassword":"Alumno123","facultyId":1,"groupId":1}
                """)).andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/settings").header(HttpHeaders.AUTHORIZATION, token(1, Role.admin))
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"registrationEnabled":true}
                        """))
                .andExpect(status().isOk());
    }

    private String token(long id, Role role) { return "Bearer " + jwt.issue(new User(id, "Usuario de Prueba Uno", "prueba@upsin.edu.mx", "", role, null, null, null, null, true)); }
}

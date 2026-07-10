package com.daino.app;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThan;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import com.daino.app.domain.Role;
import com.daino.app.domain.User;
import com.daino.app.security.JwtService;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class DainoApiIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwt;

    @Test
    void registerVerifyAndLoginPersistUserInDatabase() throws Exception {
        mockMvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "name":"Pedro Antonio Ruiz",
                          "email":"pedro.ruiz@upsin.edu.mx",
                          "password":"Alumno123",
                          "confirmPassword":"Alumno123",
                          "groupId":1
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("pending_verification"));

        mockMvc.perform(post("/auth/verify")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "email":"pedro.ruiz@upsin.edu.mx",
                          "code":"12345"
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("student"));

        mockMvc.perform(post("/auth/login")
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
        mockMvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "name":"Laura Patricia Soto",
                          "email":"laura@gmail.com",
                          "password":"Alumno123",
                          "confirmPassword":"Alumno123",
                          "groupId":1
                        }
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("@upsin.edu.mx")));
    }

    @Test
    void subjectSelfEnrollmentRouteIsRemovedAndAdminCanChangeStudentGroup() throws Exception {
        mockMvc.perform(put("/students/1/subjects/9/enrollment")
                .header(HttpHeaders.AUTHORIZATION, token(6, Role.admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "groupId":6,
                          "career":"Tecnologías de la Información e Innovación Digital"
                        }
                        """))
                .andExpect(status().isNotFound());

        mockMvc.perform(patch("/users/1/group")
                .header(HttpHeaders.AUTHORIZATION, token(6, Role.admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "groupId":6
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentId").value(1))
                .andExpect(jsonPath("$.groupId").value(6));

        mockMvc.perform(get("/subjects")
                .header(HttpHeaders.AUTHORIZATION, token(1, Role.student))
                .param("mineOnly", "true")
                .param("studentId", "1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Internet De Las Cosas")));
    }

    @Test
    void adminUploadsOfficialPdfIntoStructuredGroupCalendarSlots() throws Exception {
        Path officialPdf = Path.of("/Users/sr/Downloads/horarioay26 (1).pdf");
        assumeTrue(Files.exists(officialPdf), "official sample PDF is only available on the development machine");

        MockMultipartFile file = new MockMultipartFile("file", "horarioay26.pdf", "application/pdf",
                Files.readAllBytes(officialPdf));

        mockMvc.perform(multipart("/groups/1/calendar")
                .file(file)
                .header(HttpHeaders.AUTHORIZATION, token(6, Role.admin)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.groupId").value(1))
                .andExpect(jsonPath("$.officialGroup").value("TIID3-1"))
                .andExpect(jsonPath("$.slots.length()").value(greaterThan(20)))
                .andExpect(content().string(containsString("E-POAO-1")));
    }

    @Test
    void notesAllowAnyMinute() throws Exception {
        mockMvc.perform(post("/notes")
                .header(HttpHeaders.AUTHORIZATION, token(1, Role.student))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "title":"Preparar exposición",
                          "date":"2026-07-12",
                          "time":"14:37",
                          "info":"Revisar rúbrica y material."
                        }
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.time").value("14:37"));
    }

    @Test
    void anonymousCallerCannotManageSubjects() throws Exception {
        mockMvc.perform(post("/subjects")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name":"Materia privada","code":"PRI-1","career":"Administración","term":1,"credits":6}
                        """))
                .andExpect(status().isUnauthorized());
    }

    private String token(long id, Role role) {
        return "Bearer " + jwt.issue(new User(id, "Usuario de Prueba Uno", "prueba@upsin.edu.mx", "", role,
                null, null, null, null, true));
    }
}

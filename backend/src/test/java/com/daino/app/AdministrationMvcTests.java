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

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class AdministrationMvcTests {
    private static final String ADMIN_EMAIL = "admin.phase7@upsin.edu.mx";
    @Autowired MockMvc mockMvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder passwords;

    @Test
    void adminPagesAreServerRenderedAndRestricted() throws Exception {
        ensureAdministrator();
        mockMvc.perform(get("/admin/users").with(user(ADMIN_EMAIL).roles("ADMIN")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Administrador Sistema Daino")));
        mockMvc.perform(get("/admin/faculties").with(user(ADMIN_EMAIL).roles("ADMIN")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("TIID")));
        mockMvc.perform(get("/admin/settings").with(user(ADMIN_EMAIL).roles("ADMIN")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Registro abierto")));
        mockMvc.perform(get("/admin/users").with(user("2023500378@upsin.edu.mx").roles("STUDENT")))
                .andExpect(status().isForbidden());
    }

    @Test
    void userLifecycleRejectsRoleChangesAndUnsafeSelfManagement() throws Exception {
        ensureAdministrator();
        String email = "2023999900@upsin.edu.mx";
        mockMvc.perform(post("/admin/users").with(csrf()).with(user(ADMIN_EMAIL).roles("ADMIN"))
                        .param("name", "Alumno Administrativo Prueba").param("email", email)
                        .param("role", "STUDENT").param("facultyId", "1").param("groupId", "2")
                        .param("password", "Alumno123"))
                .andExpect(status().is3xxRedirection());
        Long id = jdbc.queryForObject("SELECT id FROM app_user WHERE email = ?", Long.class, email);

        mockMvc.perform(post("/admin/users/{id}", id).with(csrf()).with(user(ADMIN_EMAIL).roles("ADMIN"))
                        .param("name", "Alumno Administrativo Prueba").param("email", email)
                        .param("role", "TEACHER").param("academicArea", "Software").param("active", "true"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No se puede cambiar el rol")));

        mockMvc.perform(post("/admin/users/{id}", id).with(csrf()).with(user(ADMIN_EMAIL).roles("ADMIN"))
                        .param("name", "Alumno Administrativo Prueba").param("email", email)
                        .param("role", "STUDENT").param("facultyId", "1").param("groupId", "2")
                        .param("_active", "on"))
                .andExpect(status().is3xxRedirection());
        Boolean active = jdbc.queryForObject("SELECT active FROM app_user WHERE id = ?", Boolean.class, id);
        org.assertj.core.api.Assertions.assertThat(active).isFalse();

        mockMvc.perform(post("/admin/users/30").with(csrf()).with(user(ADMIN_EMAIL).roles("ADMIN"))
                        .param("name", "Administrador Fase Siete").param("email", ADMIN_EMAIL)
                        .param("role", "ADMIN").param("active", "true"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Mi cuenta")));

        mockMvc.perform(post("/admin/users/{id}/delete", id).with(csrf())
                        .with(user(ADMIN_EMAIL).roles("ADMIN")))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/admin/users"));
    }

    @Test
    void facultyCreationGeneratesFortyFiveGroupsAndCanDeactivate() throws Exception {
        ensureAdministrator();
        mockMvc.perform(post("/admin/faculties").with(csrf()).with(user(ADMIN_EMAIL).roles("ADMIN"))
                        .param("name", "Facultad de Pruebas de Calidad").param("acronym", "QA"))
                .andExpect(status().is3xxRedirection());
        Long id = jdbc.queryForObject("SELECT id FROM faculty WHERE acronym = 'QA'", Long.class);
        Long groups = jdbc.queryForObject("SELECT COUNT(*) FROM student_group WHERE faculty_id = ?", Long.class, id);
        org.assertj.core.api.Assertions.assertThat(groups).isEqualTo(45L);
        mockMvc.perform(post("/admin/faculties/{id}", id).with(csrf()).with(user(ADMIN_EMAIL).roles("ADMIN"))
                        .param("name", "Facultad de Pruebas de Calidad").param("acronym", "QA")
                        .param("_active", "on"))
                .andExpect(status().is3xxRedirection());
        org.assertj.core.api.Assertions.assertThat(jdbc.queryForObject(
                "SELECT active FROM faculty WHERE id = ?", Boolean.class, id)).isFalse();
    }

    @Test
    void settingsAndProfileWritesAreValidatedOnTheServer() throws Exception {
        ensureAdministrator();
        mockMvc.perform(post("/admin/settings").with(csrf()).with(user(ADMIN_EMAIL).roles("ADMIN")))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/admin/settings"));
        org.assertj.core.api.Assertions.assertThat(jdbc.queryForObject("""
                SELECT setting_value FROM app_setting WHERE setting_key='student_self_registration_enabled'
                """, String.class)).isEqualTo("false");

        mockMvc.perform(get("/profile").with(user(ADMIN_EMAIL).roles("ADMIN")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Mi cuenta")))
                .andExpect(content().string(not(containsString(passwords.encode("Secret123")))));
        mockMvc.perform(post("/profile").with(csrf()).with(user(ADMIN_EMAIL).roles("ADMIN"))
                        .param("name", "Administrador Fase Siete Actualizado"))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(post("/profile/password").with(csrf()).with(user(ADMIN_EMAIL).roles("ADMIN"))
                        .param("currentPassword", "incorrecta").param("password", "NuevaClave123")
                        .param("confirmation", "NuevaClave123"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("no es correcta")));
        mockMvc.perform(post("/profile/password").with(csrf()).with(user(ADMIN_EMAIL).roles("ADMIN"))
                        .param("currentPassword", "Secret123").param("password", "NuevaClave123")
                        .param("confirmation", "NuevaClave123"))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/profile"));
    }

    private void ensureAdministrator() {
        Long count = jdbc.queryForObject("SELECT COUNT(*) FROM app_user WHERE id = 30", Long.class);
        if (count != null && count == 0) {
            jdbc.update("INSERT INTO app_user (id,full_name,email,password_hash,role) VALUES (30,?,?,?,'admin')",
                    "Administrador Fase Siete", ADMIN_EMAIL, passwords.encode("Secret123"));
            jdbc.update("INSERT INTO admin_profile (user_id) VALUES (30)");
        }
    }
}

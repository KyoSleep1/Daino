package com.daino.app;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "daino.auth.mail-enabled=false")
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class WebAuthenticationMailDisabledTests {

  @Autowired
  MockMvc mockMvc;
  @Autowired
  JdbcTemplate jdbc;
  @Autowired
  PasswordEncoder passwords;

  @Test
  void registrationAcceptsAnyNonEmptyCodeWhenMailIsDisabled() throws Exception {
    String email = "2023666666@upsin.edu.mx";

    mockMvc.perform(post("/register").with(csrf())
            .param("name", "Alumno Sin Correo")
            .param("email", email)
            .param("facultyId", "1")
            .param("groupId", "1")
            .param("password", "Alumno123")
            .param("confirmPassword", "Alumno123"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrlPattern("/verification?email=**"));

    mockMvc.perform(post("/verification").with(csrf())
            .param("email", email)
            .param("code", "cualquier-codigo"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/login"));
  }

  @Test
  void recoveryAcceptsAnyNonEmptyCodeWhenMailIsDisabled() throws Exception {
    String email = "recuperacion.sin.correo@upsin.edu.mx";
    jdbc.update(
        "INSERT INTO app_user (full_name, email, password_hash, role) VALUES (?, ?, ?, 'ADMIN')",
        "Usuario Recuperación Sin Correo", email, passwords.encode("Anterior123"));

    mockMvc.perform(post("/recover-password").with(csrf()).param("email", email))
        .andExpect(status().is3xxRedirection());

    mockMvc.perform(post("/reset-password").with(csrf())
            .param("email", email)
            .param("code", "otro-codigo")
            .param("password", "NuevaClave123")
            .param("confirmPassword", "NuevaClave123"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/login"));

    mockMvc.perform(post("/login").with(csrf())
            .param("email", email)
            .param("password", "NuevaClave123"))
        .andExpect(status().is3xxRedirection());
  }

  @Test
  void verificationPageExplainsTheDisabledMailMode() throws Exception {
    mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(
            "/verification"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString(
            "El correo está desactivado. Escribe cualquier código para continuar.")));
  }
}

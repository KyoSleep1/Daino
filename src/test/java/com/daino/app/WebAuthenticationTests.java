package com.daino.app;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.HttpSession;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest(properties = "daino.auth.mail-enabled=true")
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class WebAuthenticationTests {

  private static final String GENERIC_RECOVERY_MESSAGE =
      "Si el correo está registrado, recibirás un código para restablecer tu contraseña.";

  @Autowired
  MockMvc mockMvc;
  @Autowired
  JdbcTemplate jdbc;
  @Autowired
  PasswordEncoder passwords;

  @MockitoBean
  JavaMailSender mailSender;

  @Test
  void publicPagesRenderWithCsrfAndPrivatePagesRedirectToLogin() throws Exception {
    mockMvc.perform(get("/login"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("Inicia sesión para continuar")))
        .andExpect(content().string(containsString("/js/auth.js")))
        .andExpect(content().string(containsString("name=\"_csrf\"")));
    mockMvc.perform(get("/register"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("Crear cuenta")))
        .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Cuatrimestre"))))
        .andExpect(result -> {
          var labels = java.util.regex.Pattern.compile("Grupo [1-9]-[1-5]")
              .matcher(result.getResponse().getContentAsString()).results()
              .map(java.util.regex.MatchResult::group)
              .toList();
          org.assertj.core.api.Assertions.assertThat(labels)
              .hasSize(45)
              .doesNotHaveDuplicates()
              .contains("Grupo 1-1", "Grupo 9-5");
        });
    mockMvc.perform(get("/"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/login"));
    mockMvc.perform(post("/register"))
        .andExpect(status().isForbidden());
  }

  @Test
  void loginCreatesASessionAndLogoutRequiresPostWithCsrf() throws Exception {
    String email = "sesion.web@upsin.edu.mx";
    insertUser(email, "Sesion123");

    MvcResult login = mockMvc.perform(post("/login").with(csrf())
            .param("email", email)
            .param("password", "Sesion123"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/"))
        .andExpect(authenticated().withUsername(email))
        .andReturn();
    HttpSession session = login.getRequest().getSession(false);

    mockMvc.perform(get("/").session((org.springframework.mock.web.MockHttpSession) session))
        .andExpect(status().isOk());
    mockMvc.perform(post("/logout").session((org.springframework.mock.web.MockHttpSession) session))
        .andExpect(status().isForbidden());
    mockMvc.perform(post("/logout").with(csrf())
            .session((org.springframework.mock.web.MockHttpSession) session))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/login?logout"))
        .andExpect(unauthenticated());
  }

  @Test
  void failedLoginKeepsTheEmailButNeverRepopulatesThePassword() throws Exception {
    String email = "fallo.login@upsin.edu.mx";
    insertUser(email, "Correcta123");

    MvcResult failedLogin = mockMvc.perform(post("/login").with(csrf())
            .param("email", email)
            .param("password", "Incorrecta123"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/login?error"))
        .andReturn();

    mockMvc.perform(get("/login?error").session(
            (org.springframework.mock.web.MockHttpSession) failedLogin.getRequest()
                .getSession(false)))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("value=\"" + email + "\"")))
        .andExpect(content().string(org.hamcrest.Matchers.not(
            containsString("Incorrecta123"))));
  }

  @Test
  void registrationCodeIsCheckedAndConsumedOnce() throws Exception {
    String email = "2023444444@upsin.edu.mx";
    register(email);
    String code = registrationCode(email);

    mockMvc.perform(post("/verification").with(csrf())
            .param("email", email)
            .param("code", differentCode(code)))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("no es válido o ya expiró")));
    mockMvc.perform(post("/verification").with(csrf())
            .param("email", email)
            .param("code", code))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/login"));
    mockMvc.perform(post("/verification").with(csrf())
            .param("email", email)
            .param("code", code))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("no es válido o ya expiró")));

    Long count = jdbc.queryForObject("SELECT COUNT(*) FROM app_user WHERE email = ?", Long.class,
        email);
    org.assertj.core.api.Assertions.assertThat(count).isEqualTo(1L);
  }

  @Test
  void registrationResolvesARepeatedGroupLabelWithinTheSelectedFaculty() throws Exception {
    String email = "2023666666@upsin.edu.mx";

    mockMvc.perform(post("/register").with(csrf())
            .param("name", "Alumno Segunda Facultad")
            .param("email", email)
            .param("facultyId", "2")
            .param("group", "1-1")
            .param("password", "Alumno123")
            .param("confirmPassword", "Alumno123"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrlPattern("/verification?email=**"));

    Long groupId = jdbc.queryForObject(
        "SELECT student_group_id FROM pending_registration WHERE email = ?", Long.class, email);
    org.assertj.core.api.Assertions.assertThat(groupId).isEqualTo(3L);
  }

  @Test
  void expiredRegistrationCodeCannotCreateAnAccount() throws Exception {
    String email = "2023555555@upsin.edu.mx";
    register(email);
    String code = registrationCode(email);
    jdbc.update("UPDATE pending_registration SET expires_at = ? WHERE email = ?",
        LocalDateTime.now().minusMinutes(1), email);

    mockMvc.perform(post("/verification").with(csrf())
            .param("email", email)
            .param("code", code))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("no es válido o ya expiró")));
    Long count = jdbc.queryForObject("SELECT COUNT(*) FROM app_user WHERE email = ?", Long.class,
        email);
    org.assertj.core.api.Assertions.assertThat(count).isZero();
  }

  @Test
  void recoveryDoesNotRevealAccountsAndCodeCanOnlyBeUsedOnce() throws Exception {
    String email = "recuperacion.web@upsin.edu.mx";
    insertUser(email, "Anterior123");

    requestRecovery(email);
    requestRecovery("inexistente@upsin.edu.mx");
    String code = jdbc.queryForObject("""
        SELECT pr.verification_code
          FROM password_recovery_request pr
          JOIN app_user u ON u.id = pr.user_id
         WHERE u.email = ? AND pr.used_at IS NULL
        """, String.class, email);
    org.assertj.core.api.Assertions.assertThat(code).matches("[0-9]{5}");

    mockMvc.perform(post("/reset-password").with(csrf())
            .param("email", email)
            .param("code", code)
            .param("password", "NuevaClave123")
            .param("confirmPassword", "NuevaClave123"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/login"));
    mockMvc.perform(post("/reset-password").with(csrf())
            .param("email", email)
            .param("code", code)
            .param("password", "OtraClave123")
            .param("confirmPassword", "OtraClave123"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("no es válido o ya expiró")));
    mockMvc.perform(post("/login").with(csrf())
            .param("email", email)
            .param("password", "NuevaClave123"))
        .andExpect(authenticated().withUsername(email));
  }

  @Test
  void expiredRecoveryCodeIsRejected() throws Exception {
    String email = "recuperacion.expirada@upsin.edu.mx";
    insertUser(email, "Anterior123");
    requestRecovery(email);
    String code = jdbc.queryForObject("""
        SELECT pr.verification_code
          FROM password_recovery_request pr
          JOIN app_user u ON u.id = pr.user_id
         WHERE u.email = ? AND pr.used_at IS NULL
        """, String.class, email);
    jdbc.update("""
        UPDATE password_recovery_request
           SET expires_at = ?
         WHERE user_id = (SELECT id FROM app_user WHERE email = ?) AND used_at IS NULL
        """, LocalDateTime.now().minusMinutes(1), email);

    mockMvc.perform(post("/reset-password").with(csrf())
            .param("email", email)
            .param("code", code)
            .param("password", "NuevaClave123")
            .param("confirmPassword", "NuevaClave123"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("no es válido o ya expiró")));
  }

  private void register(String email) throws Exception {
    mockMvc.perform(post("/register").with(csrf())
            .param("name", "Alumno Registro Web")
            .param("email", email)
            .param("facultyId", "1")
            .param("group", "1-1")
            .param("password", "Alumno123")
            .param("confirmPassword", "Alumno123"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrlPattern("/verification?email=**"));
  }

  private void requestRecovery(String email) throws Exception {
    mockMvc.perform(post("/recover-password").with(csrf()).param("email", email))
        .andExpect(status().is3xxRedirection())
        .andExpect(flash().attribute("infoMessage", GENERIC_RECOVERY_MESSAGE));
  }

  private String registrationCode(String email) {
    return jdbc.queryForObject("SELECT verification_code FROM pending_registration WHERE email = ?",
        String.class, email);
  }

  private void insertUser(String email, String password) {
    jdbc.update(
        "INSERT INTO app_user (full_name, email, password_hash, role) VALUES (?, ?, ?, 'ADMIN')",
        "Usuario Sesión Web", email, passwords.encode(password));
  }

  private String differentCode(String code) {
    return code.equals("00000") ? "00001" : "00000";
  }
}

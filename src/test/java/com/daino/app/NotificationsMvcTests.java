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
class NotificationsMvcTests {

  @Autowired
  MockMvc mockMvc;
  @Autowired
  JdbcTemplate jdbc;

  @Test
  void individualNotificationIsPrivateAndReadOnlyChangesThroughPost() throws Exception {
    create("Aviso privado del alumno", "user", "userId", "3");
    Long id = jdbc.queryForObject(
        "SELECT id FROM notification WHERE title='Aviso privado del alumno'", Long.class);

    mockMvc.perform(get("/notifications").with(user("2023500378@upsin.edu.mx").roles("STUDENT")))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("Aviso privado del alumno")));
    mockMvc.perform(get("/notifications").with(user("luis.garcia@upsin.edu.mx").roles("TEACHER")))
        .andExpect(status().isOk())
        .andExpect(content().string(not(containsString("Aviso privado del alumno"))));
    mockMvc.perform(
            get("/notifications/{id}", id).with(user("luis.garcia@upsin.edu.mx").roles("TEACHER")))
        .andExpect(status().isNotFound());

    mockMvc.perform(
            get("/notifications/{id}", id).with(user("2023500378@upsin.edu.mx").roles("STUDENT")))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("Marcar como leída")));
    org.assertj.core.api.Assertions.assertThat(jdbc.queryForObject(
        "SELECT read_at FROM notification_recipient WHERE notification_id=? AND user_id=3",
        java.time.LocalDateTime.class, id)).isNull();
    mockMvc.perform(post("/notifications/{id}/read", id).with(csrf())
            .with(user("2023500378@upsin.edu.mx").roles("STUDENT")))
        .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/notifications/" + id));
    org.assertj.core.api.Assertions.assertThat(jdbc.queryForObject(
        "SELECT read_at FROM notification_recipient WHERE notification_id=? AND user_id=3",
        java.time.LocalDateTime.class, id)).isNotNull();
  }

  @Test
  void roleAndGroupRecipientsAreExpandedByTheBackend() throws Exception {
    create("Aviso para profesores", "role", "roleValue", "TEACHER");
    Long roleId = jdbc.queryForObject(
        "SELECT id FROM notification WHERE title='Aviso para profesores'", Long.class);
    org.assertj.core.api.Assertions.assertThat(jdbc.queryForObject(
        "SELECT type FROM notification WHERE id=?", String.class, roleId)).isEqualTo("academic");
    org.assertj.core.api.Assertions.assertThat(
        jdbc.queryForObject("SELECT COUNT(*) FROM notification_recipient WHERE notification_id=?",
            Long.class, roleId)).isEqualTo(1L);
    create("Aviso para grupo", "group", "groupId", "2");
    Long groupId = jdbc.queryForObject("SELECT id FROM notification WHERE title='Aviso para grupo'",
        Long.class);
    org.assertj.core.api.Assertions.assertThat(
        jdbc.queryForObject("SELECT COUNT(*) FROM notification_recipient WHERE notification_id=?",
            Long.class, groupId)).isEqualTo(1L);
  }

  @Test
  void badgeAndMarkAllUseServerUnreadCountAndAdminFormIsRestricted() throws Exception {
    create("Aviso para contador", "user", "userId", "3");
    mockMvc.perform(get("/home").with(user("2023500378@upsin.edu.mx").roles("STUDENT")))
        .andExpect(status().isOk()).andExpect(content().string(containsString("class=\"dot\"")));
    mockMvc.perform(post("/notifications/read-all").with(csrf())
            .with(user("2023500378@upsin.edu.mx").roles("STUDENT")))
        .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/notifications"));
    org.assertj.core.api.Assertions.assertThat(jdbc.queryForObject(
        "SELECT COUNT(*) FROM notification_recipient WHERE user_id=3 AND read_at IS NULL",
        Long.class)).isZero();
    mockMvc.perform(
            get("/admin/notifications/new").with(user("2023500378@upsin.edu.mx").roles("STUDENT")))
        .andExpect(status().isForbidden());
  }

  @Test
  void notificationFormAndDetailsUseTheRequestedTypesAndSpanishLabels() throws Exception {
    mockMvc.perform(
            get("/notifications/new").with(user("admin@upsin.edu.mx").roles("ADMIN")))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("value=\"urgent\">Urgente")))
        .andExpect(content().string(
            containsString("value=\"general\" selected=\"selected\">Normal")))
        .andExpect(content().string(containsString("value=\"academic\">Avisos")));

    mockMvc.perform(
            post("/admin/notifications").with(csrf())
                .with(user("admin@upsin.edu.mx").roles("ADMIN"))
                .param("title", "Aviso urgente visual")
                .param("message", "Mensaje urgente de prueba")
                .param("type", "urgent").param("targetType", "user").param("userId", "3"))
        .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/notifications"));
    Long id = jdbc.queryForObject(
        "SELECT id FROM notification WHERE title='Aviso urgente visual'", Long.class);

    mockMvc.perform(
            get("/notifications/{id}", id)
                .with(user("2023500378@upsin.edu.mx").roles("STUDENT")))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("Urgente")));
    org.assertj.core.api.Assertions.assertThat(jdbc.queryForObject(
        "SELECT type FROM notification WHERE id=?", String.class, id)).isEqualTo("urgent");
  }

  @Test
  void teachersCanPublishToEveryoneOrOnlyTheirAssignedGroups() throws Exception {
    mockMvc.perform(post("/notifications").with(csrf())
            .with(user("luis.garcia@upsin.edu.mx").roles("TEACHER"))
            .param("title", "Aviso normal del profesor")
            .param("message", "Mensaje dirigido a toda la comunidad")
            .param("type", "general").param("targetType", "all"))
        .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/notifications"));

    mockMvc.perform(post("/notifications").with(csrf())
            .with(user("luis.garcia@upsin.edu.mx").roles("TEACHER"))
            .param("title", "Aviso para mi grupo")
            .param("message", "Mensaje dirigido al grupo asignado")
            .param("type", "academic").param("targetType", "group").param("groupId", "2"))
        .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/notifications"));

    mockMvc.perform(post("/notifications").with(csrf())
            .with(user("luis.garcia@upsin.edu.mx").roles("TEACHER"))
            .param("title", "Aviso para grupo ajeno")
            .param("message", "Este aviso debe rechazarse")
            .param("type", "academic").param("targetType", "group").param("groupId", "3"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("Solo puedes enviar avisos")));
  }

  private void create(String title, String targetType, String field, String value)
      throws Exception {
    mockMvc.perform(
            post("/admin/notifications").with(csrf()).with(user("admin@upsin.edu.mx").roles("ADMIN"))
                .param("title", title).param("message", "Mensaje de prueba seguro")
                .param("type", "academic").param("targetType", targetType).param(field, value))
        .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/notifications"));
  }
}

package com.daino.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class SecurityHardeningTests {

  @Autowired
  MockMvc mockMvc;

  @Test
  void everyRepresentativeWriteAreaRejectsMissingCsrf() throws Exception {
    List<String> writes = List.of("/profile", "/profile/password", "/notes",
        "/notifications/read-all", "/admin/settings", "/admin/users",
        "/admin/subjects", "/admin/faculties", "/admin/notifications",
        "/admin/schedules/upload", "/admin/schedules/1/publish");
    for (String path : writes) {
      mockMvc.perform(post(path).with(user("admin@upsin.edu.mx").roles("ADMIN")))
          .andExpect(status().isForbidden());
    }
  }

  @Test
  void thymeleafEscapesUserContentAndPagesNeverExposePasswordHashes() throws Exception {
    String payload = "<script>alert('daino')</script>";
    mockMvc.perform(post("/notes").with(csrf())
            .with(user("2023500378@upsin.edu.mx").roles("STUDENT"))
            .param("title", payload).param("date", "2026-07-22")
            .param("time", "09:30").param("info", payload))
        .andExpect(status().is3xxRedirection());
    mockMvc.perform(get("/calendar?year=2026&month=7")
            .with(user("2023500378@upsin.edu.mx").roles("STUDENT")))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("&lt;script&gt;")))
        .andExpect(content().string(not(containsString(payload))));
    mockMvc.perform(get("/admin/users").with(user("admin@upsin.edu.mx").roles("ADMIN")))
        .andExpect(status().isOk())
        .andExpect(content().string(not(containsString("$2y$"))));
  }

  @Test
  void templatesUseEscapedOutputAndProductionCookiesAreSecure() throws IOException {
    Path templates = Path.of("src/main/resources/templates");
    try (var files = Files.walk(templates)) {
      for (Path file : files.filter(Files::isRegularFile).toList()) {
        String html = Files.readString(file, StandardCharsets.UTF_8);
        assertThat(html).as(file.toString()).doesNotContain("th:utext");
      }
    }
    String production = Files.readString(Path.of("src/main/resources/application-prod.properties"));
    assertThat(production).contains("server.servlet.session.cookie.http-only=true",
        "server.servlet.session.cookie.secure=true",
        "server.servlet.session.cookie.same-site=lax");
  }

  @Test
  void visualComparisonChecklistDocumentsMigratedRoutes() throws IOException {
    String checklist = Files.readString(Path.of("docs/visual-comparison-checklist.md"));
    assertThat(checklist).contains("/login", "/home", "/teachers", "/subjects", "/calendar",
        "/notifications", "/admin/users", "/admin/faculties", "/admin/settings", "/profile");
  }
}

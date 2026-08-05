package com.daino.app;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class DainoMvcFoundationTests {

  @Autowired
  MockMvc mockMvc;

  @Test
  void homePageUsesThymeleafLayoutWithoutLegacyPageLoader() throws Exception {
    mockMvc.perform(get("/").with(user("admin@upsin.edu.mx").roles("ADMIN")))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("Panel de administración")))
        .andExpect(content().string(not(containsString("Usuarios activos"))))
        .andExpect(content().string(containsString("/css/styles.css")))
        .andExpect(content().string(containsString("/assets/logo.png")))
        .andExpect(content().string(containsString("sidebar")))
        .andExpect(content().string(containsString("topbar")))
        .andExpect(content().string(not(containsString(">Actualizado</span>"))))
        .andExpect(content().string(not(containsString("page-loader.js"))));
  }

  @Test
  void staticResourcesAreServedBySpring() throws Exception {
    mockMvc.perform(get("/css/styles.css"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("Daino - CSS entry point")));

    mockMvc.perform(get("/assets/logo.png"))
        .andExpect(status().isOk());
  }

  @Test
  void studentHomeTranslatesPersistedWeekdaysToSpanish() throws Exception {
    mockMvc.perform(get("/home")
            .with(user("2023500378@upsin.edu.mx").roles("STUDENT")))
        .andExpect(status().isOk())
        .andExpect(content().string(not(containsString("Friday"))))
        .andExpect(content().string(not(containsString("Monday"))));
  }
}

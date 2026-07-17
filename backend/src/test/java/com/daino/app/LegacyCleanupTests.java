package com.daino.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class LegacyCleanupTests {
    @Autowired MockMvc mockMvc;

    @Test
    void removedJsonAndBootstrapRoutesReturnNotFound() throws Exception {
        var admin = user("admin@upsin.edu.mx").roles("ADMIN");
        mockMvc.perform(get("/api/users").with(admin)).andExpect(status().isNotFound());
        mockMvc.perform(get("/bootstrap").with(admin)).andExpect(status().isNotFound());
        mockMvc.perform(get("/auth/login").with(admin)).andExpect(status().isNotFound());
        mockMvc.perform(get("/system/health").with(admin)).andExpect(status().isNotFound());
    }

    @Test
    void renderedApplicationDoesNotLoadLegacyRuntime() throws Exception {
        mockMvc.perform(get("/home").with(user("admin@upsin.edu.mx").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("api-client.js"))))
                .andExpect(content().string(not(containsString("page-loader.js"))))
                .andExpect(content().string(not(containsString("render.js"))));
        assertThat(resource("/static/js/data/api-client.js")).isNull();
        assertThat(resource("/static/js/core/render.js")).isNull();
    }

    @Test
    void remainingJavaScriptIsVisualOnly() throws Exception {
        String script = new String(resource("/static/js/app-shell.js").readAllBytes(),
                StandardCharsets.UTF_8);
        assertThat(script).contains("theme-toggle", "sidebar", "dataset.confirm")
                .doesNotContain("fetch(", "XMLHttpRequest", "window.DB", "courseOffering",
                        "authorization");
    }

    private java.io.InputStream resource(String path) {
        return getClass().getResourceAsStream(path);
    }
}

package com.daino.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ScheduleMvcTests {
    @Autowired MockMvc mockMvc;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void draftSchedule() {
        jdbc.update("DELETE FROM schedule_parse_warning");
        jdbc.update("DELETE FROM schedule_slot");
        jdbc.update("DELETE FROM official_schedule");
        jdbc.update("""
                INSERT INTO official_schedule
                    (id,student_group_id,academic_period_id,status,source_filename,source_checksum,uploaded_by)
                VALUES (70,2,1,'draft','revision.pdf','abc',1)
                """);
        jdbc.update("""
                INSERT INTO schedule_slot
                    (id,official_schedule_id,day_of_week,start_time,end_time,subject_text,subject_code_text,
                     teacher_text,room,needs_review)
                VALUES (71,70,'Lunes','08:00','09:00','Bases De Datos','BDD-1','Luis Garcia Lopez','',TRUE)
                """);
        jdbc.update("""
                INSERT INTO schedule_parse_warning
                    (id,official_schedule_id,warning_type,message,resolved)
                VALUES (72,70,'parser','Confirmar bloque detectado',FALSE)
                """);
    }

    @Test
    void reviewFlowCannotPublishUntilDomainRequirementsAreResolved() throws Exception {
        mockMvc.perform(get("/admin/schedules/70/review")
                        .with(user("admin@upsin.edu.mx").roles("ADMIN")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Confirmar bloque")));
        mockMvc.perform(post("/admin/schedules/70/publish").with(csrf())
                        .with(user("admin@upsin.edu.mx").roles("ADMIN")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/schedules/70/review"));
        assertThat(scheduleStatus()).isEqualTo("draft");

        mockMvc.perform(post("/admin/schedules/70/blocks/71").with(csrf())
                        .with(user("admin@upsin.edu.mx").roles("ADMIN"))
                        .param("courseOfferingId", "1").param("room", "LAB-2"))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(post("/admin/schedules/70/warnings/72/resolve").with(csrf())
                        .with(user("admin@upsin.edu.mx").roles("ADMIN")))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(post("/admin/schedules/70/publish").with(csrf())
                        .with(user("admin@upsin.edu.mx").roles("ADMIN")))
                .andExpect(status().is3xxRedirection());
        assertThat(scheduleStatus()).isEqualTo("published");
    }

    @Test
    void uploadIsAdminOnlyAndRejectsExtensionOrFakePdfContent() throws Exception {
        mockMvc.perform(get("/admin/schedules/upload")
                        .with(user("2023500378@upsin.edu.mx").roles("STUDENT")))
                .andExpect(status().isForbidden());
        MockMultipartFile fake = new MockMultipartFile("file", "horario.pdf", "application/pdf",
                "not a pdf".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/admin/schedules/upload").file(fake).with(csrf())
                        .with(user("admin@upsin.edu.mx").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("no corresponde a un PDF válido")));
    }

    private String scheduleStatus() {
        return jdbc.queryForObject("SELECT status FROM official_schedule WHERE id=70", String.class);
    }
}

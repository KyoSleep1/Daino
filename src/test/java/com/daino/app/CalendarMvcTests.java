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

import org.junit.jupiter.api.BeforeEach;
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
class CalendarMvcTests {

  @Autowired
  MockMvc mockMvc;
  @Autowired
  JdbcTemplate jdbc;

  @BeforeEach
  void publishedSchedule() {
    jdbc.update("DELETE FROM schedule_parse_warning");
    jdbc.update("DELETE FROM schedule_slot");
    jdbc.update("DELETE FROM official_schedule");
    jdbc.update("""
        INSERT INTO official_schedule
            (id,student_group_id,academic_period_id,status,source_filename,source_checksum,uploaded_by,published_at)
        VALUES (90,2,1,'PUBLISHED','oficial.pdf','abc',1,CURRENT_TIMESTAMP)
        """);
    jdbc.update("""
        INSERT INTO schedule_slot
            (id,official_schedule_id,day_of_week,start_time,end_time,subject_text,subject_code_text,
             teacher_text,room,course_offering_id,match_confidence,needs_review)
        VALUES (91,90,'Lunes','08:00','09:00','Bases De Datos','BDD-1','Luis Garcia Lopez','LAB-1',1,100,FALSE)
        """);
  }

  @Test
  void weeklyScheduleShowsOnlyClassDaysAndNotesStaySeparate() throws Exception {
    jdbc.update(
        "INSERT INTO user_note (user_id,title,note_date,note_time,info) VALUES (3,'Nota privada de Ana','2026-07-06','10:00','Propia')");
    jdbc.update(
        "INSERT INTO user_note (user_id,title,note_date,note_time,info) VALUES (2,'Nota privada del profesor','2026-07-06','11:00','Ajena')");

    mockMvc.perform(get("/calendar")
            .with(user("2023500378@upsin.edu.mx").roles("STUDENT")))
        .andExpect(status().isOk()).andExpect(content().string(containsString("Horario de clases")))
        .andExpect(content().string(containsString("Bases De Datos")))
        .andExpect(content().string(containsString("Lunes")))
        .andExpect(content().string(not(containsString("Sábado"))))
        .andExpect(content().string(not(containsString("Siguiente"))))
        .andExpect(content().string(not(containsString("Nota privada de Ana"))))
        .andExpect(content().string(not(containsString("Nota privada del profesor"))));
    mockMvc.perform(get("/calendar/notes")
            .with(user("2023500378@upsin.edu.mx").roles("STUDENT")))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("Nota privada de Ana")))
        .andExpect(content().string(not(containsString("Nota privada del profesor"))));
    mockMvc.perform(get("/calendar/day/2026-07-06")
            .with(user("2023500378@upsin.edu.mx").roles("STUDENT")))
        .andExpect(status().isOk()).andExpect(content().string(containsString("LAB-1")));
  }

  @Test
  void notesUseValidatedCsrfProtectedOwnerScopedForms() throws Exception {
    mockMvc.perform(post("/notes").with(user("2023500378@upsin.edu.mx").roles("STUDENT"))
            .param("title", "Sin CSRF").param("date", "2026-07-12").param("time", "14:30"))
        .andExpect(status().isForbidden());
    mockMvc.perform(post("/notes").with(csrf())
            .with(user("2023500378@upsin.edu.mx").roles("STUDENT"))
            .param("title", "Preparar exposición").param("date", "2026-07-12")
            .param("time", "14:30").param("info", "Revisar rúbrica"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/calendar/notes"));
    Long id = jdbc.queryForObject("SELECT id FROM user_note WHERE title='Preparar exposición'",
        Long.class);
    mockMvc.perform(post("/notes/{id}", id).with(csrf())
            .with(user("luis.garcia@upsin.edu.mx").roles("TEACHER"))
            .param("title", "Intento ajeno").param("date", "2026-07-12").param("time", "15:00"))
        .andExpect(status().isNotFound());
    mockMvc.perform(post("/notes/{id}/delete", id).with(csrf())
            .with(user("2023500378@upsin.edu.mx").roles("STUDENT")))
        .andExpect(status().is3xxRedirection());
  }

  @Test
  void invalidNoteReturnsTheFormWithoutWriting() throws Exception {
    mockMvc.perform(post("/notes").with(csrf())
            .with(user("2023500378@upsin.edu.mx").roles("STUDENT"))
            .param("title", "").param("date", "2026-07-12").param("time", "14:30"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("El título es obligatorio")));
  }
}

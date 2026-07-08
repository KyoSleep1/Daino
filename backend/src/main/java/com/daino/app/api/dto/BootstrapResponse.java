package com.daino.app.api.dto;

import java.util.List;

import com.daino.app.domain.CalendarEvent;
import com.daino.app.domain.CourseGroup;
import com.daino.app.domain.Enrollment;
import com.daino.app.domain.Faculty;
import com.daino.app.domain.NotificationItem;
import com.daino.app.domain.Subject;
import com.daino.app.domain.TeacherProfile;
import com.daino.app.domain.UserNote;

public record BootstrapResponse(
        List<String> carreras,
        List<UserDto> usuarios,
        List<TeacherProfile> profesores,
        List<Subject> materias,
        List<CourseGroup> grupos,
        List<Enrollment> inscripciones,
        List<CalendarEvent> eventos,
        List<UserNote> notas,
        List<Faculty> facultades,
        List<NotificationItem> correos) {
}

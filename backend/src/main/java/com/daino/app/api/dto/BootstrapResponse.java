package com.daino.app.api.dto;

import java.util.List;

import com.daino.app.domain.CourseGroup;
import com.daino.app.domain.Enrollment;
import com.daino.app.domain.Faculty;
import com.daino.app.domain.GroupCalendar;
import com.daino.app.domain.NotificationItem;
import com.daino.app.domain.Subject;
import com.daino.app.domain.TeacherProfile;
import com.daino.app.domain.UserNote;

public record BootstrapResponse(
        List<String> careers,
        List<UserDto> users,
        List<TeacherProfile> teachers,
        List<Subject> subjects,
        List<CourseGroup> groups,
        List<Enrollment> enrollments,
        List<GroupCalendar> groupCalendars,
        List<UserNote> notes,
        List<Faculty> faculties,
        List<NotificationItem> notifications) {
}

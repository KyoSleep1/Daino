package com.daino.app.api.dto;

import java.util.List;

import com.daino.app.domain.AcademicPeriod;
import com.daino.app.domain.CourseOffering;
import com.daino.app.domain.Enrollment;
import com.daino.app.domain.Faculty;
import com.daino.app.domain.NotificationItem;
import com.daino.app.domain.OfficialSchedule;
import com.daino.app.domain.StudentGroup;
import com.daino.app.domain.Subject;
import com.daino.app.domain.TeacherProfile;
import com.daino.app.domain.UserNote;

public record BootstrapResponse(
        List<UserDto> users,
        List<TeacherProfile> teachers,
        List<Subject> subjects,
        List<CourseOffering> courseOfferings,
        List<StudentGroup> studentGroups,
        List<Enrollment> enrollments,
        List<OfficialSchedule> schedules,
        List<UserNote> notes,
        List<Faculty> faculties,
        List<AcademicPeriod> academicPeriods,
        AcademicPeriod activeAcademicPeriod,
        boolean registrationEnabled,
        List<NotificationItem> notifications) {
}

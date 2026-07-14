package com.daino.app.controller.dto;

import java.util.List;

import com.daino.app.model.AcademicPeriod;
import com.daino.app.model.CourseOffering;
import com.daino.app.model.Enrollment;
import com.daino.app.model.Faculty;
import com.daino.app.model.NotificationItem;
import com.daino.app.model.OfficialSchedule;
import com.daino.app.model.StudentGroup;
import com.daino.app.model.Subject;
import com.daino.app.model.TeacherProfile;
import com.daino.app.model.UserNote;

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

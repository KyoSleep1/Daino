package com.daino.app.domain;

public record CourseGroup(
        long id,
        long materiaId,
        Long profesorId,
        String grupo,
        int alumnos) {

    public CourseGroup withStudentDelta(int delta) {
        return new CourseGroup(id, materiaId, profesorId, grupo, Math.max(0, alumnos + delta));
    }
}

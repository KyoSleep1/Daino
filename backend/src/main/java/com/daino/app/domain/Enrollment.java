package com.daino.app.domain;

public record Enrollment(
        long alumnoId,
        long materiaId,
        Long grupoId,
        String carrera) {
}

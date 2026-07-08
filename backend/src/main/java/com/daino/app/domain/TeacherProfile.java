package com.daino.app.domain;

import java.util.List;

public record TeacherProfile(
        long id,
        String nombre,
        String correo,
        String academia,
        List<String> carreras,
        List<String> materias,
        String bio,
        String tel,
        boolean activo) {

    public TeacherProfile {
        carreras = carreras == null ? List.of() : List.copyOf(carreras);
        materias = materias == null ? List.of() : List.copyOf(materias);
        bio = bio == null ? "" : bio;
        tel = tel == null ? "" : tel;
    }
}

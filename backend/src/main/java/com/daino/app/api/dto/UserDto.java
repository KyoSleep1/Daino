package com.daino.app.api.dto;

import com.daino.app.domain.Role;
import com.daino.app.domain.User;

public record UserDto(
        long id,
        String nombre,
        String correo,
        Role rol,
        String matricula,
        String carrera,
        Integer cuatrimestre,
        String academia,
        boolean activo) {

    public static UserDto from(User user) {
        return new UserDto(user.id(), user.nombre(), user.correo(), user.rol(), user.matricula(), user.carrera(),
                user.cuatrimestre(), user.academia(), user.activo());
    }
}

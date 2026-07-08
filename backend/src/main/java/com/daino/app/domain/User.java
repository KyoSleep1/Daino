package com.daino.app.domain;

public record User(
        long id,
        String nombre,
        String correo,
        String password,
        Role rol,
        String matricula,
        String carrera,
        Integer cuatrimestre,
        String academia,
        boolean activo) {

    public User withAcademicData(String newCareer, Integer newTerm) {
        return new User(id, nombre, correo, password, rol, matricula, newCareer, newTerm, academia, activo);
    }

    public User withPassword(String newPassword) {
        return new User(id, nombre, correo, newPassword, rol, matricula, carrera, cuatrimestre, academia, activo);
    }

    public User withActive(boolean active) {
        return new User(id, nombre, correo, password, rol, matricula, carrera, cuatrimestre, academia, active);
    }
}

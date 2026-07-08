package com.daino.app.domain;

public record Subject(
        long id,
        String nombre,
        String clave,
        String carrera,
        int cuatrimestre,
        int creditos,
        String descripcion) {
}

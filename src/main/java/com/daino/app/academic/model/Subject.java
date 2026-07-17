package com.daino.app.academic.model;

public record Subject(long id, String name, String code, int credits, String description,
                      boolean active) {

}

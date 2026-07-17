package com.daino.app.user.model;

import java.util.List;

public class TeacherProfile {

  private final long id;
  private final String name;
  private final String email;
  private final String academy;
  private final List<String> careers;
  private final List<String> subjects;
  private final String bio;
  private final String phone;
  private final boolean active;

  public TeacherProfile(long id, String name, String email, String academy, List<String> careers,
      List<String> subjects, String bio, String phone, boolean active) {
    this.id = id;
    this.name = name;
    this.email = email;
    this.academy = academy;
    this.careers = careers == null ? List.of() : List.copyOf(careers);
    this.subjects = subjects == null ? List.of() : List.copyOf(subjects);
    this.bio = bio == null ? "" : bio;
    this.phone = phone == null ? "" : phone;
    this.active = active;
  }

  public long getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public String getEmail() {
    return email;
  }

  public String getAcademy() {
    return academy;
  }

  public List<String> getCareers() {
    return careers;
  }

  public List<String> getSubjects() {
    return subjects;
  }

  public String getBio() {
    return bio;
  }

  public String getPhone() {
    return phone;
  }

  public boolean isActive() {
    return active;
  }
}

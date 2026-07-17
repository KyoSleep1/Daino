package com.daino.app.user.web.account;

import com.daino.app.user.domain.repository.UserAdministrationRepository.UserDetails;
import com.daino.app.user.domain.account.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class UserForm {

  @NotBlank(message = "Escribe el nombre completo.")
  @Size(max = 75)
  private String name = "";
  @NotBlank(message = "Escribe el correo institucional.")
  @Email
  private String email = "";
  @NotNull(message = "Selecciona un rol.")
  private UserRole role;
  private boolean active = true;
  private Long facultyId;
  private Long groupId;
  @Size(max = 80)
  private String academicArea = "";
  private String password = "";

  public static UserForm from(UserDetails user) {
    UserForm form = new UserForm();
    form.name = user.name();
    form.email = user.email();
    form.role = user.role();
    form.active = user.active();
    form.facultyId = user.facultyId();
    form.groupId = user.groupId();
    form.academicArea = user.academicArea() == null ? "" : user.academicArea();
    return form;
  }

  public String getName() {
    return name;
  }

  public void setName(String v) {
    name = v;
  }

  public String getEmail() {
    return email;
  }

  public void setEmail(String v) {
    email = v;
  }

  public UserRole getRole() {
    return role;
  }

  public void setRole(UserRole v) {
    role = v;
  }

  public boolean isActive() {
    return active;
  }

  public void setActive(boolean v) {
    active = v;
  }

  public Long getFacultyId() {
    return facultyId;
  }

  public void setFacultyId(Long v) {
    facultyId = v;
  }

  public Long getGroupId() {
    return groupId;
  }

  public void setGroupId(Long v) {
    groupId = v;
  }

  public String getAcademicArea() {
    return academicArea;
  }

  public void setAcademicArea(String v) {
    academicArea = v;
  }

  public String getPassword() {
    return password;
  }

  public void setPassword(String v) {
    password = v;
  }
}

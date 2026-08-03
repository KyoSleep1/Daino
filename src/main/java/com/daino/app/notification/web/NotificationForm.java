package com.daino.app.notification.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class NotificationForm {

  @NotBlank(message = "Escribe el título.")
  @Size(max = 100)
  private String title = "";
  @NotBlank(message = "Escribe el mensaje.")
  @Size(max = 1000)
  private String message = "";
  @NotBlank(message = "Selecciona el tipo.")
  @Size(max = 35)
  private String type = "academic";
  @NotBlank(message = "Selecciona el tipo de destinatario.")
  private String targetType = "all";
  private String roleValue = "STUDENT";
  private Long facultyId;
  private Long groupId;
  private Long userId;

  public String getTitle() {
    return title;
  }

  public void setTitle(String v) {
    title = v;
  }

  public String getMessage() {
    return message;
  }

  public void setMessage(String v) {
    message = v;
  }

  public String getType() {
    return type;
  }

  public void setType(String v) {
    type = v;
  }

  public String getTargetType() {
    return targetType;
  }

  public void setTargetType(String v) {
    targetType = v;
  }

  public String getRoleValue() {
    return roleValue;
  }

  public void setRoleValue(String v) {
    roleValue = v;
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

  public Long getUserId() {
    return userId;
  }

  public void setUserId(Long v) {
    userId = v;
  }
}

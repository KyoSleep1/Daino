package com.daino.app.auth.service;

import java.time.Duration;

public interface VerificationCodeNotifier {

  void sendRegistrationCode(String email, String code, Duration validity);

  void sendPasswordRecoveryCode(String email, String code, Duration validity);
}

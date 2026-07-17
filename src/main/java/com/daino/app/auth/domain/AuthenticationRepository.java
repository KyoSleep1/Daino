package com.daino.app.auth.domain;

import com.daino.app.user.domain.identity.FullName;
import com.daino.app.user.domain.identity.InstitutionalEmail;
import com.daino.app.user.domain.identity.StudentNumber;
import java.time.LocalDateTime;
import java.util.Optional;

public interface AuthenticationRepository {

  void deleteExpiredRegistration(InstitutionalEmail email, LocalDateTime now);

  boolean hasPendingRegistration(InstitutionalEmail email);

  void savePendingRegistration(PendingRegistration registration);

  Optional<PendingRegistration> findPendingRegistration(InstitutionalEmail email);

  boolean consumePendingRegistration(InstitutionalEmail email, String code, LocalDateTime now);

  void invalidateRecoveryRequests(long userId, LocalDateTime now);

  void saveRecoveryRequest(long userId, String code, LocalDateTime expiresAt);

  Optional<RecoveryRequest> findActiveRecovery(InstitutionalEmail email);

  boolean consumeRecovery(long requestId, String code, LocalDateTime now);

  record PendingRegistration(FullName name, InstitutionalEmail email, String passwordHash,
                             StudentNumber studentNumber, long facultyId, long groupId,
                             String verificationCode,
                             LocalDateTime expiresAt) {

  }

  record RecoveryRequest(long id, long userId, String verificationCode,
                         LocalDateTime expiresAt) {

  }
}

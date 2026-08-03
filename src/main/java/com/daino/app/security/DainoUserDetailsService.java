package com.daino.app.security;

import com.daino.app.shared.domain.DomainException;
import com.daino.app.user.domain.identity.InstitutionalEmail;
import com.daino.app.user.domain.account.UserAccount;
import com.daino.app.user.domain.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class DainoUserDetailsService implements UserDetailsService {

  private final UserRepository users;

  public DainoUserDetailsService(UserRepository users) {
    this.users = users;
  }

  @Override
  public UserDetails loadUserByUsername(String rawEmail) throws UsernameNotFoundException {
    UserAccount user;
    try {
      user = users.findByEmail(InstitutionalEmail.of(rawEmail))
          .orElseThrow(() -> new UsernameNotFoundException("Invalid credentials"));
    } catch (DomainException exception) {
      throw new UsernameNotFoundException("Invalid credentials");
    }
    return org.springframework.security.core.userdetails.User.withUsername(user.email().value())
        .password(user.passwordHash())
        .roles(user.role().name())
        .disabled(!user.active())
        .build();
  }
}

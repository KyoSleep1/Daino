package com.daino.app.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.daino.app.model.User;
import com.daino.app.service.UserService;

@Service
public class DainoUserDetailsService implements UserDetailsService {
    private final UserService users;

    public DainoUserDetailsService(UserService users) {
        this.users = users;
    }

    @Override
    public UserDetails loadUserByUsername(String rawEmail) throws UsernameNotFoundException {
        User user = users.findUserByEmail(rawEmail == null ? "" : rawEmail.strip().toLowerCase())
                .orElseThrow(() -> new UsernameNotFoundException("Invalid credentials"));
        return org.springframework.security.core.userdetails.User.withUsername(user.getEmail())
                .password(user.getPassword())
                .roles(user.getRole().name().toUpperCase())
                .disabled(!user.isActive())
                .build();
    }
}

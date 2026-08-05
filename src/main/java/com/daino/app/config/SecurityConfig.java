package com.daino.app.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

  public static final String LOGIN_EMAIL_ATTRIBUTE = "daino.login.email";

  @Bean
  PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
  }

  @Bean
  SecurityFilterChain webSecurity(HttpSecurity http) throws Exception {
    return http
        .authorizeHttpRequests(requests -> requests
            .requestMatchers(
                "/login", "/register", "/verification", "/recover-password",
                "/reset-password", "/css/**", "/js/**", "/assets/**", "/favicon.ico",
                "/error", "/error/**")
            .permitAll()
            .requestMatchers("/admin/notifications", "/admin/notifications/**")
            .hasAnyRole("ADMIN", "TEACHER")
            .requestMatchers("/admin/**").hasRole("ADMIN")
            .anyRequest().authenticated())
        .formLogin(form -> form
            .loginPage("/login")
            .loginProcessingUrl("/login")
            .usernameParameter("email")
            .passwordParameter("password")
            .defaultSuccessUrl("/", true)
            .failureHandler((request, response, exception) -> {
              String email = request.getParameter("email");
              if (email != null && !email.isBlank()) {
                request.getSession(true).setAttribute(LOGIN_EMAIL_ATTRIBUTE, email.strip());
              }
              response.sendRedirect(request.getContextPath() + "/login?error");
            })
            .permitAll())
        .logout(logout -> logout
            .logoutUrl("/logout")
            .logoutSuccessUrl("/login?logout")
            .invalidateHttpSession(true)
            .deleteCookies("JSESSIONID")
            .permitAll())
        .build();
  }
}

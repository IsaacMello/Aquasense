package com.aquasense.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

import java.io.IOException;

/**
 * Regras de acesso: ADMIN e PISCICULTOR.
 */
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf
                    .ignoringRequestMatchers("/ws/**")
            )
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                        "/login",
                        "/recuperar-senha",
                        "/redefinir-senha",
                        "/css/**",
                        "/js/**",
                        "/img/**",
                        "/icons/**",
                        "/manifest.webmanifest"
                ).permitAll()

                .requestMatchers("/", "/home", "/conta", "/conta/**").authenticated()

                .requestMatchers(
                        "/piscicultores", "/piscicultores/**",
                        "/usuarios", "/usuarios/**",
                        "/exportacoes",
                        "/relatorio/**",
                        "/export/**",
                        "/dashboard/resumo",
                        "/diretor"
                ).hasRole("ADMIN")

                .requestMatchers(
                        "/dashboard",
                        "/mapa",
                        "/alertas",
                        "/tanques", "/tanques/**",
                        "/dados/**",
                        "/api/**",
                        "/ws/**"
                ).hasAnyRole("ADMIN", "PISCICULTOR")

                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                    .loginPage("/login")
                    .loginProcessingUrl("/login")
                    .successHandler(roleBasedSuccessHandler())
                    .failureUrl("/login?error=true")
                    .permitAll()
            )
            .logout(logout -> logout
                    .logoutUrl("/logout")
                    .logoutSuccessUrl("/login?logout")
                    .permitAll()
            );

        return http.build();
    }

    @Bean
    public AuthenticationSuccessHandler roleBasedSuccessHandler() {
        return new AuthenticationSuccessHandler() {
            @Override
            public void onAuthenticationSuccess(
                    HttpServletRequest request,
                    HttpServletResponse response,
                    Authentication authentication) throws IOException {
                response.sendRedirect("/home");
            }
        };
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}

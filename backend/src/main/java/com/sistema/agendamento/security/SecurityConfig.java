package com.sistema.agendamento.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final SecurityFilter securityFilter;

    public SecurityConfig(SecurityFilter securityFilter) {
        this.securityFilter = securityFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable()) // Desabilita CSRF porque o sistema será Stateless (JWT)
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(req -> {
                    // Rotas Abertas (Qualquer um acessa)
                    req.requestMatchers(HttpMethod.OPTIONS, "/**").permitAll();
                    req.requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll();
                    req.requestMatchers(HttpMethod.POST, "/api/auth/registrar").permitAll();
                    req.requestMatchers(HttpMethod.POST, "/api/clientes").permitAll();
                    req.requestMatchers(HttpMethod.POST, "/api/profissionais").permitAll();
                    req.requestMatchers("/error").permitAll();
                    
                    // Rotas de Serviço (Apenas ver o catálogo é público)
                    req.requestMatchers(HttpMethod.GET, "/api/servicos").permitAll();
                    
                    // Rotas Administrativas
                    req.requestMatchers("/api/admin/**").hasRole("ADMIN");
                    
                    // Exemplo de rota de Agendamento (Profissionais e Clientes)
                    req.requestMatchers("/api/agendamentos/**").hasAnyRole("CLIENTE", "PROFISSIONAL", "ADMIN");

                    req.requestMatchers("/api/grade-horario/**").hasAnyRole("PROFISSIONAL", "ADMIN");
                    req.requestMatchers("/api/notificacoes/**").authenticated();

                    // Qualquer outra rota não mapeada precisará de um Token válido
                    req.anyRequest().authenticated();
                })
                .addFilterBefore(securityFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(); // Garante que as senhas serão criptografadas em hash BCrypt
    }
}
package com.sistema.agendamento.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sistema.agendamento.model.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    // Essencial para o login (Spring Security vai usar isso)
    Optional<Usuario> findByEmail(String email);
}
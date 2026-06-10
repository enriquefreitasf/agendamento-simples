package com.sistema.agendamento.dto.response;

public record TokenResponse(
    String token,
    String tipo,
    String nomeUsuario,
    String perfil
) {}
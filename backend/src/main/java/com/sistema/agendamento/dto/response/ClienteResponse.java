package com.sistema.agendamento.dto.response;

import com.sistema.agendamento.model.Cliente;

public record ClienteResponse(
    Long id,
    String nome,
    String email,
    String telefone
) {
    public ClienteResponse(Cliente cliente) {
        this(cliente.getId(), cliente.getNome(), cliente.getEmail(), cliente.getTelefone());
    }
}
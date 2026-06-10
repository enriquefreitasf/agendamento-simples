package com.sistema.agendamento.dto.response;

import java.math.BigDecimal;

import com.sistema.agendamento.model.Servico;

public record ServicoResponse(
    Long id,
    String nome,
    String descricao,
    Integer duracaoMinutos,
    BigDecimal preco,
    Boolean ativo,
    Long profissionalId
) {
    public ServicoResponse(Servico servico) {
        this(servico.getId(), servico.getNome(), servico.getDescricao(),
             servico.getDuracaoMinutos(), servico.getPreco(), servico.getAtivo(),
             servico.getProfissional() != null ? servico.getProfissional().getId() : null);
    }
}
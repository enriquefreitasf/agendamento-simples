package com.sistema.agendamento.dto.response;

import java.time.LocalDateTime;

import com.sistema.agendamento.model.Agendamento;

public record AgendamentoResponse(
    Long id,
    String nomeCliente,
    String nomeProfissional,
    String nomeServico,
    LocalDateTime dataHoraInicio,
    LocalDateTime dataHoraFim,
    String status,
    String canceladoPor
) {
    public AgendamentoResponse(Agendamento agendamento) {
        this(
            agendamento.getId(),
            agendamento.getCliente().getNome(),
            agendamento.getProfissional().getNome(),
            agendamento.getServico().getNome(),
            agendamento.getDataHoraInicio(),
            agendamento.getDataHoraFim(),
            agendamento.getStatus().name(),
            agendamento.getCanceladoPor()
        );
    }
}
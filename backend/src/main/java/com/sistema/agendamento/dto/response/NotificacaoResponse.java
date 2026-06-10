package com.sistema.agendamento.dto.response;

import java.time.LocalDateTime;

import com.sistema.agendamento.model.Notificacao;

public record NotificacaoResponse(
        Long id,
        String mensagem,
        Boolean lida,
        LocalDateTime dataCriacao
) {
    public NotificacaoResponse(Notificacao notificacao) {
        this(
            notificacao.getId(),
            notificacao.getMensagem(),
            notificacao.getLida(),
            notificacao.getDataCriacao()
        );
    }
}

package com.sistema.agendamento.dto.request;

import java.time.LocalDateTime;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;

public record AgendamentoRequest(
    @NotNull(message = "ID do Cliente é obrigatório")
    Long idCliente,

    @NotNull(message = "ID do Profissional é obrigatório")
    Long idProfissional,

    @NotNull(message = "ID do Serviço é obrigatório")
    Long idServico,

    @NotNull(message = "Data e hora de início são obrigatórias")
    @FutureOrPresent(message = "O agendamento não pode ser no passado")
    LocalDateTime dataHoraInicio
) {}
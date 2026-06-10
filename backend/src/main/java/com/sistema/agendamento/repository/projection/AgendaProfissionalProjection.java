package com.sistema.agendamento.repository.projection;

import java.time.LocalDateTime;

public interface AgendaProfissionalProjection {
    Long getId();
    Long getId_cliente();
    LocalDateTime getData_hora_inicio();
    LocalDateTime getData_hora_fim();
    String getStatus();
}
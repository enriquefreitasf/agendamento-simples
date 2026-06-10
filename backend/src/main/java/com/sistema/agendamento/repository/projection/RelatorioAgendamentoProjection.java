package com.sistema.agendamento.repository.projection;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public interface RelatorioAgendamentoProjection {
    Long getId_agendamento();
    String getCliente();
    String getProfissional();
    String getServico();
    BigDecimal getPreco();
    LocalDateTime getData_hora_inicio();
    String getStatus();
}
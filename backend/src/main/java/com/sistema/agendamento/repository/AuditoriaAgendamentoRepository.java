package com.sistema.agendamento.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.sistema.agendamento.model.AuditoriaAgendamento;

public interface AuditoriaAgendamentoRepository extends JpaRepository<AuditoriaAgendamento, Long> {

    // Taxa de Mortalidade Pós-Aceite: CONFIRMADO -> CANCELADO
    @Query("SELECT COUNT(a) FROM AuditoriaAgendamento a WHERE a.statusAnterior = 'CONFIRMADO' AND a.statusNovo = 'CANCELADO'")
    long contarMortalidadePosAceite();

    // Total de agendamentos que passaram por CONFIRMADO
    @Query("SELECT COUNT(DISTINCT a.idAgendamento) FROM AuditoriaAgendamento a WHERE a.statusNovo = 'CONFIRMADO'")
    long contarTotalConfirmados();

    // Taxa de Rejeição Imediata: PENDENTE -> CANCELADO
    @Query("SELECT COUNT(a) FROM AuditoriaAgendamento a WHERE a.statusAnterior = 'PENDENTE' AND a.statusNovo = 'CANCELADO'")
    long contarRejeicaoImediata();

    // Total de agendamentos criados (entraram como PENDENTE)
    @Query("SELECT COUNT(a) FROM AuditoriaAgendamento a WHERE a.statusNovo = 'PENDENTE'")
    long contarTotalPendentes();

    // Volume de tráfego por status_novo e dia da semana
    @Query(value = "SELECT DATEPART(WEEKDAY, a.data_alteracao) AS diaSemana, a.status_novo AS statusNovo, COUNT(*) AS quantidade " +
                   "FROM tb_auditoria_agendamento a " +
                   "GROUP BY DATEPART(WEEKDAY, a.data_alteracao), a.status_novo " +
                   "ORDER BY diaSemana, statusNovo", nativeQuery = true)
    List<Object[]> obterTrafegoPorDiaSemana();
}

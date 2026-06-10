package com.sistema.agendamento.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.sistema.agendamento.model.Agendamento;
import com.sistema.agendamento.repository.projection.AgendaProfissionalProjection;
import com.sistema.agendamento.repository.projection.RelatorioAgendamentoProjection;

public interface AgendamentoRepository extends JpaRepository<Agendamento, Long> {

    // 1. Busca padrão do JPA para verificar conflitos de horário na hora de agendar
    @Query("SELECT a FROM Agendamento a WHERE a.profissional.id = :profissionalId " +
           "AND a.status != 'CANCELADO' " +
           "AND ((a.dataHoraInicio < :fim AND a.dataHoraFim > :inicio))")
    List<Agendamento> findConflitosHorario(@Param("profissionalId") Long profissionalId, 
                                           @Param("inicio") LocalDateTime inicio, 
                                           @Param("fim") LocalDateTime fim);

    // 2. Integração com a PROCEDURE (Requisito Acadêmico)
    // O @Modifying avisa ao Spring que isso não é um SELECT, é uma alteração de dados.
    @Modifying
    @Query(value = "EXEC sp_cancelar_agendamento :idAgendamento", nativeQuery = true)
    void cancelarAgendamentoViaProcedure(@Param("idAgendamento") Long idAgendamento);

    // 3. Integração com a VIEW (Requisito Acadêmico - Análise de Dados / Excel)
    @Query(value = "SELECT * FROM vw_relatorio_agendamentos", nativeQuery = true)
    List<RelatorioAgendamentoProjection> obterRelatorioViaView();

    // 4. Integração com a FUNCTION (Requisito Acadêmico)
    @Query(value = "SELECT * FROM fn_obter_agenda_profissional(:idProfissional)", nativeQuery = true)
    List<AgendaProfissionalProjection> obterAgendaViaFunction(@Param("idProfissional") Long idProfissional);
    List<Agendamento> findByProfissionalId(Long profissionalId);
    List<Agendamento> findByClienteId(Long clienteId);
}
package com.sistema.agendamento.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sistema.agendamento.model.GradeHorario;

public interface GradeHorarioRepository extends JpaRepository<GradeHorario, Long> {

    // Busca a grade de um profissional específico em um dia específico (ex: Domingo = 1, Segunda = 2)
    List<GradeHorario> findByProfissionalIdAndDiaSemana(Long profissionalId, Integer diaSemana);

    // Lista toda a jornada semanal de um profissional, ordenada por dia e hora
    List<GradeHorario> findByProfissionalIdOrderByDiaSemanaAscHoraInicioAsc(Long profissionalId);
}
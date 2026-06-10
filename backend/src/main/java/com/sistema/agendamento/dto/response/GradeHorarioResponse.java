package com.sistema.agendamento.dto.response;

import java.time.LocalTime;

import com.sistema.agendamento.model.GradeHorario;

public record GradeHorarioResponse(
        Long id,
        Integer diaSemana,
        String diaSemanaTexto,
        LocalTime horaInicio,
        LocalTime horaFim
) {
    private static final String[] DIAS = {"", "Domingo", "Segunda-feira", "Terça-feira", "Quarta-feira", "Quinta-feira", "Sexta-feira", "Sábado"};

    public GradeHorarioResponse(GradeHorario grade) {
        this(
            grade.getId(),
            grade.getDiaSemana(),
            DIAS[grade.getDiaSemana()],
            grade.getHoraInicio(),
            grade.getHoraFim()
        );
    }
}

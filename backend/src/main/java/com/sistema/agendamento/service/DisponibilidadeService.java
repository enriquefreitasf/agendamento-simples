package com.sistema.agendamento.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.sistema.agendamento.model.Agendamento;
import com.sistema.agendamento.model.GradeHorario;
import com.sistema.agendamento.model.Servico;
import com.sistema.agendamento.repository.AgendamentoRepository;
import com.sistema.agendamento.repository.GradeHorarioRepository;
import com.sistema.agendamento.repository.ServicoRepository;

@Service
public class DisponibilidadeService {

    private final GradeHorarioRepository gradeHorarioRepository;
    private final AgendamentoRepository agendamentoRepository;
    private final ServicoRepository servicoRepository;

    public DisponibilidadeService(GradeHorarioRepository gradeHorarioRepository,
                                  AgendamentoRepository agendamentoRepository,
                                  ServicoRepository servicoRepository) {
        this.gradeHorarioRepository = gradeHorarioRepository;
        this.agendamentoRepository = agendamentoRepository;
        this.servicoRepository = servicoRepository;
    }

    public List<String> consultarDisponibilidade(Long profissionalId, LocalDate data, Long servicoId) {
        // 1. Buscar o serviço para obter a duração em minutos
        Servico servico = servicoRepository.findById(servicoId)
                .orElseThrow(() -> new RuntimeException("Serviço não encontrado"));
        int duracaoMinutos = servico.getDuracaoMinutos();

        // 2. Converter DayOfWeek do Java para convenção SQL Server (1=Domingo, 2=Segunda...7=Sábado)
        int diaSemana = converterDiaSemana(data.getDayOfWeek());

        // 3. Consultar a grade horária do profissional neste dia
        List<GradeHorario> grades = gradeHorarioRepository.findByProfissionalIdAndDiaSemana(profissionalId, diaSemana);
        if (grades.isEmpty()) {
            return List.of(); // Profissional não trabalha neste dia
        }

        // 4. Gerar todos os blocos possíveis baseados na duração do serviço
        List<LocalTime> todosOsBlocos = new ArrayList<>();
        for (GradeHorario grade : grades) {
            LocalTime slot = grade.getHoraInicio();
            while (slot.plusMinutes(duracaoMinutos).compareTo(grade.getHoraFim()) <= 0) {
                todosOsBlocos.add(slot);
                slot = slot.plusMinutes(duracaoMinutos);
            }
        }

        // 5. Buscar agendamentos existentes (não cancelados) do profissional nesta data
        LocalDateTime inicioDia = data.atStartOfDay();
        LocalDateTime fimDia = data.atTime(23, 59, 59);
        List<Agendamento> agendamentosExistentes = agendamentoRepository.findConflitosHorario(
                profissionalId, inicioDia, fimDia);

        // 6. Filtrar: remover blocos que conflitam com agendamentos existentes
        List<String> horariosLivres = new ArrayList<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm");

        for (LocalTime bloco : todosOsBlocos) {
            LocalDateTime inicioBloco = data.atTime(bloco);
            LocalDateTime fimBloco = inicioBloco.plusMinutes(duracaoMinutos);

            boolean conflita = agendamentosExistentes.stream().anyMatch(ag ->
                    ag.getDataHoraInicio().isBefore(fimBloco) && ag.getDataHoraFim().isAfter(inicioBloco)
            );

            if (!conflita) {
                horariosLivres.add(bloco.format(formatter));
            }
        }

        return horariosLivres;
    }

    /**
     * Converte o DayOfWeek do Java para a convenção numérica do SQL Server.
     * Java: MONDAY=1 ... SUNDAY=7
     * SQL Server: SUNDAY=1, MONDAY=2 ... SATURDAY=7
     */
    private int converterDiaSemana(DayOfWeek dayOfWeek) {
        return (dayOfWeek.getValue() % 7) + 1;
    }
}

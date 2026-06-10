package com.sistema.agendamento.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sistema.agendamento.dto.request.GradeHorarioRequest;
import com.sistema.agendamento.dto.response.GradeHorarioResponse;
import com.sistema.agendamento.model.GradeHorario;
import com.sistema.agendamento.model.Profissional;
import com.sistema.agendamento.repository.GradeHorarioRepository;
import com.sistema.agendamento.repository.ProfissionalRepository;

@Service
public class GradeHorarioService {

    private final GradeHorarioRepository gradeHorarioRepository;
    private final ProfissionalRepository profissionalRepository;

    public GradeHorarioService(GradeHorarioRepository gradeHorarioRepository,
                               ProfissionalRepository profissionalRepository) {
        this.gradeHorarioRepository = gradeHorarioRepository;
        this.profissionalRepository = profissionalRepository;
    }

    public List<GradeHorarioResponse> listarPorProfissional(Long profissionalId) {
        return gradeHorarioRepository.findByProfissionalIdOrderByDiaSemanaAscHoraInicioAsc(profissionalId)
                .stream()
                .map(GradeHorarioResponse::new)
                .toList();
    }

    @Transactional
    public GradeHorarioResponse salvar(GradeHorarioRequest request) {
        if (request.horaInicio().isAfter(request.horaFim()) || request.horaInicio().equals(request.horaFim())) {
            throw new RuntimeException("O horário de início deve ser anterior ao horário de fim.");
        }

        Profissional profissional = profissionalRepository.findById(request.profissionalId())
                .orElseThrow(() -> new RuntimeException("Profissional não encontrado."));

        // Verificar sobreposição de horários no mesmo dia
        List<GradeHorario> gradesExistentes = gradeHorarioRepository
                .findByProfissionalIdAndDiaSemana(request.profissionalId(), request.diaSemana());

        for (GradeHorario existente : gradesExistentes) {
            boolean sobrepoe = request.horaInicio().isBefore(existente.getHoraFim())
                    && request.horaFim().isAfter(existente.getHoraInicio());
            if (sobrepoe) {
                throw new RuntimeException("Este horário conflita com um bloco já cadastrado ("
                        + existente.getHoraInicio() + " - " + existente.getHoraFim() + ").");
            }
        }

        GradeHorario grade = new GradeHorario();
        grade.setProfissional(profissional);
        grade.setDiaSemana(request.diaSemana());
        grade.setHoraInicio(request.horaInicio());
        grade.setHoraFim(request.horaFim());

        GradeHorario salvo = gradeHorarioRepository.save(grade);
        return new GradeHorarioResponse(salvo);
    }

    @Transactional
    public void excluir(Long id, Long profissionalId) {
        GradeHorario grade = gradeHorarioRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Bloco de horário não encontrado."));

        if (!grade.getProfissional().getId().equals(profissionalId)) {
            throw new RuntimeException("Você não tem permissão para excluir este bloco.");
        }

        gradeHorarioRepository.delete(grade);
    }
}

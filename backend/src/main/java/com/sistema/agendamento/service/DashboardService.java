package com.sistema.agendamento.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.sistema.agendamento.repository.AuditoriaAgendamentoRepository;

@Service
public class DashboardService {

    private final AuditoriaAgendamentoRepository auditoriaRepository;

    public DashboardService(AuditoriaAgendamentoRepository auditoriaRepository) {
        this.auditoriaRepository = auditoriaRepository;
    }

    public Map<String, Object> obterTaxaMortalidade() {
        long mortalidade = auditoriaRepository.contarMortalidadePosAceite();
        long totalConfirmados = auditoriaRepository.contarTotalConfirmados();
        double percentual = totalConfirmados > 0 ? (mortalidade * 100.0 / totalConfirmados) : 0;

        Map<String, Object> resultado = new LinkedHashMap<>();
        resultado.put("canceladosPosAceite", mortalidade);
        resultado.put("totalConfirmados", totalConfirmados);
        resultado.put("percentual", Math.round(percentual * 100.0) / 100.0);
        return resultado;
    }

    public Map<String, Object> obterTaxaRejeicao() {
        long rejeicao = auditoriaRepository.contarRejeicaoImediata();
        long totalPendentes = auditoriaRepository.contarTotalPendentes();
        double percentual = totalPendentes > 0 ? (rejeicao * 100.0 / totalPendentes) : 0;

        Map<String, Object> resultado = new LinkedHashMap<>();
        resultado.put("rejeitadosImediatos", rejeicao);
        resultado.put("totalPendentes", totalPendentes);
        resultado.put("percentual", Math.round(percentual * 100.0) / 100.0);
        return resultado;
    }

    public List<Map<String, Object>> obterTrafegoPorDiaSemana() {
        String[] diasSemana = {"Domingo", "Segunda", "Terça", "Quarta", "Quinta", "Sexta", "Sábado"};
        List<Object[]> dados = auditoriaRepository.obterTrafegoPorDiaSemana();
        List<Map<String, Object>> resultado = new ArrayList<>();

        for (Object[] row : dados) {
            Map<String, Object> item = new LinkedHashMap<>();
            int diaIndex = ((Number) row[0]).intValue() - 1;
            item.put("diaSemana", diasSemana[Math.min(diaIndex, 6)]);
            item.put("diaSemanaNumero", ((Number) row[0]).intValue());
            item.put("statusNovo", (String) row[1]);
            item.put("quantidade", ((Number) row[2]).longValue());
            resultado.add(item);
        }
        return resultado;
    }
}

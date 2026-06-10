package com.sistema.agendamento.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sistema.agendamento.service.DashboardService;

@RestController
@RequestMapping("/api/admin/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/mortalidade")
    public ResponseEntity<Map<String, Object>> obterTaxaMortalidade() {
        return ResponseEntity.ok(dashboardService.obterTaxaMortalidade());
    }

    @GetMapping("/rejeicao")
    public ResponseEntity<Map<String, Object>> obterTaxaRejeicao() {
        return ResponseEntity.ok(dashboardService.obterTaxaRejeicao());
    }

    @GetMapping("/trafego")
    public ResponseEntity<List<Map<String, Object>>> obterTrafego() {
        return ResponseEntity.ok(dashboardService.obterTrafegoPorDiaSemana());
    }
}

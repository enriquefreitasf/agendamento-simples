package com.sistema.agendamento.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sistema.agendamento.dto.request.GradeHorarioRequest;
import com.sistema.agendamento.dto.response.GradeHorarioResponse;
import com.sistema.agendamento.service.GradeHorarioService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/grade-horario")
public class GradeHorarioController {

    private final GradeHorarioService service;

    public GradeHorarioController(GradeHorarioService service) {
        this.service = service;
    }

    @GetMapping("/profissional/{id}")
    public ResponseEntity<List<GradeHorarioResponse>> listarPorProfissional(@PathVariable Long id) {
        return ResponseEntity.ok(service.listarPorProfissional(id));
    }

    @PostMapping
    public ResponseEntity<GradeHorarioResponse> salvar(@RequestBody @Valid GradeHorarioRequest request) {
        GradeHorarioResponse response = service.salvar(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id, @RequestParam Long profissionalId) {
        service.excluir(id, profissionalId);
        return ResponseEntity.noContent().build();
    }
}

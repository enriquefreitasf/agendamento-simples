package com.sistema.agendamento.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sistema.agendamento.dto.request.ServicoRequest;
import com.sistema.agendamento.dto.response.ServicoResponse;
import com.sistema.agendamento.service.ServicoService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/servicos")
public class ServicoController {

    private final ServicoService service;

    public ServicoController(ServicoService service) {
        this.service = service;
    }

    // Lista serviços: se profissionalId fornecido, filtra; senão lista todos ativos
    @GetMapping
    public ResponseEntity<List<ServicoResponse>> listar(
            @RequestParam(required = false) Long profissionalId) {
        if (profissionalId != null) {
            return ResponseEntity.ok(service.listarPorProfissional(profissionalId));
        }
        return ResponseEntity.ok(service.listarAtivos());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ServicoResponse> buscarPorId(@PathVariable @NonNull Long id) {
        return ResponseEntity.ok(service.buscarPorId(id));
    }

    // Profissional cria serviço vinculado ao seu ID
    @PostMapping
    public ResponseEntity<ServicoResponse> cadastrar(@RequestBody @Valid ServicoRequest request) {
        ServicoResponse response = service.cadastrar(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Profissional atualiza serviço (valida pertencimento)
    @PutMapping("/{id}")
    public ResponseEntity<ServicoResponse> atualizar(
            @PathVariable @NonNull Long id,
            @RequestBody @Valid ServicoRequest request) {
        ServicoResponse response = service.atualizar(id, request.profissionalId(), request);
        return ResponseEntity.ok(response);
    }

    // Profissional desativa serviço (soft delete, valida pertencimento)
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> desativar(
            @PathVariable @NonNull Long id,
            @RequestParam Long profissionalId) {
        service.desativarLogicamente(id, profissionalId);
        return ResponseEntity.noContent().build();
    }
}
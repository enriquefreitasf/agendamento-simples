package com.sistema.agendamento.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sistema.agendamento.dto.request.AgendamentoRequest;
import com.sistema.agendamento.dto.response.AgendamentoResponse;
import com.sistema.agendamento.repository.projection.AgendaProfissionalProjection;
import com.sistema.agendamento.repository.projection.RelatorioAgendamentoProjection;
import com.sistema.agendamento.security.UsuarioDetailsImpl;
import com.sistema.agendamento.service.AgendamentoService;
import com.sistema.agendamento.service.DisponibilidadeService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/agendamentos")
public class AgendamentoController {

    private final AgendamentoService service;
    private final DisponibilidadeService disponibilidadeService;

    public AgendamentoController(AgendamentoService service, DisponibilidadeService disponibilidadeService) {
        this.service = service;
        this.disponibilidadeService = disponibilidadeService;
    }

    @GetMapping("/disponibilidade")
    public ResponseEntity<List<String>> consultarDisponibilidade(
            @RequestParam Long profissionalId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
            @RequestParam Long servicoId) {
        List<String> horariosLivres = disponibilidadeService.consultarDisponibilidade(profissionalId, data, servicoId);
        return ResponseEntity.ok(horariosLivres);
    }

    @PostMapping
    public ResponseEntity<AgendamentoResponse> criar(@RequestBody @Valid AgendamentoRequest request) {
        AgendamentoResponse response = service.criarAgendamento(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Cancelamento pelo Cliente (extrai perfil do JWT automaticamente)
    @PutMapping("/{id}/cancelar")
    public ResponseEntity<Void> cancelarAgendamento(@PathVariable Long id) {
        String perfil = extrairPerfilDoToken();
        Long usuarioId = extrairIdDoToken();
        service.cancelarAgendamento(id, perfil, usuarioId);
        return ResponseEntity.noContent().build();
    }

    // Aciona a View
    @GetMapping("/relatorio")
    public ResponseEntity<List<RelatorioAgendamentoProjection>> obterRelatorio() {
        return ResponseEntity.ok(service.gerarRelatorioViaView());
    }

    // Aciona a Function
    @GetMapping("/agenda-profissional/{idProfissional}")
    public ResponseEntity<List<AgendaProfissionalProjection>> obterAgendaProfissional(@PathVariable Long idProfissional) {
        return ResponseEntity.ok(service.obterAgendaViaFunction(idProfissional));
    }

    @GetMapping("/profissional/{id}")
    public ResponseEntity<List<AgendamentoResponse>> buscarPorProfissional(@PathVariable Long id) {
        List<AgendamentoResponse> agenda = service.buscarPorProfissional(id);
        return ResponseEntity.ok(agenda);
    }

    @GetMapping("/cliente/{id}")
    public ResponseEntity<List<AgendamentoResponse>> buscarPorCliente(@PathVariable Long id) {
        List<AgendamentoResponse> historico = service.buscarPorCliente(id);
        return ResponseEntity.ok(historico);
    }

    // Atualização de status pelo Profissional (aceitar/recusar/cancelar)
    @PutMapping("/{id}/status")
    public ResponseEntity<Void> atualizarStatus(
            @PathVariable Long id, 
            @RequestParam String status) {
        String perfil = extrairPerfilDoToken();
        Long usuarioId = extrairIdDoToken();
        service.atualizarStatus(id, status, perfil, usuarioId);
        return ResponseEntity.noContent().build();
    }

    /**
     * Intercepta o token JWT do SecurityContext e extrai o perfil (CLIENTE, PROFISSIONAL, ADMIN).
     */
    private String extrairPerfilDoToken() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UsuarioDetailsImpl userDetails) {
            return userDetails.getUsuario().getPerfil().name();
        }
        return "DESCONHECIDO";
    }

    /**
     * Extrai o ID do usuário autenticado a partir do token JWT.
     */
    private Long extrairIdDoToken() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UsuarioDetailsImpl userDetails) {
            return userDetails.getUsuario().getId();
        }
        return null;
    }
}
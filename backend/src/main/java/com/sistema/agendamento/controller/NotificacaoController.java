package com.sistema.agendamento.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sistema.agendamento.dto.response.NotificacaoResponse;
import com.sistema.agendamento.service.NotificacaoService;

@RestController
@RequestMapping("/api/notificacoes")
public class NotificacaoController {

    private final NotificacaoService service;

    public NotificacaoController(NotificacaoService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<NotificacaoResponse>> listarNaoLidas(@RequestParam Long usuarioId) {
        return ResponseEntity.ok(service.listarNaoLidas(usuarioId));
    }

    @GetMapping("/count")
    public ResponseEntity<Map<String, Long>> contarNaoLidas(@RequestParam Long usuarioId) {
        long total = service.contarNaoLidas(usuarioId);
        return ResponseEntity.ok(Map.of("total", total));
    }

    @PutMapping("/{id}/lida")
    public ResponseEntity<Void> marcarComoLida(@PathVariable Long id) {
        service.marcarComoLida(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/ler-todas")
    public ResponseEntity<Void> marcarTodasComoLidas(@RequestParam Long usuarioId) {
        service.marcarTodasComoLidas(usuarioId);
        return ResponseEntity.noContent().build();
    }
}

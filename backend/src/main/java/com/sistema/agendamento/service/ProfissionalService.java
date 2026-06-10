package com.sistema.agendamento.service;

import java.util.List;

import org.springframework.lang.NonNull;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sistema.agendamento.dto.request.ProfissionalRequest;
import com.sistema.agendamento.dto.response.ProfissionalResponse;
import com.sistema.agendamento.model.Profissional;
import com.sistema.agendamento.model.enums.PerfilUsuario;
import com.sistema.agendamento.repository.ProfissionalRepository;

@Service
public class ProfissionalService {

    private final ProfissionalRepository repository;
    private final ServicoService servicoService;
    private final PasswordEncoder passwordEncoder;

    public ProfissionalService(ProfissionalRepository repository, ServicoService servicoService, PasswordEncoder passwordEncoder) {
        this.repository = repository;
        this.servicoService = servicoService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public ProfissionalResponse cadastrar(ProfissionalRequest request) {
        Profissional profissional = new Profissional();

        // Dados da Tabela Mãe
        profissional.setNome(request.nome());
        profissional.setEmail(request.email());
        profissional.setSenhaHash(passwordEncoder.encode(request.senha()));
        profissional.setPerfil(PerfilUsuario.PROFISSIONAL);

        // Dados da Tabela Filha
        profissional.setBiografia(request.biografia());

        // Salva o profissional primeiro (gera o ID)
        Profissional salvo = repository.save(profissional);

        // Injeta serviços-semente automaticamente
        servicoService.criarServicosSemente(salvo);

        return new ProfissionalResponse(salvo);
    }

    public List<ProfissionalResponse> listarTodos() {
        return repository.findAll().stream()
                .map(ProfissionalResponse::new)
                .toList();
    }

    public ProfissionalResponse buscarPorId(@NonNull Long id) {
        Profissional profissional = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Profissional não encontrado."));
        return new ProfissionalResponse(profissional);
    }
}
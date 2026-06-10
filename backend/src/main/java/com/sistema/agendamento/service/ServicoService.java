package com.sistema.agendamento.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sistema.agendamento.dto.request.ServicoRequest;
import com.sistema.agendamento.dto.response.ServicoResponse;
import com.sistema.agendamento.model.Profissional;
import com.sistema.agendamento.model.Servico;
import com.sistema.agendamento.repository.ProfissionalRepository;
import com.sistema.agendamento.repository.ServicoRepository;

@Service
public class ServicoService {

    private final ServicoRepository repository;
    private final ProfissionalRepository profissionalRepository;

    public ServicoService(ServicoRepository repository, ProfissionalRepository profissionalRepository) {
        this.repository = repository;
        this.profissionalRepository = profissionalRepository;
    }

    // =========================================================================
    // CRUD FILTRADO POR PROFISSIONAL
    // =========================================================================

    @Transactional
    public List<ServicoResponse> listarPorProfissional(Long profissionalId) {
        List<Servico> servicos = repository.findByProfissionalIdAndAtivoTrue(profissionalId);

        // Auto-provisiona sementes para profissionais que ainda não possuem serviços
        if (servicos.isEmpty()) {
            Profissional profissional = profissionalRepository.findById(profissionalId).orElse(null);
            if (profissional != null) {
                criarServicosSemente(profissional);
                servicos = repository.findByProfissionalIdAndAtivoTrue(profissionalId);
            }
        }

        return servicos.stream()
                .map(ServicoResponse::new)
                .toList();
    }

    public List<ServicoResponse> listarAtivos() {
        return repository.findByAtivoTrue()
                .stream()
                .map(ServicoResponse::new)
                .toList();
    }

    public ServicoResponse buscarPorId(@NonNull Long id) {
        Servico servico = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Serviço não encontrado na base de dados."));
        return new ServicoResponse(servico);
    }

    @Transactional
    public ServicoResponse cadastrar(ServicoRequest request) {
        Profissional profissional = profissionalRepository.findById(request.profissionalId())
                .orElseThrow(() -> new RuntimeException("Profissional não encontrado."));

        Servico servico = new Servico();
        servico.setNome(request.nome());
        servico.setDescricao(request.descricao());
        servico.setDuracaoMinutos(request.duracaoMinutos());
        servico.setPreco(request.preco());
        servico.setAtivo(true);
        servico.setProfissional(profissional);

        Servico salvo = repository.save(servico);
        return new ServicoResponse(salvo);
    }

    @Transactional
    public ServicoResponse atualizar(Long id, Long profissionalId, ServicoRequest request) {
        Servico servico = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Serviço não encontrado."));

        // Valida pertencimento: o serviço deve pertencer ao profissional logado
        if (!servico.getProfissional().getId().equals(profissionalId)) {
            throw new RuntimeException("Este serviço não pertence ao profissional logado.");
        }

        servico.setNome(request.nome());
        servico.setDescricao(request.descricao());
        servico.setDuracaoMinutos(request.duracaoMinutos());
        servico.setPreco(request.preco());

        Servico salvo = repository.save(servico);
        return new ServicoResponse(salvo);
    }

    @Transactional
    public void desativarLogicamente(@NonNull Long id, Long profissionalId) {
        Servico servico = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Serviço não encontrado."));

        // Valida pertencimento
        if (!servico.getProfissional().getId().equals(profissionalId)) {
            throw new RuntimeException("Este serviço não pertence ao profissional logado.");
        }

        servico.setAtivo(false);
        repository.save(servico);
    }

    // =========================================================================
    // INJEÇÃO DE SEMENTES (Serviços padrão para novos profissionais)
    // =========================================================================

    @Transactional
    public void criarServicosSemente(Profissional profissional) {
        Servico s1 = new Servico();
        s1.setNome("Atendimento Padrão");
        s1.setDescricao("Serviço básico com duração de 30 minutos.");
        s1.setDuracaoMinutos(30);
        s1.setPreco(new BigDecimal("50.00"));
        s1.setAtivo(true);
        s1.setProfissional(profissional);

        Servico s2 = new Servico();
        s2.setNome("Serviço Especializado");
        s2.setDescricao("Atendimento completo com duração de 60 minutos.");
        s2.setDuracaoMinutos(60);
        s2.setPreco(new BigDecimal("100.00"));
        s2.setAtivo(true);
        s2.setProfissional(profissional);

        Servico s3 = new Servico();
        s3.setNome("Serviço Premium");
        s3.setDescricao("Experiência exclusiva com duração de 90 minutos.");
        s3.setDuracaoMinutos(90);
        s3.setPreco(new BigDecimal("180.00"));
        s3.setAtivo(true);
        s3.setProfissional(profissional);

        repository.saveAll(List.of(s1, s2, s3));
    }
}
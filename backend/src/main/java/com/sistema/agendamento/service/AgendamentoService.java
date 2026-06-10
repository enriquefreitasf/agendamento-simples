package com.sistema.agendamento.service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sistema.agendamento.dto.request.AgendamentoRequest;
import com.sistema.agendamento.dto.response.AgendamentoResponse;
import com.sistema.agendamento.model.Agendamento;
import com.sistema.agendamento.model.AuditoriaAgendamento;
import com.sistema.agendamento.model.Cliente;
import com.sistema.agendamento.model.Profissional;
import com.sistema.agendamento.model.Servico;
import com.sistema.agendamento.model.enums.StatusAgendamento;
import com.sistema.agendamento.repository.AgendamentoRepository;
import com.sistema.agendamento.repository.AuditoriaAgendamentoRepository;
import com.sistema.agendamento.repository.ClienteRepository;
import com.sistema.agendamento.repository.ProfissionalRepository;
import com.sistema.agendamento.repository.ServicoRepository;
import com.sistema.agendamento.repository.projection.AgendaProfissionalProjection;
import com.sistema.agendamento.repository.projection.RelatorioAgendamentoProjection;

@Service
public class AgendamentoService {

    private final AgendamentoRepository repository;
    private final ClienteRepository clienteRepository;
    private final ProfissionalRepository profissionalRepository;
    private final ServicoRepository servicoRepository;
    private final NotificacaoService notificacaoService;
    private final AuditoriaAgendamentoRepository auditoriaRepository;

    public AgendamentoService(AgendamentoRepository repository, ClienteRepository clienteRepository, 
                              ProfissionalRepository profissionalRepository, ServicoRepository servicoRepository,
                              NotificacaoService notificacaoService, AuditoriaAgendamentoRepository auditoriaRepository) {
        this.repository = repository;
        this.clienteRepository = clienteRepository;
        this.profissionalRepository = profissionalRepository;
        this.servicoRepository = servicoRepository;
        this.notificacaoService = notificacaoService;
        this.auditoriaRepository = auditoriaRepository;
    }

    @Transactional
    public AgendamentoResponse criarAgendamento(AgendamentoRequest request) {
        // 1. Validar existência das entidades no banco
       Cliente cliente = clienteRepository.findById(java.util.Objects.requireNonNull(request.idCliente()))
                .orElseThrow(() -> new RuntimeException("Cliente não encontrado"));
        
        Profissional profissional = profissionalRepository.findById(java.util.Objects.requireNonNull(request.idProfissional()))
                .orElseThrow(() -> new RuntimeException("Profissional não encontrado"));
                
        Servico servico = servicoRepository.findById(java.util.Objects.requireNonNull(request.idServico()))
                .orElseThrow(() -> new RuntimeException("Serviço não encontrado"));

        // 2. Calcular o tempo de fim (Matemática pura baseada na duração)
        LocalDateTime inicio = request.dataHoraInicio();
        LocalDateTime fim = inicio.plusMinutes(servico.getDuracaoMinutos());

        // 3. Validar choque de horários (Regra de Negócio)
        List<Agendamento> conflitos = repository.findConflitosHorario(profissional.getId(), inicio, fim);
        if (!conflitos.isEmpty()) {
            throw new RuntimeException("O profissional já possui um agendamento neste horário.");
        }

        // 4. Salvar na base
        Agendamento agendamento = new Agendamento();
        agendamento.setCliente(cliente);
        agendamento.setProfissional(profissional);
        agendamento.setServico(servico);
        agendamento.setDataHoraInicio(inicio);
        agendamento.setDataHoraFim(fim);
        agendamento.setStatus(StatusAgendamento.PENDENTE);

        Agendamento salvo = repository.save(agendamento);

        // Auditoria: registrar criação do agendamento
        auditoriaRepository.save(new AuditoriaAgendamento(
                salvo.getId(), null, "PENDENTE", request.idCliente()
        ));

        // Notificar o profissional sobre o novo agendamento
        notificacaoService.criarNotificacao(
                profissional.getId(),
                "Novo agendamento recebido de " + cliente.getNome() + " para " + servico.getNome() + "."
        );

        return new AgendamentoResponse(salvo);
    }

    // =========================================================================
    // REQUISITOS DO PROJETO DE EXTENSÃO (SQL NATIVO)
    // =========================================================================

    @Transactional
    public void cancelarAgendamento(Long idAgendamento, String perfilSolicitante, Long usuarioId) {
        Agendamento agendamento = repository.findById(idAgendamento)
                .orElseThrow(() -> new RuntimeException("Agendamento não encontrado."));

        // Validação: só pode cancelar se PENDENTE ou CONFIRMADO
        if (agendamento.getStatus() != StatusAgendamento.PENDENTE &&
            agendamento.getStatus() != StatusAgendamento.CONFIRMADO) {
            throw new RuntimeException("Este agendamento não pode mais ser cancelado.");
        }

        // Barreira temporal: mínimo 1 hora de antecedência
        long minutosAteInicio = ChronoUnit.MINUTES.between(LocalDateTime.now(), agendamento.getDataHoraInicio());
        if (minutosAteInicio < 60) {
            throw new RuntimeException("Cancelamentos só são permitidos com no mínimo 1 hora de antecedência.");
        }

        // Capturar status antes da alteração
        String statusAnterior = agendamento.getStatus().name();

        // Registrar autoria do cancelamento
        agendamento.setStatus(StatusAgendamento.CANCELADO);
        agendamento.setCanceladoPor(perfilSolicitante);
        repository.save(agendamento);

        // Auditoria: registrar cancelamento
        auditoriaRepository.save(new AuditoriaAgendamento(
                idAgendamento, statusAnterior, "CANCELADO", usuarioId
        ));

        // Notificação dinâmica baseada em quem cancelou
        if ("CLIENTE".equals(perfilSolicitante)) {
            notificacaoService.criarNotificacao(
                    agendamento.getProfissional().getId(),
                    "O cliente " + agendamento.getCliente().getNome() + " cancelou um agendamento."
            );
        } else {
            notificacaoService.criarNotificacao(
                    agendamento.getCliente().getId(),
                    "O profissional " + agendamento.getProfissional().getNome() + " cancelou seu agendamento."
            );
        }
    }

    public List<RelatorioAgendamentoProjection> gerarRelatorioViaView() {
        // Consome a View complexa, ideal para exportação futura no Excel (Etapa 4)
        return repository.obterRelatorioViaView();
    }

    public List<AgendaProfissionalProjection> obterAgendaViaFunction(Long idProfissional) {
        // Consome a Table-Valued Function
        return repository.obterAgendaViaFunction(idProfissional);
    }
    public List<AgendamentoResponse> buscarPorProfissional(Long profissionalId) {
        return repository.findByProfissionalId(profissionalId).stream()
                .map(AgendamentoResponse::new) // Converte a Entidade para DTO
                .toList();
    }
    public List<AgendamentoResponse> buscarPorCliente(Long clienteId) {
        return repository.findByClienteId(clienteId).stream()
                .map(AgendamentoResponse::new)
                .toList();
    }
    @Transactional
    public void atualizarStatus(Long id, String novoStatus, String perfilSolicitante, Long usuarioId) {
        Agendamento agendamento = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Agendamento não encontrado."));

        String statusAnteriorStr = agendamento.getStatus().name();
        StatusAgendamento statusNovo = StatusAgendamento.valueOf(novoStatus.toUpperCase());

        // Se for cancelamento, aplica barreira temporal e registra autoria
        if (statusNovo == StatusAgendamento.CANCELADO) {
            if (agendamento.getStatus() != StatusAgendamento.PENDENTE &&
                agendamento.getStatus() != StatusAgendamento.CONFIRMADO) {
                throw new RuntimeException("Este agendamento não pode mais ser cancelado.");
            }

            long minutosAteInicio = ChronoUnit.MINUTES.between(LocalDateTime.now(), agendamento.getDataHoraInicio());
            if (minutosAteInicio < 60) {
                throw new RuntimeException("Cancelamentos só são permitidos com no mínimo 1 hora de antecedência.");
            }

            agendamento.setCanceladoPor(perfilSolicitante);
        }

        agendamento.setStatus(statusNovo);
        repository.save(agendamento);

        // Auditoria: registrar mudança de status
        auditoriaRepository.save(new AuditoriaAgendamento(
                id, statusAnteriorStr, statusNovo.name(), usuarioId
        ));

        // Notificação para a parte oposta
        if (statusNovo == StatusAgendamento.CANCELADO) {
            if ("PROFISSIONAL".equals(perfilSolicitante)) {
                notificacaoService.criarNotificacao(
                        agendamento.getCliente().getId(),
                        "O profissional " + agendamento.getProfissional().getNome() + " cancelou seu agendamento."
                );
            } else {
                notificacaoService.criarNotificacao(
                        agendamento.getProfissional().getId(),
                        "O cliente " + agendamento.getCliente().getNome() + " cancelou um agendamento."
                );
            }
        } else {
            notificacaoService.criarNotificacao(
                    agendamento.getCliente().getId(),
                    "Seu agendamento foi " + novoStatus.toLowerCase() + "."
            );
        }
    }
}
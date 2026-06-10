package com.sistema.agendamento.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sistema.agendamento.model.Servico;

public interface ServicoRepository extends JpaRepository<Servico, Long> {

    // Traz apenas serviços ativos (catálogo geral)
    List<Servico> findByAtivoTrue();

    // Traz serviços ativos de um profissional específico
    List<Servico> findByProfissionalIdAndAtivoTrue(Long profissionalId);

    // Traz todos os serviços de um profissional (inclusive inativos)
    List<Servico> findByProfissionalId(Long profissionalId);
}
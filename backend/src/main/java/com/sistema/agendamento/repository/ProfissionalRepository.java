package com.sistema.agendamento.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sistema.agendamento.model.Profissional;

public interface ProfissionalRepository extends JpaRepository<Profissional, Long> {
    // findByServicosId removido — modelo ManyToMany substituído por OneToMany
}

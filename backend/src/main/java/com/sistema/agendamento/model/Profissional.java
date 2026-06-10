package com.sistema.agendamento.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "tb_profissional")
@PrimaryKeyJoinColumn(name = "id_usuario") // Diz ao Java que o ID dele é o mesmo ID da tabela mãe
@Getter
@Setter
public class Profissional extends Usuario {

    @Column(length = 500)
    private String biografia;

    // Relacionamento 1:N — cada serviço pertence a este profissional
    @OneToMany(mappedBy = "profissional", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Servico> servicos = new ArrayList<>();
}
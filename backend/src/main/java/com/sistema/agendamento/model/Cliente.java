package com.sistema.agendamento.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "tb_cliente")
@PrimaryKeyJoinColumn(name = "id_usuario")
@Getter
@Setter
public class Cliente extends Usuario {

    @Column(length = 20)
    private String telefone;
}
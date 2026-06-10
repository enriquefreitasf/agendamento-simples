package com.sistema.agendamento.dto.response;

import java.util.ArrayList;
import java.util.List;

import com.sistema.agendamento.model.Profissional;

public record ProfissionalResponse(
    Long id,
    String nome,
    String email,
    String biografia,
    List<ServicoResponse> servicos
    
) {
    public ProfissionalResponse(Profissional profissional) {
        this(profissional.getId(), profissional.getNome(), profissional.getEmail(), 
             profissional.getBiografia(),
             profissional.getServicos() != null ?
                        profissional.getServicos().stream().map(ServicoResponse::new).toList() :
                        new ArrayList<>()
             );
    }
}
package com.sistema.agendamento.service;

import java.util.List;

import org.springframework.lang.NonNull;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.sistema.agendamento.dto.request.ClienteRequest;
import com.sistema.agendamento.dto.response.ClienteResponse;
import com.sistema.agendamento.model.Cliente;
import com.sistema.agendamento.model.enums.PerfilUsuario;
import com.sistema.agendamento.repository.ClienteRepository;

@Service
public class ClienteService {

    private final ClienteRepository repository;
    private final PasswordEncoder passwordEncoder;

    public ClienteService(ClienteRepository repository, PasswordEncoder passwordEncoder) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    public ClienteResponse cadastrar(ClienteRequest request) {
        Cliente cliente = new Cliente();
        cliente.setNome(request.nome());
        cliente.setEmail(request.email());
        
        // A senha jamais é salva em texto puro. O BCrypt entra em ação aqui.
        cliente.setSenhaHash(passwordEncoder.encode(request.senha()));
        cliente.setPerfil(PerfilUsuario.CLIENTE);
        
        // Atributos específicos da tabela filha
        cliente.setTelefone(request.telefone());

        Cliente salvo = repository.save(cliente);
        return new ClienteResponse(salvo);
    }

    public ClienteResponse buscarPorId(@NonNull Long id) {
        Cliente cliente = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Cliente não encontrado."));
        return new ClienteResponse(cliente);
    }

    public List<ClienteResponse> listarTodos() {
        return repository.findAll().stream()
                .map(ClienteResponse::new)
                .toList();
    }
}
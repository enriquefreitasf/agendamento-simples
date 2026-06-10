package com.sistema.agendamento.service;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import com.sistema.agendamento.dto.request.LoginRequest;
import com.sistema.agendamento.dto.response.TokenResponse;
import com.sistema.agendamento.model.Usuario;
import com.sistema.agendamento.security.TokenService;
import com.sistema.agendamento.security.UsuarioDetailsImpl;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final TokenService tokenService;

    public AuthService(AuthenticationManager authenticationManager, TokenService tokenService) {
        this.authenticationManager = authenticationManager;
        this.tokenService = tokenService;
    }

    public TokenResponse autenticar(LoginRequest request) {
        // Cria um token temporário com o e-mail e senha que vieram do Front-End/Postman
        var usernamePassword = new UsernamePasswordAuthenticationToken(request.email(), request.senha());
        
        // O AuthenticationManager vai até o banco (via AutenticacaoService) bater a senha
        Authentication auth = authenticationManager.authenticate(usernamePassword);

        // Se passou da linha acima, a senha está correta. Extraímos o usuário.
        UsuarioDetailsImpl userDetails = (UsuarioDetailsImpl) auth.getPrincipal();
        Usuario usuario = userDetails.getUsuario();

        // Geramos o JWT real criptografado
        String token = tokenService.gerarToken(usuario);

        // Devolvemos o DTO limpo, sem expor dados sensíveis
        return new TokenResponse(
                token,
                "Bearer",
                usuario.getNome(),
                usuario.getPerfil().name()
        );
    }
}
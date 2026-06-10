// =========================================================================
// GUARDA DE SESSÃO: Se já existe um token válido, redireciona sem pedir login
// =========================================================================
(function verificarSessaoExistente() {
    const token = obterToken();
    if (!token) return; // Sem token, permanece na tela de login

    const payload = decodificarJwt(token);
    if (!payload || !payload.perfil) {
        removerToken(); // Token corrompido, limpa e deixa o login aparecer
        return;
    }

    // Verifica se o token expirou (campo 'exp' em segundos Unix)
    if (payload.exp && (payload.exp * 1000) < Date.now()) {
        removerToken(); // Token expirado, limpa
        return;
    }

    // Token válido — redireciona para o painel correto
    const perfil = payload.perfil;
    if (perfil === 'ADMIN') {
        window.location.href = 'dashboard.html';
    } else if (perfil === 'CLIENTE') {
        window.location.href = 'cliente.html';
    } else if (perfil === 'PROFISSIONAL') {
        window.location.href = 'profissional.html';
    }
})();

// =========================================================================
// FORMULÁRIO DE LOGIN
// =========================================================================
document.getElementById('loginForm').addEventListener('submit', async function(event) {
    event.preventDefault(); // Impede a página de recarregar (comportamento padrão do HTML)

    const emailDigitado = document.getElementById('email').value;
    const senhaDigitada = document.getElementById('senha').value;
    const alertaErro = document.getElementById('alertaErro');

    // Esconde o alerta de erro caso esteja visível de uma tentativa anterior
    alertaErro.classList.add('d-none');

    try {
        // Dispara a requisição HTTP POST para o Java
        const resposta = await fetch(`${API_BASE_URL}/auth/login`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            body: JSON.stringify({
                email: emailDigitado,
                senha: senhaDigitada
            })
        });

        if (resposta.ok) {
            const dados = await resposta.json();
            salvarToken(dados.token);
            
            // Lemos a verdade contida no token
            const cargaDados = decodificarJwt(dados.token);
            
            // Extraímos o perfil
            const perfil = cargaDados.perfil || cargaDados.role || cargaDados.authorities;

            // Roteamento baseado na essência do usuário
            if (perfil === 'ADMIN' || perfil.includes('ADMIN')) {
                window.location.href = 'dashboard.html';
            } else if (perfil === 'CLIENTE' || perfil.includes('CLIENTE')) {
                window.location.href = 'cliente.html';
            } else if (perfil === 'PROFISSIONAL' || perfil.includes('PROFISSIONAL')) {
                window.location.href = 'profissional.html';
            } else {
                alertaErro.textContent = 'Perfil não reconhecido pelo sistema.';
                alertaErro.classList.remove('d-none');
            }
        } else {
            // Se o Java negou (Erro 403), mostramos a mensagem na tela
            alertaErro.textContent = 'Credenciais inválidas. Verifique seu e-mail e senha.';
            alertaErro.classList.remove('d-none');
        }
    } catch (erro) {
        // Se o servidor Java estiver desligado
        alertaErro.textContent = 'Erro ao conectar com o servidor. O Back-End está rodando?';
        alertaErro.classList.remove('d-none');
    }
});
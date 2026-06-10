// =========================================================================
// MÁSCARAS DE INPUT (Visual do Usuário)
// =========================================================================
const inputTelefone = document.getElementById('telefone');

inputTelefone.addEventListener('input', function(e) {
    let valor = e.target.value.replace(/\D/g, ''); 
    if (valor.length > 11) valor = valor.slice(0, 11); 
    
    // Aplica a formatação (XX) XXXXX-XXXX
    valor = valor.replace(/^(\d{2})(\d)/g, '($1) $2');
    valor = valor.replace(/(\d)(\d{4})$/, '$1-$2');
    
    e.target.value = valor;
});

const selectTipo = document.getElementById('tipoUsuario');
const btnSalvar = document.getElementById('btnSalvar');
const divCliente = document.getElementById('camposCliente');
const divProfissional = document.getElementById('camposProfissional');

// 1. Lógica Visual: Exibir campos corretos baseado na escolha
selectTipo.addEventListener('change', function() {
    btnSalvar.disabled = false; // Libera o botão
    
    if (this.value === 'CLIENTE') {
        divCliente.classList.remove('d-none');
        divProfissional.classList.add('d-none');
    } else if (this.value === 'PROFISSIONAL') {
        divProfissional.classList.remove('d-none');
        divCliente.classList.add('d-none');
    }
});

// 2. Transação de Dados
document.getElementById('formRegistro').addEventListener('submit', async function(event) {
    event.preventDefault();

    const alerta = document.getElementById('alertaRegistro');
    alerta.classList.add('d-none');
    
    const tipo = selectTipo.value;
    let endpoint = '';
    let payload = {
        nome: document.getElementById('nome').value,
        email: document.getElementById('email').value,
        senha: document.getElementById('senha').value
    };

    // Estrutura o objeto de acordo com a entidade
    if (tipo === 'CLIENTE') {
        endpoint = '/clientes';
        payload.telefone = document.getElementById('telefone').value.replace(/\D/g, '');
    } else {
        endpoint = '/profissionais';
        payload.biografia = document.getElementById('biografia').value;
    }

    try {
        const resposta = await fetch(`${API_BASE_URL}${endpoint}`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });

        if (resposta.status === 201 || resposta.ok) {
            alerta.textContent = 'Conta criada com sucesso! Redirecionando para o login...';
            alerta.classList.remove('alert-danger');
            alerta.classList.add('alert-success');
            alerta.classList.remove('d-none');
            
            setTimeout(() => {
                window.location.href = 'index.html';
            }, 2000);
            
        } else if (resposta.status === 500) {
            alerta.textContent = 'Aviso: O E-mail ou Telefone inserido já está cadastrado em nosso sistema.';
            alerta.classList.add('alert-danger');
            alerta.classList.remove('d-none');
            
        } else {
            const dados = await resposta.json().catch(() => null);
            alerta.textContent = dados?.erro || 'Falha ao processar o cadastro. Verifique os dados.';
            alerta.classList.add('alert-danger');
            alerta.classList.remove('d-none');
        }
    } catch (erro) {
        alerta.textContent = 'Falha crítica na comunicação com o servidor central.';
        alerta.classList.add('alert-danger');
        alerta.classList.remove('d-none');
    }
});
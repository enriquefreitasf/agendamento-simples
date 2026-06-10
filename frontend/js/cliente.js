document.addEventListener('DOMContentLoaded', async () => {
    const token = obterToken();
    if (!token) {
        window.location.href = 'index.html';
        return;
    }

    const payload = decodificarJwt(token);
    if (!payload || !payload.id) {
        removerToken();
        window.location.href = 'index.html';
        return;
    }

    // Verifica expiração do token
    if (payload.exp && (payload.exp * 1000) < Date.now()) {
        removerToken();
        window.location.href = 'index.html';
        return;
    }

    const idClienteLogado = payload.id;

    // Reconstrói o nome do usuário no navbar
    const elNome = document.getElementById('nomeClienteLogado');
    if (elNome) {
        const primeiroNome = payload.nome ? payload.nome.split(' ')[0] : 'Cliente';
        elNome.textContent = primeiroNome;
    }

    // Carrega o Histórico do Cliente
    carregarHistoricoCliente(token, idClienteLogado);
    
    // Carrega o assistente de agendamento (Profissional → Serviço → Data → Hora)
    carregarAssistenteAgendamento(token);
    
    // Configura o ouvinte para disparar o cadastro do agendamento
    configurarSubmissaoAgendamento(token, idClienteLogado);

    // Polling automático: atualiza o histórico a cada 15 segundos
    setInterval(() => carregarHistoricoCliente(token, idClienteLogado), 15000);

    // Inicializar notificações
    inicializarNotificacoes();
});

// =========================================================================
// HISTÓRICO DO CLIENTE (A Tabela Principal)
// =========================================================================
async function carregarHistoricoCliente(token, idCliente) {
    const tabela = document.getElementById('tabelaHistorico');
    try {
        const resposta = await fetch(`${API_BASE_URL}/agendamentos/cliente/${idCliente}`, {
            headers: { 'Authorization': `Bearer ${token}` }
        });

        if (resposta.ok) {
            const historico = await resposta.json();
            if (historico.length === 0) return;

            tabela.innerHTML = ''; 
            historico.forEach(a => {
                let badgeColor = a.status === 'PENDENTE' ? 'bg-warning' : (a.status === 'CONFIRMADO' ? 'bg-success' : 'bg-danger');
                let dataFormatada = new Date(a.dataHoraInicio).toLocaleString('pt-BR');

                // Etiqueta de autoria para cancelamentos
                let statusLabel = `<span class="badge ${badgeColor}">${a.status}</span>`;
                if (a.status === 'CANCELADO' && a.canceladoPor) {
                    statusLabel += `<br><small class="text-muted">pelo ${a.canceladoPor === 'CLIENTE' ? 'Cliente' : 'Profissional'}</small>`;
                }

                // Cancelar disponível para PENDENTE e CONFIRMADO
                let acoes = '<span class="text-muted">—</span>';
                if (a.status === 'PENDENTE' || a.status === 'CONFIRMADO') {
                    acoes = `<button class="btn btn-sm btn-outline-danger" onclick="cancelarAgendamento(${a.id})">Cancelar</button>`;
                }

                tabela.innerHTML += `
                    <tr class="align-middle" data-id="${a.id}">
                        <td><strong>${a.nomeProfissional}</strong></td>
                        <td>${a.nomeServico}</td>
                        <td>${dataFormatada}</td>
                        <td class="celula-status">${statusLabel}</td>
                        <td class="text-center celula-acoes">${acoes}</td>
                    </tr>
                `;
            });
        }
    } catch (e) {
        console.error("Erro ao buscar histórico:", e);
    }
}

async function carregarAssistenteAgendamento(token) {
    const selectProfissional = document.getElementById('selectProfissional');
    const selectServico = document.getElementById('selectServico');
    const inputData = document.getElementById('inputData');
    const selectHorario = document.getElementById('selectHorario');

    try {
        // 1. Carrega todos os profissionais ao abrir
        const res = await fetch(`${API_BASE_URL}/profissionais`, {
            headers: { 'Authorization': `Bearer ${token}` }
        });
        
        if (res.ok) {
            const profissionais = await res.json();
            selectProfissional.innerHTML = '<option value="" selected disabled>Escolha um profissional...</option>';
            profissionais.forEach(p => {
                selectProfissional.innerHTML += `<option value="${p.id}">${p.nome}</option>`;
            });
        }

        // 2. Quando o cliente escolhe o profissional, buscamos os serviços DELE
        selectProfissional.addEventListener('change', async (e) => {
            const idProfissional = e.target.value;
            selectServico.innerHTML = '<option value="" selected disabled>Buscando serviços...</option>';
            selectServico.disabled = true;
            
            // Reset campos seguintes
            inputData.value = '';
            inputData.disabled = true;
            selectHorario.innerHTML = '<option value="">Selecione a data primeiro</option>';
            selectHorario.disabled = true;

            const resServicos = await fetch(`${API_BASE_URL}/servicos?profissionalId=${idProfissional}`, {
                headers: { 'Authorization': `Bearer ${token}` }
            });

            if (resServicos.ok) {
                const servicos = await resServicos.json();
                if (servicos.length === 0) {
                    selectServico.innerHTML = '<option value="" selected disabled>Este profissional não possui serviços</option>';
                } else {
                    selectServico.innerHTML = '<option value="" selected disabled>Escolha o serviço...</option>';
                    servicos.forEach(s => {
                        selectServico.innerHTML += `<option value="${s.id}">${s.nome} - ${s.duracaoMinutos}min - R$ ${s.preco.toFixed(2)}</option>`;
                    });
                    selectServico.disabled = false;
                }
            }
        });

        // 3. Quando o cliente escolhe o serviço, habilitamos a data
        selectServico.addEventListener('change', () => {
            inputData.disabled = false;
            inputData.value = '';
            selectHorario.innerHTML = '<option value="">Selecione a data primeiro</option>';
            selectHorario.disabled = true;
        });

        // 4. Quando o cliente escolhe a data, buscamos horários disponíveis
        inputData.addEventListener('change', () => {
            carregarHorariosDisponiveis(token);
        });

    } catch (e) {
        console.error("Erro ao carregar assistente de agendamento:", e);
    }
}

// =========================================================================
// BUSCA DE HORÁRIOS DISPONÍVEIS (GET /disponibilidade)
// =========================================================================
async function carregarHorariosDisponiveis(token) {
    const profissionalId = document.getElementById('selectProfissional').value;
    const servicoId = document.getElementById('selectServico').value;
    const data = document.getElementById('inputData').value;
    const selectHorario = document.getElementById('selectHorario');

    if (!profissionalId || !data || !servicoId) {
        selectHorario.innerHTML = '<option value="">Preencha todos os campos anteriores</option>';
        selectHorario.disabled = true;
        return;
    }

    selectHorario.innerHTML = '<option value="">Buscando horários...</option>';
    selectHorario.disabled = true;
    selectHorario.classList.add('select-horario-loading');

    try {
        const resposta = await fetch(
            `${API_BASE_URL}/agendamentos/disponibilidade?profissionalId=${profissionalId}&data=${data}&servicoId=${servicoId}`,
            { headers: { 'Authorization': `Bearer ${token}` } }
        );

        selectHorario.classList.remove('select-horario-loading');

        if (resposta.ok) {
            const horarios = await resposta.json();

            if (horarios.length === 0) {
                selectHorario.innerHTML = '<option value="">Nenhum horário disponível nesta data</option>';
                selectHorario.disabled = true;
            } else {
                selectHorario.innerHTML = '<option value="" selected disabled>Selecione o horário...</option>';
                horarios.forEach(h => {
                    selectHorario.innerHTML += `<option value="${h}">${h}</option>`;
                });
                selectHorario.disabled = false;
            }
        } else {
            selectHorario.innerHTML = '<option value="">Erro ao buscar horários</option>';
        }
    } catch (e) {
        selectHorario.classList.remove('select-horario-loading');
        selectHorario.innerHTML = '<option value="">Erro de conexão</option>';
        console.error("Erro ao buscar disponibilidade:", e);
    }
}

// =========================================================================
// O DISPARO DA CRIAÇÃO DO AGENDAMENTO (POST)
// =========================================================================
function configurarSubmissaoAgendamento(token, idCliente) {
    document.getElementById('formNovoAgendamento').addEventListener('submit', async function(e) {
        e.preventDefault();
        
        const btnSubmit = document.getElementById('btnConfirmarAgendamento');
        btnSubmit.disabled = true;
        btnSubmit.innerHTML = '<i class="fas fa-spinner fa-spin me-2"></i>Processando...';

        const idServico = document.getElementById('selectServico').value;
        const idProfissional = document.getElementById('selectProfissional').value;
        const data = document.getElementById('inputData').value;
        const horario = document.getElementById('selectHorario').value;

        // Combina data + horário para formar dataHoraInicio (ex: "2026-06-08T14:30")
        const dataHoraInicio = `${data}T${horario}`;

        const payloadAgendamento = {
            idCliente: idCliente,
            idProfissional: parseInt(idProfissional),
            idServico: parseInt(idServico),
            dataHoraInicio: dataHoraInicio
        };

        try {
            const resposta = await fetch(`${API_BASE_URL}/agendamentos`, {
                method: 'POST',
                headers: { 
                    'Content-Type': 'application/json',
                    'Authorization': `Bearer ${token}` 
                },
                body: JSON.stringify(payloadAgendamento)
            });

            if (resposta.status === 201 || resposta.ok) {
                // Fecha o Modal do Bootstrap
                const modal = bootstrap.Modal.getInstance(document.getElementById('modalAgendamento'));
                modal.hide();
                
                // Recarrega a tabela de histórico
                carregarHistoricoCliente(token, idCliente);
                
                // Reset do formulário
                document.getElementById('formNovoAgendamento').reset();
                document.getElementById('selectServico').disabled = true;
                document.getElementById('selectServico').innerHTML = '<option value="" selected disabled>Selecione um profissional primeiro...</option>';
                document.getElementById('inputData').disabled = true;
                document.getElementById('selectHorario').disabled = true;
                document.getElementById('selectHorario').innerHTML = '<option value="">Selecione a data primeiro</option>';
                
                mostrarToast('Sua solicitação de agendamento foi enviada ao profissional!', 'success');
            } else {
                const dados = await resposta.json().catch(() => null);
                mostrarToast(dados?.erro || 'Falha ao criar o agendamento.', 'danger');
            }
        } catch (erro) {
            mostrarToast('Erro de comunicação com o servidor.', 'danger');
        } finally {
            btnSubmit.disabled = false;
            btnSubmit.innerHTML = 'Solicitar Agendamento';
        }
    });
}

// =========================================================================
// AÇÃO DE CANCELAR AGENDAMENTO (CHAMA A STORED PROCEDURE)
// =========================================================================
window.cancelarAgendamento = async function(id) {
    if (!confirm("Tem certeza que deseja cancelar esta solicitação?")) return;

    const token = obterToken();
    try {
        const resposta = await fetch(`${API_BASE_URL}/agendamentos/${id}/cancelar`, {
            method: 'PUT',
            headers: { 'Authorization': `Bearer ${token}` }
        });

        if (resposta.ok) {
            mostrarToast('Agendamento cancelado com sucesso!', 'warning');
            // Recarrega a tabela inteira para refletir o estado atualizado
            const payload = decodificarJwt(token);
            carregarHistoricoCliente(token, payload.id);
        } else {
            const dados = await resposta.json().catch(() => null);
            mostrarToast(dados?.erro || 'Não foi possível cancelar o agendamento.', 'danger');
        }
    } catch (e) {
        mostrarToast('Erro de comunicação com o servidor.', 'danger');
    }
};

// =========================================================================
// FUNÇÕES AUXILIARES DE REATIVIDADE
// =========================================================================

/**
 * Atualiza uma linha específica do histórico sem recarregar a tabela.
 */
function atualizarLinhaHistorico(id, novoStatus) {
    const linha = document.querySelector(`tr[data-id="${id}"]`);
    if (!linha) return;

    // Atualizar badge de status
    const celulaStatus = linha.querySelector('.celula-status');
    celulaStatus.innerHTML = `<span class="badge bg-danger badge-animado">${novoStatus}</span>`;

    // Remover botão de cancelar
    const celulaAcoes = linha.querySelector('.celula-acoes');
    celulaAcoes.innerHTML = '<span class="text-muted">—</span>';

    // Animação de destaque
    linha.classList.add('row-atualizada');
    setTimeout(() => linha.classList.remove('row-atualizada'), 1500);
}

/**
 * Exibe um Toast do Bootstrap 5.
 */
function mostrarToast(mensagem, tipo = 'success') {
    const container = document.getElementById('toastContainer');
    const icones = {
        success: 'fas fa-check-circle',
        warning: 'fas fa-exclamation-triangle',
        danger: 'fas fa-times-circle'
    };
    const icone = icones[tipo] || icones.success;

    const toastHTML = `
        <div class="toast align-items-center text-bg-${tipo} border-0" role="alert" aria-live="assertive" aria-atomic="true">
            <div class="d-flex">
                <div class="toast-body">
                    <i class="${icone} me-2"></i>${mensagem}
                </div>
                <button type="button" class="btn-close btn-close-white me-2 m-auto" data-bs-dismiss="toast" aria-label="Fechar"></button>
            </div>
        </div>
    `;

    container.insertAdjacentHTML('beforeend', toastHTML);
    const toastElement = container.lastElementChild;
    const toast = new bootstrap.Toast(toastElement, { delay: 4000 });
    toast.show();
    toastElement.addEventListener('hidden.bs.toast', () => toastElement.remove());
}
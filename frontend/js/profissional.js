// =========================================================================
// INICIALIZAÇÃO — GUARDA DE SEGURANÇA + RECONSTRUÇÃO DE ESTADO
// =========================================================================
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

    const idProfissionalLogado = payload.id;

    // Reconstrói o nome do usuário no navbar (dados do JWT)
    const elNome = document.getElementById('nomeProfissional');
    if (elNome) {
        const primeiroNome = payload.nome ? payload.nome.split(' ')[0] : 'Profissional';
        elNome.textContent = primeiroNome;
    }

    carregarAgenda(token, idProfissionalLogado);
    carregarGradeHorario(token, idProfissionalLogado);
    carregarMeusServicos(token, idProfissionalLogado);
    configurarFormularioGrade(token, idProfissionalLogado);
    configurarFormularioServico(token, idProfissionalLogado);

    // Polling automático: atualiza a agenda a cada 15 segundos
    setInterval(() => carregarAgenda(token, idProfissionalLogado), 15000);

    // Inicializar notificações
    inicializarNotificacoes();
});

// =========================================================================
// 1. BUSCAR E EXIBIR AGENDAMENTOS DO PROFISSIONAL (GET)
// =========================================================================
async function carregarAgenda(token, idProfissional) {
    const tabela = document.getElementById('tabelaAgenda');
    
    try {
        const resposta = await fetch(`${API_BASE_URL}/agendamentos/profissional/${idProfissional}`, {
            headers: { 'Authorization': `Bearer ${token}` }
        });

        if (resposta.ok) {
            const agendamentos = await resposta.json();
            if (agendamentos.length === 0) return;

            tabela.innerHTML = ''; 
            agendamentos.forEach(a => {
                let badgeColor = a.status === 'PENDENTE' ? 'bg-warning' : (a.status === 'CONFIRMADO' ? 'bg-success' : 'bg-danger');
                let dataFormatada = new Date(a.dataHoraInicio).toLocaleString('pt-BR');

                // Etiqueta de autoria para cancelamentos
                let statusLabel = `<span class="badge ${badgeColor}">${a.status}</span>`;
                if (a.status === 'CANCELADO' && a.canceladoPor) {
                    statusLabel += `<br><small class="text-muted">pelo ${a.canceladoPor === 'CLIENTE' ? 'Cliente' : 'Profissional'}</small>`;
                }

                // Ações: Aceitar (só PENDENTE), Cancelar (PENDENTE ou CONFIRMADO)
                let acoes = '<span class="text-muted">—</span>';
                if (a.status === 'PENDENTE') {
                    acoes = `
                        <button class="btn btn-sm btn-success me-1" onclick="alterarStatusAgendamento(${a.id}, 'CONFIRMADO')">
                            <i class="fas fa-check me-1"></i>Aceitar
                        </button>
                        <button class="btn btn-sm btn-danger" onclick="alterarStatusAgendamento(${a.id}, 'CANCELADO')">
                            <i class="fas fa-times me-1"></i>Recusar
                        </button>
                    `;
                } else if (a.status === 'CONFIRMADO') {
                    acoes = `
                        <button class="btn btn-sm btn-outline-danger" onclick="alterarStatusAgendamento(${a.id}, 'CANCELADO')">
                            <i class="fas fa-times me-1"></i>Cancelar
                        </button>
                    `;
                }

                tabela.innerHTML += `
                    <tr class="align-middle" data-id="${a.id}">
                        <td><strong>${a.nomeCliente}</strong></td>
                        <td>${a.nomeServico}</td>
                        <td>${dataFormatada}</td>
                        <td class="celula-status">${statusLabel}</td>
                        <td class="text-center celula-acoes">${acoes}</td>
                    </tr>
                `;
            });
        } else {
            const dados = await resposta.json().catch(() => null);
            mostrarToast(dados?.erro || 'Erro ao carregar agenda.', 'danger');
        }
    } catch (erro) {
        console.error("Falha ao conectar com a rota de agendamentos.", erro);
    }
}

// Botão de Logout
document.getElementById('btnSair').addEventListener('click', () => {
    removerToken();
    window.location.href = 'index.html';
});

// =========================================================================
// 2. AÇÃO DE ACEITAR OU RECUSAR AGENDAMENTO
// =========================================================================
window.alterarStatusAgendamento = async function(id, novoStatus) {
    const acaoTexto = novoStatus === 'CONFIRMADO' ? 'aceitar' : 'recusar';
    if (!confirm(`Deseja realmente ${acaoTexto} este agendamento?`)) return;

    const token = obterToken();
    try {
        const resposta = await fetch(`${API_BASE_URL}/agendamentos/${id}/status?status=${novoStatus}`, {
            method: 'PUT',
            headers: { 'Authorization': `Bearer ${token}` }
        });

        if (resposta.ok) {
            const tipoToast = novoStatus === 'CONFIRMADO' ? 'success' : 'warning';
            mostrarToast(`Agendamento ${novoStatus.toLowerCase()} com sucesso!`, tipoToast);
            // Recarrega a tabela inteira para refletir o estado atualizado
            const payload = decodificarJwt(token);
            carregarAgenda(token, payload.id);
        } else {
            const dados = await resposta.json().catch(() => null);
            mostrarToast(dados?.erro || 'Falha ao atualizar o status.', 'danger');
        }
    } catch (e) {
        mostrarToast('Erro de comunicação com o servidor.', 'danger');
    }
};

// =========================================================================
// 3. GRADE HORÁRIA — CRUD
// =========================================================================
async function carregarGradeHorario(token, idProfissional) {
    const tabela = document.getElementById('tabelaGradeHorario');

    try {
        const resposta = await fetch(`${API_BASE_URL}/grade-horario/profissional/${idProfissional}`, {
            headers: { 'Authorization': `Bearer ${token}` }
        });

        if (resposta.ok) {
            const grade = await resposta.json();

            if (grade.length === 0) {
                tabela.innerHTML = '<tr><td colspan="4" class="text-center text-muted py-4">Nenhum horário cadastrado.</td></tr>';
                return;
            }

            tabela.innerHTML = '';
            grade.forEach(g => {
                tabela.innerHTML += `
                    <tr class="align-middle" data-grade-id="${g.id}">
                        <td><strong>${g.diaSemanaTexto}</strong></td>
                        <td>${g.horaInicio}</td>
                        <td>${g.horaFim}</td>
                        <td class="text-center">
                            <button class="btn btn-sm btn-outline-danger" onclick="excluirGradeHorario(${g.id})">
                                <i class="fas fa-trash-alt"></i>
                            </button>
                        </td>
                    </tr>
                `;
            });
        } else {
            const dados = await resposta.json().catch(() => null);
            mostrarToast(dados?.erro || 'Erro ao carregar grade.', 'danger');
        }
    } catch (e) {
        console.error('Erro ao carregar grade:', e);
    }
}

function configurarFormularioGrade(token, idProfissional) {
    document.getElementById('formGradeHorario').addEventListener('submit', async function(e) {
        e.preventDefault();

        const diaSemana = parseInt(document.getElementById('selectDiaSemana').value);
        const horaInicio = document.getElementById('inputHoraInicio').value;
        const horaFim = document.getElementById('inputHoraFim').value;

        if (!diaSemana || !horaInicio || !horaFim) return;

        const payload = {
            profissionalId: idProfissional,
            diaSemana: diaSemana,
            horaInicio: horaInicio,
            horaFim: horaFim
        };

        try {
            const resposta = await fetch(`${API_BASE_URL}/grade-horario`, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    'Authorization': `Bearer ${token}`
                },
                body: JSON.stringify(payload)
            });

            if (resposta.ok || resposta.status === 201) {
                mostrarToast('Horário adicionado à grade com sucesso!', 'success');
                document.getElementById('formGradeHorario').reset();
                carregarGradeHorario(token, idProfissional);
            } else {
                const dados = await resposta.json().catch(() => null);
                mostrarToast(dados?.erro || 'Erro ao salvar horário na grade.', 'danger');
            }
        } catch (e) {
            mostrarToast('Erro de comunicação com o servidor.', 'danger');
        }
    });
}

window.excluirGradeHorario = async function(id) {
    if (!confirm('Deseja remover este bloco de horário?')) return;

    const token = obterToken();
    const payload = decodificarJwt(token);

    try {
        const resposta = await fetch(`${API_BASE_URL}/grade-horario/${id}?profissionalId=${payload.id}`, {
            method: 'DELETE',
            headers: { 'Authorization': `Bearer ${token}` }
        });

        if (resposta.ok) {
            const linha = document.querySelector(`tr[data-grade-id="${id}"]`);
            if (linha) {
                linha.style.transition = 'opacity 0.3s';
                linha.style.opacity = '0';
                setTimeout(() => {
                    linha.remove();
                    const tabela = document.getElementById('tabelaGradeHorario');
                    if (tabela.children.length === 0) {
                        tabela.innerHTML = '<tr><td colspan="4" class="text-center text-muted py-4">Nenhum horário cadastrado.</td></tr>';
                    }
                }, 300);
            }
            mostrarToast('Horário removido da grade.', 'warning');
        } else {
            const dados = await resposta.json().catch(() => null);
            mostrarToast(dados?.erro || 'Erro ao remover horário.', 'danger');
        }
    } catch (e) {
        mostrarToast('Erro de comunicação com o servidor.', 'danger');
    }
};

// =========================================================================
// 4. SERVIÇOS OFERECIDOS — CRUD COMPLETO
// =========================================================================
async function carregarMeusServicos(token, idProfissional) {
    const tabela = document.getElementById('tabelaMeusServicos');

    try {
        const resposta = await fetch(`${API_BASE_URL}/servicos?profissionalId=${idProfissional}`, {
            headers: { 'Authorization': `Bearer ${token}` }
        });

        if (resposta.ok) {
            const servicos = await resposta.json();

            if (servicos.length === 0) {
                tabela.innerHTML = '<tr><td colspan="5" class="text-center text-muted py-4">Nenhum serviço cadastrado.</td></tr>';
                return;
            }

            tabela.innerHTML = '';
            servicos.forEach(s => {
                tabela.innerHTML += `
                    <tr class="align-middle" data-servico-id="${s.id}">
                        <td><strong>${s.nome}</strong></td>
                        <td><small class="text-muted">${s.descricao || '—'}</small></td>
                        <td>${s.duracaoMinutos} min</td>
                        <td>R$ ${s.preco.toFixed(2)}</td>
                        <td class="text-center">
                            <button class="btn btn-sm btn-outline-primary me-1" onclick="abrirEdicaoServico(${s.id}, '${s.nome.replace(/'/g, "\\'")}', '${(s.descricao || '').replace(/'/g, "\\'")}', ${s.duracaoMinutos}, ${s.preco})">
                                <i class="fas fa-edit"></i>
                            </button>
                            <button class="btn btn-sm btn-outline-danger" onclick="excluirServico(${s.id})">
                                <i class="fas fa-trash-alt"></i>
                            </button>
                        </td>
                    </tr>
                `;
            });
        } else {
            const dados = await resposta.json().catch(() => null);
            mostrarToast(dados?.erro || 'Erro ao carregar serviços.', 'danger');
        }
    } catch (e) {
        console.error('Erro ao carregar serviços:', e);
    }
}

function configurarFormularioServico(token, idProfissional) {
    document.getElementById('formServico').addEventListener('submit', async function(e) {
        e.preventDefault();

        const idEditando = document.getElementById('servicoEditandoId').value;
        const payload = {
            profissionalId: idProfissional,
            nome: document.getElementById('inputNomeServico').value,
            descricao: document.getElementById('inputDescServico').value,
            duracaoMinutos: parseInt(document.getElementById('inputDuracaoServico').value),
            preco: parseFloat(document.getElementById('inputPrecoServico').value)
        };

        const url = idEditando ? `${API_BASE_URL}/servicos/${idEditando}` : `${API_BASE_URL}/servicos`;
        const metodo = idEditando ? 'PUT' : 'POST';

        try {
            const resposta = await fetch(url, {
                method: metodo,
                headers: {
                    'Content-Type': 'application/json',
                    'Authorization': `Bearer ${token}`
                },
                body: JSON.stringify(payload)
            });

            if (resposta.ok || resposta.status === 201) {
                const modal = bootstrap.Modal.getInstance(document.getElementById('modalServico'));
                modal.hide();
                document.getElementById('formServico').reset();
                document.getElementById('servicoEditandoId').value = '';

                mostrarToast(idEditando ? 'Serviço atualizado com sucesso!' : 'Serviço criado com sucesso!', 'success');
                carregarMeusServicos(token, idProfissional);
            } else {
                const dados = await resposta.json().catch(() => null);
                mostrarToast(dados?.erro || 'Erro ao salvar serviço.', 'danger');
            }
        } catch (e) {
            mostrarToast('Erro de comunicação com o servidor.', 'danger');
        }
    });

    // Resetar modal quando abrir para criação
    document.getElementById('btnNovoServico').addEventListener('click', () => {
        document.getElementById('servicoEditandoId').value = '';
        document.getElementById('modalServicoLabel').textContent = 'Novo Serviço';
        document.getElementById('formServico').reset();
    });
}

window.abrirEdicaoServico = function(id, nome, descricao, duracao, preco) {
    document.getElementById('servicoEditandoId').value = id;
    document.getElementById('inputNomeServico').value = nome;
    document.getElementById('inputDescServico').value = descricao;
    document.getElementById('inputDuracaoServico').value = duracao;
    document.getElementById('inputPrecoServico').value = preco;
    document.getElementById('modalServicoLabel').textContent = 'Editar Serviço';

    const modal = new bootstrap.Modal(document.getElementById('modalServico'));
    modal.show();
};

window.excluirServico = async function(id) {
    if (!confirm('Deseja realmente remover este serviço?')) return;

    const token = obterToken();
    const payload = decodificarJwt(token);

    try {
        const resposta = await fetch(`${API_BASE_URL}/servicos/${id}?profissionalId=${payload.id}`, {
            method: 'DELETE',
            headers: { 'Authorization': `Bearer ${token}` }
        });

        if (resposta.ok) {
            const linha = document.querySelector(`tr[data-servico-id="${id}"]`);
            if (linha) {
                linha.style.transition = 'opacity 0.3s';
                linha.style.opacity = '0';
                setTimeout(() => {
                    linha.remove();
                    const tabela = document.getElementById('tabelaMeusServicos');
                    if (tabela.children.length === 0) {
                        tabela.innerHTML = '<tr><td colspan="5" class="text-center text-muted py-4">Nenhum serviço cadastrado.</td></tr>';
                    }
                }, 300);
            }
            mostrarToast('Serviço removido com sucesso.', 'warning');
        } else {
            const dados = await resposta.json().catch(() => null);
            mostrarToast(dados?.erro || 'Erro ao remover serviço.', 'danger');
        }
    } catch (e) {
        mostrarToast('Erro de comunicação com o servidor.', 'danger');
    }
};

// =========================================================================
// FUNÇÕES AUXILIARES DE REATIVIDADE
// =========================================================================
function atualizarLinhaAgenda(id, novoStatus) {
    const linha = document.querySelector(`tr[data-id="${id}"]`);
    if (!linha) return;

    const celulaStatus = linha.querySelector('.celula-status');
    const corBadge = novoStatus === 'CONFIRMADO' ? 'bg-success' : 'bg-danger';
    celulaStatus.innerHTML = `<span class="badge ${corBadge} badge-animado">${novoStatus}</span>`;

    const celulaAcoes = linha.querySelector('.celula-acoes');
    celulaAcoes.innerHTML = '<span class="text-muted">—</span>';

    linha.classList.add('row-atualizada');
    setTimeout(() => linha.classList.remove('row-atualizada'), 1500);
}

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
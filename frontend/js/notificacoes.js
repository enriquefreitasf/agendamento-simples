// =========================================================================
// MÓDULO DE NOTIFICAÇÕES — Reutilizável em todas as páginas
// =========================================================================

let _intervalNotificacoes = null;

/**
 * Inicializa o sistema de notificações.
 * Deve ser chamado no DOMContentLoaded de cada página.
 */
async function inicializarNotificacoes() {
    const token = obterToken();
    if (!token) return;

    const payload = decodificarJwt(token);
    if (!payload || !payload.id) return;

    const usuarioId = payload.id;

    // Primeira carga
    await atualizarBadgeNotificacoes(token, usuarioId);

    // Auto-refresh a cada 30 segundos
    _intervalNotificacoes = setInterval(() => {
        atualizarBadgeNotificacoes(token, usuarioId);
    }, 30000);

    // Configurar o clique no sino para carregar o dropdown
    const sinoBotao = document.getElementById('btnNotificacoes');
    if (sinoBotao) {
        sinoBotao.addEventListener('click', () => {
            carregarDropdownNotificacoes(token, usuarioId);
        });
    }

    // Configurar "Marcar todas como lidas"
    const btnLerTodas = document.getElementById('btnLerTodas');
    if (btnLerTodas) {
        btnLerTodas.addEventListener('click', async () => {
            await marcarTodasComoLidas(token, usuarioId);
        });
    }
}

/**
 * Busca a contagem de notificações não lidas e atualiza o badge.
 */
async function atualizarBadgeNotificacoes(token, usuarioId) {
    try {
        const resposta = await fetch(`${API_BASE_URL}/notificacoes/count?usuarioId=${usuarioId}`, {
            headers: { 'Authorization': `Bearer ${token}` }
        });

        if (resposta.ok) {
            const dados = await resposta.json();
            const badge = document.getElementById('badgeNotificacoes');
            if (badge) {
                if (dados.total > 0) {
                    badge.textContent = dados.total > 9 ? '9+' : dados.total;
                    badge.classList.remove('d-none');
                } else {
                    badge.classList.add('d-none');
                }
            }
        }
    } catch (e) {
        console.warn('Erro ao buscar contagem de notificações:', e);
    }
}

/**
 * Carrega as notificações não lidas e popula o dropdown.
 */
async function carregarDropdownNotificacoes(token, usuarioId) {
    const lista = document.getElementById('listaNotificacoes');
    if (!lista) return;

    lista.innerHTML = '<li class="text-center text-muted py-2"><small>Carregando...</small></li>';

    try {
        const resposta = await fetch(`${API_BASE_URL}/notificacoes?usuarioId=${usuarioId}`, {
            headers: { 'Authorization': `Bearer ${token}` }
        });

        if (resposta.ok) {
            const notificacoes = await resposta.json();

            if (notificacoes.length === 0) {
                lista.innerHTML = `
                    <li class="text-center text-muted py-3">
                        <i class="fas fa-check-circle me-1"></i>
                        <small>Nenhuma notificação pendente</small>
                    </li>
                `;
                document.getElementById('btnLerTodas').classList.add('d-none');
                return;
            }

            document.getElementById('btnLerTodas').classList.remove('d-none');
            lista.innerHTML = '';

            notificacoes.forEach(n => {
                const dataFormatada = new Date(n.dataCriacao).toLocaleString('pt-BR', {
                    day: '2-digit', month: '2-digit', hour: '2-digit', minute: '2-digit'
                });

                lista.innerHTML += `
                    <li>
                        <a class="dropdown-item py-2 px-3 border-bottom" href="#" onclick="marcarNotificacaoComoLida(event, ${n.id})">
                            <div class="d-flex align-items-start">
                                <i class="fas fa-bell text-primary me-2 mt-1"></i>
                                <div>
                                    <div class="fw-bold" style="font-size: 0.85rem;">${n.mensagem}</div>
                                    <small class="text-muted">${dataFormatada}</small>
                                </div>
                            </div>
                        </a>
                    </li>
                `;
            });
        }
    } catch (e) {
        lista.innerHTML = '<li class="text-center text-danger py-2"><small>Erro ao carregar</small></li>';
    }
}

/**
 * Marca uma notificação individual como lida.
 */
window.marcarNotificacaoComoLida = async function(event, notificacaoId) {
    event.preventDefault();
    const token = obterToken();
    const payload = decodificarJwt(token);

    try {
        await fetch(`${API_BASE_URL}/notificacoes/${notificacaoId}/lida`, {
            method: 'PUT',
            headers: { 'Authorization': `Bearer ${token}` }
        });

        // Remove o item do dropdown visualmente
        const item = event.target.closest('li');
        if (item) {
            item.style.transition = 'opacity 0.3s';
            item.style.opacity = '0';
            setTimeout(() => {
                item.remove();
                // Atualizar badge
                atualizarBadgeNotificacoes(token, payload.id);

                // Se não sobrou nenhuma, mostra mensagem vazia
                const lista = document.getElementById('listaNotificacoes');
                if (lista && lista.children.length === 0) {
                    lista.innerHTML = `
                        <li class="text-center text-muted py-3">
                            <i class="fas fa-check-circle me-1"></i>
                            <small>Nenhuma notificação pendente</small>
                        </li>
                    `;
                    document.getElementById('btnLerTodas').classList.add('d-none');
                }
            }, 300);
        }
    } catch (e) {
        console.error('Erro ao marcar notificação como lida:', e);
    }
};

/**
 * Marca todas as notificações como lidas.
 */
async function marcarTodasComoLidas(token, usuarioId) {
    try {
        await fetch(`${API_BASE_URL}/notificacoes/ler-todas?usuarioId=${usuarioId}`, {
            method: 'PUT',
            headers: { 'Authorization': `Bearer ${token}` }
        });

        // Atualiza o UI
        const badge = document.getElementById('badgeNotificacoes');
        if (badge) badge.classList.add('d-none');

        const lista = document.getElementById('listaNotificacoes');
        if (lista) {
            lista.innerHTML = `
                <li class="text-center text-muted py-3">
                    <i class="fas fa-check-circle me-1"></i>
                    <small>Nenhuma notificação pendente</small>
                </li>
            `;
        }
        document.getElementById('btnLerTodas').classList.add('d-none');
    } catch (e) {
        console.error('Erro ao marcar todas como lidas:', e);
    }
}

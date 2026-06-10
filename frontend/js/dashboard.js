// =========================================================================
// 1. GUARDA DE SEGURANÇA + RECONSTRUÇÃO DE ESTADO
// =========================================================================
document.addEventListener('DOMContentLoaded', async () => {
    const token = obterToken();

    if (!token) {
        window.location.href = 'index.html';
        return;
    }

    const payload = decodificarJwt(token);
    if (!payload) {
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

    // Reconstrói o nome do administrador a partir do JWT
    const primeiroNome = payload.nome ? payload.nome.split(' ')[0] : 'Administrador';
    document.getElementById('nomeUsuarioLogado').textContent = primeiroNome;

    // Carregar dados do dashboard em paralelo
    await Promise.all([
        carregarCancelamentoPosAceite(token),
        carregarTrafego(token)
    ]);

    // Inicializar notificações
    inicializarNotificacoes();
});

// =========================================================================
// 2. KPI: TAXA DE CANCELAMENTO PÓS-ACEITE
// =========================================================================
async function carregarCancelamentoPosAceite(token) {
    try {
        const resposta = await fetch(`${API_BASE_URL}/admin/dashboard/mortalidade`, {
            headers: { 'Authorization': `Bearer ${token}` }
        });

        if (resposta.ok) {
            const dados = await resposta.json();
            document.getElementById('mortalidadeValor').textContent = dados.canceladosPosAceite;
            document.getElementById('mortalidadePercentual').textContent = `(${dados.percentual}%)`;
            document.getElementById('mortalidadeDetalhe').textContent =
                `${dados.canceladosPosAceite} de ${dados.totalConfirmados} agendamentos confirmados foram cancelados posteriormente.`;
        } else {
            document.getElementById('mortalidadeValor').textContent = '0';
            document.getElementById('mortalidadePercentual').textContent = '(0%)';
        }
    } catch (e) {
        document.getElementById('mortalidadeValor').textContent = '!';
        mostrarToast('Erro ao carregar taxa de cancelamento.', 'danger');
    }
}

// =========================================================================
// 3. GRÁFICO: TRÁFEGO DE ESTADOS POR DIA DA SEMANA
// =========================================================================
const CORES_STATUS = {
    'PENDENTE': '#ffc107',
    'CONFIRMADO': '#198754',
    'CANCELADO': '#dc3545',
    'CONCLUIDO': '#0d6efd',
    'AUSENTE': '#6c757d'
};

async function carregarTrafego(token) {
    const container = document.getElementById('graficoBarras');
    const labelsContainer = document.getElementById('graficoLabels');

    try {
        const resposta = await fetch(`${API_BASE_URL}/admin/dashboard/trafego`, {
            headers: { 'Authorization': `Bearer ${token}` }
        });

        if (!resposta.ok) {
            renderizarGraficoVazio(container, labelsContainer);
            return;
        }

        const dados = await resposta.json();

        if (dados.length === 0) {
            renderizarGraficoVazio(container, labelsContainer);
            return;
        }

        // Agrupar dados por dia da semana
        const diasSemana = ['Dom', 'Seg', 'Ter', 'Qua', 'Qui', 'Sex', 'Sáb'];
        const agrupado = {};
        const statusSet = new Set();

        dados.forEach(item => {
            const dia = item.diaSemanaNumero;
            if (!agrupado[dia]) agrupado[dia] = {};
            agrupado[dia][item.statusNovo] = item.quantidade;
            statusSet.add(item.statusNovo);
        });

        // Encontrar valor máximo para escala
        let maxVal = 0;
        Object.values(agrupado).forEach(diaObj => {
            Object.values(diaObj).forEach(val => {
                if (val > maxVal) maxVal = val;
            });
        });
        if (maxVal === 0) maxVal = 1;

        const statusList = Array.from(statusSet).sort();

        // Renderizar legenda
        const legendaDiv = document.getElementById('legendaGrafico');
        legendaDiv.innerHTML = statusList.map(s =>
            `<span class="legenda-item">
                <span class="legenda-cor" style="background:${CORES_STATUS[s] || '#adb5bd'}"></span>
                ${s}
            </span>`
        ).join('');

        // Renderizar barras
        container.innerHTML = '';
        labelsContainer.innerHTML = '';

        for (let dia = 1; dia <= 7; dia++) {
            const grupoDiv = document.createElement('div');
            grupoDiv.className = 'barra-grupo';

            const diaData = agrupado[dia] || {};
            statusList.forEach(status => {
                const quantidade = diaData[status] || 0;
                const altura = Math.max((quantidade / maxVal) * 250, quantidade > 0 ? 8 : 0);

                const barra = document.createElement('div');
                barra.className = 'barra';
                barra.style.height = '0px';
                barra.style.backgroundColor = CORES_STATUS[status] || '#adb5bd';
                barra.innerHTML = `<span class="barra-tooltip">${status}: ${quantidade}</span>`;

                // Animação de entrada
                setTimeout(() => {
                    barra.style.height = `${altura}px`;
                }, 100 + (dia * 80));

                grupoDiv.appendChild(barra);
            });

            container.appendChild(grupoDiv);

            // Label do dia
            const label = document.createElement('div');
            label.className = 'dia-label';
            label.textContent = diasSemana[dia - 1];
            labelsContainer.appendChild(label);
        }

    } catch (e) {
        renderizarGraficoVazio(container, labelsContainer);
        mostrarToast('Erro ao carregar tráfego de estados.', 'danger');
    }
}

function renderizarGraficoVazio(container, labelsContainer) {
    container.innerHTML = `
        <div class="card-empty w-100">
            <i class="fas fa-chart-bar"></i>
            <p class="mb-0">Nenhum dado de auditoria disponível.</p>
            <small>Os dados serão exibidos conforme agendamentos forem processados.</small>
        </div>
    `;
    labelsContainer.innerHTML = '';
}

// =========================================================================
// 5. EVENTOS DA TELA (Botões)
// =========================================================================
document.getElementById('btnSair').addEventListener('click', () => {
    removerToken();
    window.location.href = 'index.html';
});

// =========================================================================
// FUNÇÃO AUXILIAR: TOAST
// =========================================================================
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

// A URL raiz do nosso Back-End
const API_BASE_URL = 'http://localhost:8080/api';

// Funções para manipular a memória do navegador (Local Storage)
function salvarToken(token) {
    localStorage.setItem('jwt_token', token);
}

function obterToken() {
    return localStorage.getItem('jwt_token');
}

function removerToken() {
    localStorage.removeItem('jwt_token');
}
// Função matemática para abrir e ler o conteúdo público do Token JWT
function decodificarJwt(token) {
    try {
        const base64Url = token.split('.')[1];
        const base64 = base64Url.replace(/-/g, '+').replace(/_/g, '/');
        const jsonPayload = decodeURIComponent(atob(base64).split('').map(function(c) {
            return '%' + ('00' + c.charCodeAt(0).toString(16)).slice(-2);
        }).join(''));
        
        return JSON.parse(jsonPayload);
    } catch (erro) {
        return null;
    }
}
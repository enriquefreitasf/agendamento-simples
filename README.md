# Agendamento Simples

Sistema de agendamento de serviços desenvolvido com **Java Spring Boot** (Back-End) e **JavaScript Vanilla + Bootstrap 5** (Front-End).

## 📁 Estrutura do Projeto

```
agendamento-simples/
├── backend/     → API REST (Spring Boot 3 + SQL Server + JWT)
├── frontend/    → Interface Web (HTML, CSS, JS + Bootstrap 5)
└── README.md
```

## 🛠️ Tecnologias

| Camada | Tecnologia |
|--------|-----------|
| Back-End | Java 17, Spring Boot 3, Spring Security, JWT |
| Banco de Dados | SQL Server (com Hibernate/JPA) |
| Front-End | HTML5, CSS3, JavaScript (Vanilla), Bootstrap 5.3.2 |

## ⚙️ Como Rodar Localmente

### Pré-requisitos
- **Java 17+** instalado
- **SQL Server** rodando localmente
- **Navegador** moderno (Chrome, Edge, Firefox)

### 1. Banco de Dados
Crie o banco no SQL Server:
```sql
CREATE DATABASE db_sistema_agendamento;
```

### 2. Backend
```bash
cd backend

# Copie o template e configure suas credenciais:
cp src/main/resources/application.properties.example src/main/resources/application.properties

# Edite o application.properties com seu usuário e senha do SQL Server

# Execute:
./mvnw spring-boot:run
```
O servidor iniciará em `http://localhost:8080`.

### 3. Frontend
Abra o arquivo `frontend/index.html` diretamente no navegador, ou utilize a extensão **Live Server** do VS Code.

## 👥 Perfis de Acesso

| Perfil | Funcionalidades |
|--------|----------------|
| **Cliente** | Agendar serviços, cancelar, acompanhar histórico |
| **Profissional** | Gerenciar agenda, grade horária, catálogo de serviços, aceitar/recusar |
| **Administrador** | Dashboard analítico com métricas de cancelamento e tráfego de estados |

## 📌 Funcionalidades Principais

- Autenticação JWT Stateless
- Gestão de grade horária pelo profissional
- Cálculo automático de disponibilidade
- Máquina de estado de agendamentos (Pendente → Confirmado → Cancelado/Concluído)
- Barreira temporal de 1h para cancelamentos
- Rastreio de autoria (quem cancelou)
- Auditoria de transições de status
- Notificações em tempo real (polling)
- Dashboard administrativo com KPIs e gráfico de tráfego

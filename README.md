# Financial Risk Platform

## Visão Geral

Plataforma para análise de risco financeiro, composta por uma API Java (Spring Boot) e um worker Python para processamento de transações e detecção de fraudes via Machine Learning. Utiliza Docker, RabbitMQ, PostgreSQL, Prometheus e Grafana para monitoramento.

---

## Funcionalidades

- **API REST (Java/Spring Boot):**
  - CRUD de transações financeiras (`/transactions`)
  - Publicação de eventos de transação via RabbitMQ
  - Recebe eventos de análise de risco do worker Python
  - Persistência em PostgreSQL
  - Exposição de métricas para Prometheus

- **Worker Python:**
  - Consome eventos de transações do RabbitMQ
  - Processa transações usando modelo de Machine Learning (`ml_model.py`)
  - Atualiza status de risco das transações no banco
  - Exposição de métricas para Prometheus

- **Monitoramento:**
  - Prometheus coleta métricas da API, worker e RabbitMQ
  - Grafana para dashboards

---

## Arquitetura

- **Java API:** Spring Boot, JPA, RabbitMQ, Actuator, Prometheus
- **Python Worker:** pika, psycopg2, scikit-learn, prometheus-client
- **Banco de Dados:** PostgreSQL
- **Mensageria:** RabbitMQ
- **Monitoramento:** Prometheus, Grafana
- **Orquestração:** Docker Compose

---

## Como Executar

### Pré-requisitos

- Docker e Docker Compose instalados

### Passos

1. **Clone o repositório:**
   ```sh
   git clone <repo-url>
   cd financial-risk-platform
   ```

2. **Suba todos os serviços:**
   ```sh
   docker-compose up --build
   ```

3. **Acesse os serviços:**
   - API Java: http://localhost:8080/transactions
   - Prometheus: http://localhost:9090
   - Grafana: http://localhost:3000 (usuário/senha padrão: admin/admin)
   - RabbitMQ: http://localhost:15672 (usuário/senha: guest/guest)

---

## Configuração

As variáveis de ambiente já estão definidas no `docker-compose.yml` para integração entre os serviços.

- **Banco:** `riskdb` / `riskuser` / `riskpass`
- **RabbitMQ:** guest/guest
- **Perfis Spring:** `docker`
- **Prometheus:** coleta métricas da API, worker e RabbitMQ

---

## Endpoints Principais

- `POST /transactions` — Cria uma transação
- `GET /transactions` — Lista todas as transações
- `GET /transactions/{id}` — Busca transação por ID
- `PUT /transactions/{id}` — Atualiza transação
- `DELETE /transactions/{id}` — Remove transação

---

## Observações

- O worker Python processa eventos da fila `transaction.created` e publica resultados em `transaction.analyzed`.
- O monitoramento está pronto para uso com dashboards no Grafana.
- O modelo de ML pode ser customizado em `python-worker/ml_model.py`.

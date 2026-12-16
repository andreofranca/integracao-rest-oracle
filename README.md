# Integração REST + Oracle — ERP conversando com e-commerce

Mini projeto empresarial de portfólio: a integração entre o **ERP
Oracle de uma distribuidora fictícia** e uma **plataforma de
e-commerce fictícia**, com os três cuidados que integração de verdade
exige — **idempotência, retry só em erro transitório e log
auditável no banco**.

> Empresas e dados são fictícios. O padrão é o mesmo que uso em
> integrações reais entre legado Oracle e sistemas modernos.

## O problema da empresa fictícia

A distribuidora passou a vender também por e-commerce. Pedido
confirmado no ERP precisa chegar à plataforma; se a rede cai no meio
do envio, ninguém sabe se chegou. Reenviar na mão já duplicou pedido
e gerou separação em dobro no estoque.

## A solução

1. **Idempotência primeiro:** antes de enviar, grava a chave
   (`pedido-<id>`) na tabela `log_integracao`, com constraint única.
   Se a chave já existe, é duplicado — nada é reenviado.
2. **Retry com critério:** repete apenas erro de rede, 5xx e 429,
   com backoff exponencial (1s, 2s, 4s). Erro 4xx é de negócio:
   repetir não resolve, vai para o log como `ERRO`.
3. **Chave também no header** (`Idempotency-Key`), para o outro lado
   deduplicar mesmo se a resposta se perder no caminho.
4. **Log completo no Oracle:** status, tentativas, HTTP e mensagem —
   suporte responde "chegou?" com uma consulta, não com achismo.

## Arquitetura

```mermaid
flowchart LR
    subgraph ERP Oracle
        S[IntegracaoPedidoService]
        L[(log_integracao<br/>chave única)]
        P[(pedido_externo)]
    end
    subgraph Integração Java
        C[ClienteEcommerce<br/>retry + backoff]
        R[PoliticaRetry]
    end
    E[Plataforma e-commerce<br/>POST /pedidos]
    S -->|1 registra PENDENTE| L
    S -->|2 envia com Idempotency-Key| C
    C --> R
    C --> E
    S -->|3 grava CONFIRMADO ou ERRO| L
    E -.->|pedidos recebidos| P
```

## Estrutura

| Arquivo | Conteúdo |
|---|---|
| `sql/01_log_integracao.sql` | Tabela de log/idempotência e pedidos externos |
| `IntegracaoPedidoService.java` | Orquestra: registra, envia, grava desfecho |
| `ClienteEcommerce.java` | Cliente HTTP com header de idempotência |
| `PoliticaRetry.java` | Quando repetir e quanto esperar |
| `LogIntegracaoRepository.java` | SQL parametrizado no Oracle |
| `PoliticaRetryTest.java` | Testes JUnit da política de retry |
| `application.properties` | Configuração só por variável de ambiente |

## Como rodar

Pré-requisitos: Java 17+, Maven e Oracle XE para a tabela de log.

```bash
# 1) criar as tabelas no Oracle
sqlplus usuario/senha@XEPDB1 @sql/01_log_integracao.sql

# 2) testes da política de retry
mvn test

# 3) configuração (sem credencial no código)
export DB_URL=jdbc:oracle:thin:@localhost:1521/XEPDB1
export DB_USER=... DB_PASSWORD=...
export ECOMMERCE_URL=https://exemplo.invalid ECOMMERCE_TOKEN=...
```

## O que este projeto demonstra

- Integração REST entre legado Oracle e sistema moderno
- Idempotência de ponta a ponta (banco + header HTTP)
- Retry responsável: só transitório, com backoff e limite
- Observabilidade prática: log de integração consultável no banco
- Java limpo e testável, SQL parametrizado, segredo fora do código

## Autor

André de Oliveira França — Especialista Oracle e desenvolvedor
back-end sênior (Java/Quarkus, APIs REST, PL/SQL).
[LinkedIn](https://www.linkedin.com/in/andre-o-franca) ·
[GitHub](https://github.com/andreofranca)

Licença MIT.

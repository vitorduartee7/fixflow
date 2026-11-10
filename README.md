# FixFlow

Sistema de gerenciamento de ordens de serviço para empresas de manutenção
técnica, executado em linha de comando (CLI).

**Stack:** Java 21, Spring Boot, Spring Data JPA, PostgreSQL, Flyway, Bean Validation, Lombok.

## Pré-requisitos
- JDK 21
- PostgreSQL local com o banco `fixflow` criado: `CREATE DATABASE fixflow;`

## Configuração
Por padrão a conexão usa `localhost:5432`, usuário `postgres`, senha `postgres`.
Para alterar, defina as variáveis `DB_NAME`, `DB_USER` e `DB_PASSWORD`.

## Executando
    ./mvnw spring-boot:run
As tabelas são criadas automaticamente pelo Flyway na primeira execução.

## Autores
Vitor Diego Duarte de Oliveira e João Vinicius Cardoso Caetano da Silva
Centro Universitário Cesmac, Projeto de Banco de Dados, 2026.2
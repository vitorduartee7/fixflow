# FixFlow

Sistema de gerenciamento de ordens de serviço para empresas de manutenção técnica em
tecnologia, executado em **linha de comando (CLI)**.

Projeto de Banco de Dados e Laboratório II do curso de Sistemas de Informação do Centro
Universitário Cesmac (2026.2).

## Sobre
A empresa organiza o trabalho em ordens de serviço. O cliente abre a ordem para um equipamento,
um técnico a aceita e passa a ser o responsável, e cada mudança de status fica registrada em um
histórico que o cliente pode acompanhar. Os serviços realizados compõem o valor total da ordem.

## Tecnologias
- Java 21
- Spring Boot, Spring Data JPA e Bean Validation
- PostgreSQL
- Flyway (versionamento do banco)
- Lombok
- BCrypt (`spring-security-crypto`, sem o Spring Security completo)

## Funcionalidades por perfil
| Funcionalidade | Cliente | Técnico | Administrador |
|---|---|---|---|
| Cadastro próprio pela tela inicial | Sim | - | - |
| Clientes: cadastrar, listar, editar, excluir e criar acesso ao sistema | - | - | Sim |
| Técnicos: cadastrar (com acesso), listar, editar e excluir | - | - | Sim |
| Cadastrar outros administradores | - | - | Sim |
| Equipamentos: cadastrar, listar, editar e excluir | Os próprios | Somente leitura dos de suas ordens | Todos |
| Registrar entrada do equipamento na empresa | - | - | Sim |
| Abrir ordem de serviço (equipamento existente ou cadastrado na hora) | Para si | - | Em nome do cliente |
| Listar e buscar ordens | As suas | As suas, mais a fila de ordens abertas sem técnico | Todas |
| Aceitar ordem | - | Sim | - |
| Atualizar status e registrar ou remover serviços | - | Nas ordens que aceitou | Sim |
| Linha do tempo (histórico de status) | Das suas | Das suas | Todas |
| Alterar a própria senha | Sim | Sim | Sim |

## Regras de negócio
- Toda ordem nasce **Aberta**, sem técnico. O técnico que a aceita se torna o responsável e a
  ordem passa a **Em andamento**. O aceite é atômico: se dois técnicos tentam ao mesmo tempo,
  só um consegue.
- Fluxo de status:
    - Aberta → Em andamento (somente pelo aceite) ou Cancelada
    - Em andamento → Aguardando peça, Concluída ou Cancelada
    - Aguardando peça → Em andamento ou Cancelada
    - Concluída e Cancelada são finais
- Cada mudança de status gera um registro de histórico com data e hora, incluindo a abertura
  e o aceite. Ao concluir, a data de conclusão é preenchida.
- Serviços só podem ser registrados ou removidos em ordens Em andamento ou Aguardando peça.
- O valor total da ordem é sempre a soma dos serviços realizados.
- Cada equipamento só pode ter uma ordem ativa por vez.
- Não é possível excluir clientes, técnicos ou equipamentos que tenham ordens vinculadas.
- Clientes atendidos no balcão podem existir sem acesso ao sistema; o administrador cria o
  acesso quando necessário.

## Segurança
- **Senhas:** guardadas com hash BCrypt na coluna `senha_hash`, nunca em texto puro.
  Login com a mesma mensagem para e-mail inexistente e senha incorreta.
- **Isolamento entre usuários:** o cliente só enxerga e altera os próprios equipamentos e ordens.
  O técnico só opera as ordens que aceitou e vê, além delas, a fila de ordens abertas para poder
  aceitar. O administrador gerencia todo o sistema. As regras ficam nos serviços
  (`PermissaoService`), então valem independentemente do menu exibido.
- **SQL Injection:** todo acesso ao banco usa JPA/JPQL com parâmetros nomeados. Nenhuma
  consulta é montada por concatenação de texto.
- **Validação:** Bean Validation nos formulários e restrições no banco (`CHECK`, `UNIQUE`,
  chaves estrangeiras).

## Consultas SQL
A busca de ordens (`Ordens de serviço > Listar ordens`, informando um texto) usa as consultas
`buscar`, `buscarDoCliente` e `buscarDoTecnico` do `OrdemServicoRepository`, que combinam:
- `INNER JOIN` entre ordens, clientes e equipamentos;
- `LIKE`, sem diferenciar maiúsculas e minúsculas, no nome do cliente e nos dados do equipamento;
- `ORDER BY` pela data de abertura, da mais recente para a mais antiga.

## Modelo de dados
Sete tabelas, criadas pela migration `V1__criar_tabelas.sql`:
`clientes`, `equipamentos`, `tecnicos`, `usuarios`, `ordens_servico`, `servicos_realizados`
e `historicos_status`.

## Estrutura do projeto
```
src/main/java/com/fixflow/fixflow
├── cli          menus e telas (Console, MenuRouter, menus por perfil)
├── service      regras de negócio, permissões e transações
├── repository   acesso a dados (Spring Data JPA)
├── model        entidades e enums
├── dto          formulários de entrada e visões de saída
├── config       BCrypt e carga inicial (administrador e demonstração)
├── util         normalização de entradas
└── exception    exceções de negócio
src/main/resources
├── application.yaml
└── db/migration  scripts Flyway
```

## Autores
Vitor Diego Duarte de Oliveira e João Vinicius Cardoso Caetano da Silva.
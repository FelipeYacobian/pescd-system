# Uso de IA

Foram utilizadas ferramentas como Claude Code e Codex para auxiliar na compreensão da estrutura do código e na execução do projeto.

Para resolver alguns bugs, as mesmas ferramentas também foram utilizadas para testar as alterações realizadas.

## Felipe Yacobian

**Ferramentas:** Claude (chat), para planejar as tarefas, gerar o script de criação das issues e escrever os prompts; e Claude Code (agente no terminal), para ler o código e implementar a partir desses prompts, com cada plano aprovado por mim antes de alterar código.

| Issue     | Uso da IA                                | Minha parte                                              |
| --------- | ---------------------------------------- | -------------------------------------------------------- |
| A, B, D   | Script de criação das issues             | Fork, colaboradores e execução do script                 |
| J (#10)   | Roteiro de casos de teste                | Execução pela interface, prints e issue do bug #26       |
| M (#13)   | Orientação para configurar o Sonar       | Configuração do SonarQube Cloud                          |
| H (#8)    | Testes de unidade e medição de cobertura | Escolha das classes, revisão e issues dos bugs #28 a #32 |
| N-1 (#14) | Plano e implementação do bloqueio        | Ajuste do plano, teste pela interface e commit           |
| O-1 (#17) | Sugestão e correção do problema do Sonar | Escolha do problema, conferência e commit                |
| P-1 (#20) | Sugestão e aplicação da refatoração      | Escolha da refatoração e conferência dos testes          |

## Heitor Giometti

**Ferramentas:** Claude Code, para analisar o código, implementar as mudanças, escrever testes e preparar o roteiro da apresentação. Revisei, testei e commitei cada mudança pela minha conta.

| Issue     | Uso da IA                                                    | Minha parte                                                                  |
| --------- | ------------------------------------------------------------ | ---------------------------------------------------------------------------- |
| K (#11)   | Configuração do JaCoCo no pom.xml                            | Conferência do relatório e das exclusões                                     |
| H (#8)    | Escrita dos testes de unidade, que eram muitos e repetitivos | Escolha das classes, revisão e execução                                      |
| P-2 (#21) | Identificação da duplicação e aplicação do Extract Method    | Escolha da refatoração e conferência dos testes                              |
| N-2 (#15) | Implementação da Mud2 (backend, front e migração do banco)   | Regras da PS.04, revisão do código com sugestões de alteração, teste pela interface e commits |
| Q-2 (#24) | Identificação do bug e teste que falha antes da correção     | Validação do comportamento correto (403)                                     |
| O-2 (#18) | Análise do Sonar e correção da S6809 e da S6853              | Escolha dos problemas e conferência                                          |
| I (#9)    | Estrutura do /e2e, PageObjects e testes                      | Escolha das user stories, execução e revisão                                 |

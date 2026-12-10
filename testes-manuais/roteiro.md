# Roteiro de testes manuais (GUI)

Os resultados esperados vêm do [`REQUISITOS.md`](../REQUISITOS.md). Salve as evidências em [`evidencias/`](evidencias/) com o ID do caso, por exemplo `CT-01.png`.

**Critérios:** **CE** = partição em classes de equivalência (válida ou inválida); **VL** = análise de valor limite.

## Preparação

Execute os casos na ordem e não reinicie o backend no meio: isso redefine os dados de exemplo.

## Casos de teste

Em **Status**, use `Passou`, `Falhou` ou `Bloqueado`.

| ID | User story | Critério | Passos | Entrada | Resultado esperado | Resultado obtido | Evidência | Status |
|---|---|---|---|---|---|---|---|---|
| CT-01 | U.01 Login | CE válida: credenciais corretas | 1. Abrir `/login`. 2. Preencher e clicar em Entrar. | `secretario` / `123456` | Abre a lista de ofertas da secretaria | Abriu a lista de ofertas da secretaria | [CT-01.png](evidencias/CT-01.png) | Passou |
| CT-02 | U.01 Login | CE inválida: senha errada | 1. Sair. 2. Tentar entrar. | `secretario` / `errada123` | Login recusado, com mensagem de usuário ou senha inválidos | Login recusado com a mensagem "Nome de usuário ou senha inválidos." | [CT-02.png](evidencias/CT-02.png) | Passou |
| CT-03 | S.01 Criar oferta | VL: fim igual ao início | 1. Entrar como `secretario`. 2. Abrir Nova oferta. 3. Preencher e clicar em Criar oferta. | Nome "Teste Limite"; semestre 2026/2; início 10/03/2027; fim 10/03/2027; Alexandre Levada | Recusada, com mensagem de que o fim deve ser depois do início | Recusada com a mensagem "A data de fim deve ser depois da data de início." | [CT-03.png](evidencias/CT-03.png) | Passou |
| CT-04 | V.01 Ver ofertas | CE válida: visitante sem login | 1. Sair e abrir `/ofertas`. 2. Conferir as datas. | "Algoritmo e Estrutura de Dados I" | Início 03/03/2026 e fim 10/07/2026 | Datas exibidas um dia antes: 02/03/2026 – 09/07/2026 | [CT-04.png](evidencias/CT-04.png) | Falhou |

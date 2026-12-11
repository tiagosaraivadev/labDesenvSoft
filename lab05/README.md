# Sistema de Moeda Estudantil — Laboratório 5 (Release 3)

Projeto da disciplina **Laboratório de Desenvolvimento de Software** (Engenharia de Software — PUC Minas),
Profa. Milena Menezes Adão, 2º semestre/2026.

> Entrega atual: **Lab05S01** — escolha de duas funcionalidades, problemas de projeto, padrões
> GRASP e GoF, integração com a arquitetura existente, diagramas de estados e de visão geral.
>
> Base: o sistema da Release 2, em [`lab04/`](../lab04). O código será evoluído nas próximas sprints.
> Enunciado: [docs/enunciado.pdf](docs/enunciado.pdf).

## Funcionalidades escolhidas

| Funcionalidade do enunciado | Padrão GoF | Principais padrões GRASP |
| --- | --- | --- |
| **2.1 Gerenciamento centralizado das configurações** | **Singleton** | Invenção Pura, Especialista na Informação, Controlador, Baixo Acoplamento |
| **2.3 Controle do ciclo de vida dos resgates** | **State** | Polimorfismo, Especialista na Informação, Variações Protegidas, Alta Coesão |

**Por que estas duas:**
- Ambas partem de pontos que já existem no sistema: as 1.000 moedas fixas no código e o resgate com código de cupom.
- O diagrama de estados exigido pela sprint descreve exatamente o padrão State.
- As duas se complementam: o **prazo de validade do cupom** é uma configuração da 2.1, e é ele que leva o resgate ao estado **Expirado** na 2.3.

---

## 1. Configurações centralizadas (Singleton)

### Problema
Hoje os valores de regra estão espalhados e fixos no código. Por exemplo, `Professor.receberCreditoSemestral()`
soma `1000` diretamente. Alterar um valor exige mudar código, e cada módulo poderia passar a usar um valor diferente.
O desafio do enunciado é garantir **uma única instância** que todos os módulos consultem.

### Parâmetros administrados

| Parâmetro | Valor inicial | Usado por |
| --- | --- | --- |
| Moedas por semestre | 1.000 | `CreditoSemestralService` |
| Validade do cupom (dias) | 30 | `ResgateService` (ao gerar o cupom) e verificação de expiração |
| Custo máximo de uma vantagem | 5.000 moedas | `VantagemService` (limite geral de benefícios) |
| Limite de moedas por envio | 500 | `MoedaService` (regra de uso das moedas) |

### Responsabilidades
- **`ConfiguracaoSistema`** (Singleton): guarda os valores vigentes, valida e aplica as alterações.
- **`ParametrosSistema`** (entidade) e **`ParametrosSistemaRepository`**: persistem os valores no banco, para que sobrevivam a reinícios.
- **`ConfiguracaoController`**: tela de consulta e alteração, restrita ao perfil **Administrador**.
- **Módulos**: apenas leem os valores de `ConfiguracaoSistema`, nunca guardam cópias próprias.

![Classes — Configurações](docs/classes-configuracao.png)

### Justificativa dos padrões
- **Singleton (GoF):** garante uma única instância de configuração na aplicação, com um ponto de acesso global. Assim, todos os módulos leem os mesmos valores. No Spring, isso é feito com um bean de escopo *singleton*, o padrão do container: existe um só objeto `ConfiguracaoSistema`, injetado em todos os serviços.
- **Invenção Pura (GRASP):** "configuração do sistema" não pertence a nenhum objeto do domínio (aluno, professor, vantagem). Por isso cria-se uma classe só para essa responsabilidade.
- **Especialista na Informação (GRASP):** quem tem os valores é quem os valida (ex.: moedas > 0, validade ≥ 1 dia).
- **Controlador (GRASP):** `ConfiguracaoController` recebe a solicitação e verifica o perfil, mas delega a regra.
- **Baixo Acoplamento (GRASP):** os módulos dependem só da interface de leitura, não do banco nem da tela.

### Integração com a arquitetura existente
- Segue a arquitetura atual: Controller → Service → Repository (Spring Data JPA).
- Os pontos que hoje usam valores fixos passam a consultar `ConfiguracaoSistema`.
- Será criada uma tabela `parametros_sistema` com uma única linha.
- Será criado o perfil **Administrador**, pré-cadastrado como os professores, porque hoje não existe um perfil com permissão para alterar regras globais.
- Como os valores ficam no banco, mesmo várias instâncias da aplicação (ex.: escalada na nuvem) leem o mesmo dado.

### Diagramas
**Estados — instância de `ConfiguracaoSistema`**

![Estados — Configuração](docs/estados-configuracao.png)

**Visão geral — alteração das configurações**

![Visão geral — Configuração](docs/visao-geral-configuracao.png)

---

## 2. Ciclo de vida do resgate (State)

### Problema
Hoje um resgate só guarda o código do cupom. Não há como saber se ele foi usado, cancelado ou se venceu,
e a empresa apenas consulta a lista. Controlar isso com `if/else` sobre um campo "status" espalharia as regras
pelo sistema. Também facilitaria transições proibidas, como um cupom confirmado voltar a "solicitado".

### Estados e transições permitidas

| Estado atual | Confirmar (empresa) | Cancelar (aluno) | Expirar (agendador diário) |
| --- | --- | --- | --- |
| Solicitado | não permitido | não permitido | não permitido |
| **Aguardando utilização** | → Confirmado *(se dentro da validade)* | → Cancelado, devolve moedas | → Expirado *(se a validade venceu)* |
| Confirmado, Cancelado, Expirado | não permitido | não permitido | não permitido |

*Solicitado* é o estado durante a validação do resgate. Ele passa a *Aguardando utilização* quando o débito e o
cupom são gerados, ou a *Cancelado* se o saldo ou a vantagem forem inválidos. **Expirado não devolve as moedas**,
porque o aluno deixou o prazo vencer.

### Responsabilidades
- **`Resgate`** (contexto): guarda o estado atual e repassa cada ação ao estado.
- **`EstadoResgate`** (interface) e uma classe por estado (`Solicitado`, `AguardandoUtilizacao`, `Confirmado`, `Cancelado`, `Expirado`): cada uma decide o que é permitido a partir dela e qual é o próximo estado.
- **`ResgateService`**: orquestra transação, devolução de moedas e e-mails.
- **Agendador diário**: dispara a expiração dos cupons vencidos.

![Classes — Estado do resgate](docs/classes-estado-resgate.png)

### Justificativa dos padrões
- **State (GoF):** o comportamento do resgate muda conforme o estado. Cada estado vira uma classe, e as regras de transição ficam distribuídas nelas, em vez de um `switch` extenso. Uma ação proibida lança `TransicaoInvalidaException`.
- **Polimorfismo (GRASP):** a mesma chamada (`confirmar`, `cancelar`, `expirar`) tem comportamento diferente em cada estado, sem testar o tipo.
- **Especialista na Informação (GRASP):** cada estado conhece suas próprias regras; o `Resgate` conhece sua validade.
- **Variações Protegidas (GRASP):** um novo estado, como "Em disputa", é adicionado com uma nova classe, sem alterar as demais.
- **Alta Coesão (GRASP):** cada classe de estado é pequena e trata de uma única situação.

### Integração com a arquitetura existente
- A entidade `Resgate` (já existente) ganha os campos `estado` e `dataValidade`. O estado é gravado no banco como texto e convertido para a classe correspondente ao carregar.
- `ResgateService.resgatar(...)` passa a criar o resgate em *Solicitado* e a avançá-lo para *Aguardando utilização*.
- A tela **Resgates** da empresa, que já existe, ganha o botão **Confirmar**, e o extrato do aluno ganha **Cancelar**.
- A expiração reaproveita o mecanismo de agendamento usado no crédito semestral (`@Scheduled`).
- A validade vem de `ConfiguracaoSistema` (funcionalidade 2.1).

### Diagramas
**Estados — `Resgate`**

![Estados — Resgate](docs/estados-resgate.png)

**Visão geral — resgate de uma vantagem**

![Visão geral — Resgate](docs/visao-geral-resgate.png)

---

## Roteiro rápido para a apresentação (≈ 5 minutos)

1. **Escolha:** configurações centralizadas (Singleton) e ciclo de vida do resgate (State), ligadas pela validade do cupom.
2. **Singleton:** mostre o diagrama de classes. Uma só `ConfiguracaoSistema`, consultada por todos os serviços; hoje o valor 1.000 está fixo no código.
3. **State:** mostre o diagrama de estados. Cada estado é uma classe; uma ação proibida, como confirmar um cupom já confirmado, gera erro sem nenhum `if` extenso.
4. **GRASP:** Invenção Pura e Especialista na Informação (configuração); Polimorfismo e Variações Protegidas (estados).
5. **Visão geral:** percorra o fluxo do resgate até os três finais (Confirmado, Cancelado, Expirado).

## Diagramas (fontes)

Os fontes estão em `docs/*.mmd` (Mermaid). Para editar, renderize em [mermaid.live](https://mermaid.live/)
e exporte o PNG por cima do existente.

# Sistema de Moeda Estudantil — Laboratório 4

Projeto da disciplina **Projeto de Software** (Engenharia de Software — PUC Minas),
Laboratório 4 (Release 2, continuação do Laboratório 3), Segundo Semestre/2026.

> Entrega atual: **Lab04S02** — Diagrama de Implantação e implantação na nuvem (Render + Vercel).
> Entrega anterior: **Lab04S01** — Diagramas de Sequência, Diagrama de Visão Geral de
> Interação, casos de uso restantes e correções de regras de negócio
> (ver [Lab04S01 — o que mudou](#lab04s01--o-que-mudou)).
>
> **Aplicação publicada:** https://labdesenvsoft-vercel.vercel.app (Vercel, porta de entrada) →
> https://moeda-estudantil-er6s.onrender.com (Render, aplicação + PostgreSQL). Ver
> [Implantação na nuvem](#implantação-na-nuvem-lab04s02). O plano gratuito do Render hiberna: a
> primeira requisição após alguns minutos parado pode levar cerca de 1 minuto.
>
> Base: o sistema entregue no Lab03S03 (ver `lab03/`). Os modelos do Lab03 (casos de uso,
> classes, componentes, ER) foram mantidos em `docs/`.

## Início rápido (para quem vai avaliar)

| O quê | Como |
| --- | --- |
| **Ver rodando (sem instalar nada)** | https://labdesenvsoft-vercel.vercel.app — se demorar ~1 min na primeira vez, é o plano gratuito acordando |
| **Entrar** | professor `milena.adao` ou `carlos.andrade`, senha `123456`; aluno e empresa se cadastram em `/alunos/novo` e `/empresas-parceiras/novo` |
| **Rodar localmente** | JDK 17+, depois `cd lab04/app` e `./mvnw spring-boot:run` (Windows: `.\mvnw.cmd spring-boot:run`); abrir http://localhost:8080 — passo a passo completo no [README da raiz](../README.md#como-rodar-o-projeto-passo-a-passo) e em [Como executar](#como-executar) |
| **Rodar os testes** | `./mvnw test` dentro de `lab04/app` (62 testes; o de PostgreSQL baixa um banco embutido na 1ª vez) |
| **Diagramas** | pasta [`docs/`](docs): casos de uso, classes, componentes, ER, sequência, visão geral de interação e implantação |
| **Roteiro de uso** | professor envia moedas a um aluno → aluno resgata uma vantagem cadastrada por uma empresa → empresa confere o cupom em *Resgates* |

## Sobre o sistema

Sistema para estimular o reconhecimento do mérito estudantil através de uma moeda
virtual. Professores distribuem moedas aos alunos como reconhecimento, e os alunos trocam
essas moedas por vantagens (descontos, produtos) oferecidas por empresas parceiras.

### Regras de negócio principais

- Alunos se cadastram informando nome, e-mail, CPF, RG, endereço, instituição de ensino
  (pré-cadastrada) e curso.
- Professores e instituições já vêm **pré-cadastrados** no sistema (a instituição envia a
  lista de professores no momento da parceria) — esse processo de carga inicial é tratado
  como dado semente, fora do escopo dos casos de uso modelados aqui.
- A cada semestre, cada professor recebe **1.000 moedas**, que se **acumulam** caso não
  sejam todas distribuídas no semestre anterior.
- Ao enviar moedas a um aluno, o professor deve ter saldo suficiente e informar um
  **motivo obrigatório** (mensagem aberta).
- Ao receber moedas, o aluno é **notificado por e-mail**.
- Alunos e professores podem consultar o **extrato** da conta (saldo e transações: envio
  para o professor; recebimento ou troca para o aluno).
- Para trocar moedas, o aluno escolhe uma **vantagem** cadastrada por uma empresa parceira
  (desconto, produto, etc.).
- Empresas parceiras se cadastram e cadastram suas vantagens, cada uma com descrição,
  foto e custo em moedas.
- Ao resgatar uma vantagem, o valor é descontado do saldo do aluno, e um **e-mail de
  cupom** (com código gerado pelo sistema) é enviado tanto ao aluno quanto à empresa
  parceira, para conferência na troca presencial.
- Alunos, professores e empresas parceiras autenticam-se com login e senha.

## Lab04S01 — o que mudou

- **Caso de uso restante implementado:** crédito semestral de 1.000 moedas aos professores
  (história de usuário 7), antes só modelado — ver [Crédito semestral](#crédito-semestral).
- **Diagramas de Sequência** (um por caso de uso) e **Diagrama de Visão Geral de
  Interação** — ver [Diagramas de Sequência](#diagramas-de-sequência).
- **Casos de uso adicionados ao modelo:** *Consultar Resgates* (empresa confere o cupom) e
  *Receber Crédito Semestral* (agendador), além de *Cadastrar-se* para a empresa parceira.
- **Regras de negócio e robustez** (auditoria contra o enunciado):
  - login único entre aluno, professor e empresa; CPF e e-mail únicos (aluno); CNPJ único (empresa);
  - campos obrigatórios validados no servidor, com mensagem no formulário;
  - custo da vantagem > 0 (antes, custo negativo creditava moedas no resgate);
  - **autorização**: cada aluno/empresa só altera ou exclui o próprio cadastro; professor só
    consulta alunos; só a empresa dona edita suas vantagens;
  - exclusão com histórico (extrato/resgates) é bloqueada com mensagem, em vez de erro 500;
  - ids inexistentes e parâmetros inválidos mostram mensagem/página de erro amigável;
  - envio de moedas e resgate são **transacionais** (tudo ou nada) com controle otimista de
    concorrência no saldo (`@Version`) — resgates simultâneos não gastam o mesmo saldo duas vezes —
    e os e-mails só saem **após o commit**;
  - a empresa parceira passou a ter **e-mail** (destino do aviso de resgate);
  - **e-mail real via SMTP** (opcional) e tela **Resgates** para a empresa (`/resgates`).
- **Testes automatizados** (62): crédito semestral, unicidade, campos obrigatórios, custo,
  autorização, exclusão, entradas inválidas, transações/concorrência, e-mail e consulta de
  resgates (`./mvnw.cmd test`).

## Lab04S02 — o que mudou

- **Diagrama de Implantação** (`docs/diagrama-implantacao.png`) e [guia de deploy](#implantação-na-nuvem-lab04s02).
- **Perfil `prod`** com **PostgreSQL** (H2 continua só no desenvolvimento local), cookie de sessão
  seguro, console H2 desligado e SQL fora do log.
- **Dockerfile** (build em duas etapas), **`render.yaml`** (Blueprint: web service + banco) e
  **`vercel/`** (proxy reverso para o Render).
- **Teste de integração em PostgreSQL real** (`ProducaoPostgresTest`, banco embutido): esquema
  gerado, seed, fluxo de moedas/resgate e a corrida de saldo no banco de produção.
- Redirecionamentos relativos (funcionam atrás de proxy) e senha inicial dos professores
  configurável (`SEED_PROFESSOR_PASSWORD`).

## Atores

| Ator                                 | Descrição                                                                                     |
| ------------------------------------- | ---------------------------------------------------------------------------------------------- |
| **Aluno**                             | Cadastra-se, consulta extrato e resgata vantagens oferecidas por empresas parceiras.           |
| **Professor**                         | Envia moedas aos alunos como reconhecimento e consulta seu extrato.                            |
| **Empresa Parceira**                  | Cadastra-se e cadastra as vantagens que oferece em troca de moedas.                            |
| **Serviço de E-mail** _(ator secundário)_ | Sistema externo acionado para notificar alunos e parceiros (recebimento de moeda, cupons). |

## Diagrama de Caso de Uso

![Diagrama de Caso de Uso do Sistema de Moeda Estudantil](docs/diagrama-caso-de-uso.png)

_Notação: elipses são casos de uso, agrupados dentro do sistema; retângulos arredondados são
atores. Setas sólidas são associações ator↔caso de uso; setas tracejadas são relações
`«include»` entre casos de uso._

**Observações sobre o diagrama:**

- O pré-cadastro de instituições e professores não aparece como caso de uso — é dado
  semente do sistema, não uma funcionalidade acionada por um ator.
- **Enviar Moedas a Aluno** e **Resgatar Vantagem** incluem **Notificar por E-mail**, que
  por sua vez aciona o ator secundário Serviço de E-mail.
- Todos os casos de uso de Aluno, Professor e Empresa Parceira pressupõem
  `«include» Autenticar-se`.

**Para editar este diagrama:** o fonte é texto puro em
[docs/diagrama-caso-de-uso.mmd](docs/diagrama-caso-de-uso.mmd) (sintaxe
[Mermaid](https://mermaid.js.org/)). Duas formas de editar:

1. Abra [mermaid.live](https://mermaid.live/), cole o conteúdo do `.mmd`, edite visualmente
   e exporte o PNG por cima de `docs/diagrama-caso-de-uso.png`.
2. Edite o texto do `.mmd` diretamente (é só uma lista de nós e setas) e peça para renderizar
   a imagem novamente.

## Histórias de Usuário

### Aluno

1. Como aluno, quero me cadastrar informando meus dados pessoais e selecionando minha
   instituição de ensino, para ingressar no sistema de mérito.
2. Como aluno, quero me autenticar no sistema com login e senha, para acessar minhas
   funcionalidades.
3. Como aluno, quero consultar o extrato da minha conta, para ver meu saldo de moedas e
   o histórico de recebimentos e trocas.
4. Como aluno, quero resgatar uma vantagem cadastrada por uma empresa parceira, para trocar
   minhas moedas por produtos ou descontos.
   - O valor da vantagem é descontado do meu saldo.
   - Recebo um e-mail com um cupom (código gerado pelo sistema) para usar na troca
     presencial.

### Professor

5. Como professor, quero me autenticar no sistema, para acessar minhas funcionalidades.
6. Como professor, quero enviar moedas a um aluno informando o motivo do reconhecimento,
   para premiar bom comportamento ou participação em aula.
   - Preciso ter saldo suficiente para o envio.
   - O motivo é uma mensagem aberta e obrigatória.
7. Como professor, quero que meu saldo seja reabastecido automaticamente a cada semestre
   com 1.000 moedas, acumulando o que não usei, para continuar reconhecendo meus alunos.
8. Como professor, quero consultar o extrato da minha conta, para ver meu saldo e o
   histórico de moedas enviadas.

### Empresa Parceira

9. Como empresa parceira, quero me cadastrar no sistema, para oferecer vantagens aos
   alunos.
10. Como empresa parceira, quero cadastrar vantagens com descrição, foto e custo em
    moedas, para que os alunos possam resgatá-las.
11. Como empresa parceira, quero receber um e-mail com o código do cupom quando um aluno
    resgatar uma vantagem, para conferir a troca presencial.

### Serviço de E-mail _(ator secundário)_

12. Como serviço de e-mail, quero ser acionado sempre que um aluno receber moedas ou
    resgatar uma vantagem, para notificar os envolvidos (aluno e, quando aplicável, a
    empresa parceira).

## Diagrama de Classes

![Diagrama de Classes do Sistema de Moeda Estudantil](docs/diagrama-classes.png)

**Observações sobre o diagrama:**

- **Atualizado na Sprint 3:** a classe abstrata `Usuario` do modelo original foi removida.
  `Aluno`, `Professor` e `EmpresaParceira` são entidades independentes, cada uma com seus
  próprios `login`/`senha` e `autenticar()` (BCrypt) — simplificação adotada para evitar
  herança de tabelas no ORM; o diagrama agora reflete o código.
- `Transacao` é uma classe abstrata que generaliza `EnvioMoeda` (professor → aluno) e
  `Resgate` (aluno → vantagem), refletindo o extrato único mencionado no enunciado
  ("transações que realizou").
- `NotificacaoEmailService` (antes `NotificacaoEmail`) é o serviço que notifica o recebimento
  de moedas e envia o cupom ao aluno e à empresa; o envio usa **SMTP** quando configurado e, sem SMTP,
  é **simulado** (registrado no log). `SaldoInsuficienteException` é lançada quando o saldo não cobre o envio/resgate.
- `Transacao.data` é `LocalDate` e os identificadores são `Long`, como nas entidades JPA.
- `Instituicao` aparece apenas como dado associado a `Aluno`/`Professor`, sem casos de uso
  de cadastro próprios (ver observação no diagrama de casos de uso).
- Todos os métodos modelados estão implementados nas entidades (regras que só usam objetos em
  memória) ou orquestrados pelos Services (persistência).

**Para editar este diagrama:** mesmo fluxo do diagrama de caso de uso — o fonte é
[docs/diagrama-classes.mmd](docs/diagrama-classes.mmd) (sintaxe
[Mermaid](https://mermaid.js.org/)). Edite o `.mmd` e cole em [mermaid.live](https://mermaid.live/)
para visualizar/exportar o PNG novamente.

## Diagrama de Componentes

![Diagrama de Componentes do Sistema de Moeda Estudantil](docs/diagrama-componentes.png)

**Observações sobre o diagrama:**

- A arquitetura segue o padrão **MVC** exigido a partir da Sprint 02: Camada de
  Apresentação (View), Camada de Aplicação (Controllers), Camada de Domínio (Services) e
  Camada de Persistência (Repository/DAO).
- **Atualizado na Sprint 3** para refletir o código: cada Controller delega a um Service
  (`AlunoService`, `MoedaService`, `ResgateService`, `AuthService`...), e os Services acessam
  os `Repository` do Spring Data JPA (DAO) sobre o banco H2.
- `MoedaService` e `ResgateService` concentram as regras de saldo e de resgate;
  `NotificacaoEmailService` é reutilizado pelos dois fluxos e registra o e-mail em log
  (SMTP opcional; sem ele, o e-mail é simulado em log).
- A autenticação é feita por `AuthInterceptor` + `AuthService` (sessão HTTP).

**Para editar este diagrama:** mesmo fluxo dos diagramas anteriores — o fonte é
[docs/diagrama-componentes.mmd](docs/diagrama-componentes.mmd) (sintaxe
[Mermaid](https://mermaid.js.org/)). Edite o `.mmd` e cole em [mermaid.live](https://mermaid.live/)
para visualizar/exportar o PNG novamente.

## Diagramas de Sequência

Um diagrama por caso de uso, refletindo as chamadas reais entre Controller, Service,
entidade e Repository (nomes de classes e métodos iguais aos do código).

| Caso de uso | Diagrama |
| --- | --- |
| Autenticar-se | [sequencia-autenticar](docs/sequencia-autenticar.png) |
| Cadastrar-se (Aluno) | [sequencia-cadastrar-aluno](docs/sequencia-cadastrar-aluno.png) |
| Cadastrar-se (Empresa Parceira) | [sequencia-cadastrar-empresa](docs/sequencia-cadastrar-empresa.png) |
| Enviar Moedas a Aluno | [sequencia-enviar-moedas](docs/sequencia-enviar-moedas.png) |
| Consultar Extrato | [sequencia-consultar-extrato](docs/sequencia-consultar-extrato.png) |
| Cadastrar Vantagem | [sequencia-cadastrar-vantagem](docs/sequencia-cadastrar-vantagem.png) |
| Resgatar Vantagem | [sequencia-resgatar-vantagem](docs/sequencia-resgatar-vantagem.png) |
| Crédito semestral | [sequencia-credito-semestral](docs/sequencia-credito-semestral.png) |
| Consultar Resgates (empresa) | [sequencia-consultar-resgates](docs/sequencia-consultar-resgates.png) |

"Notificar por E-mail" aparece dentro dos diagramas de Enviar Moedas e Resgatar Vantagem
(é um caso de uso incluído por ambos, conforme o diagrama de casos de uso).

### Enviar Moedas a Aluno

![Sequência - Enviar Moedas](docs/sequencia-enviar-moedas.png)

### Resgatar Vantagem

![Sequência - Resgatar Vantagem](docs/sequencia-resgatar-vantagem.png)

## Diagrama de Visão Geral de Interação

![Diagrama de Visão Geral de Interação](docs/diagrama-visao-geral-interacao.png)

Cada nó `ref` referencia um dos diagramas de sequência acima; losangos hexagonais são
decisões (cadastro, autenticação, perfil, ação). O Crédito Semestral é disparado por
tempo (início de semestre), não por um ator. O Mermaid não possui notação nativa de
Interaction Overview Diagram, então ele foi desenhado como fluxograma seguindo a
convenção da UML (nós `ref` + decisões + início/fim).

**Para editar:** os fontes são `docs/*.mmd` (Mermaid); renderize em
[mermaid.live](https://mermaid.live/) e exporte o PNG por cima do existente.

## Implantação na nuvem (Lab04S02)

![Diagrama de Implantação](docs/diagrama-implantacao.png)

O navegador acessa o **Vercel**, que repassa (rewrite) toda requisição ao **Render**, onde o
contêiner Docker executa o `moeda-estudantil.jar` (Spring Boot, perfil `prod`) e conversa
com um **PostgreSQL** gerenciado. O servidor SMTP é opcional. O Vercel não executa Java, por
isso atua só como porta de entrada; a aplicação e o banco ficam no Render.

### Passo a passo

1. **Render** — *New > Blueprint*, escolha este repositório. O `render.yaml` (raiz) cria o banco
   `moeda-estudantil-db` e o web service `moeda-estudantil` (Docker, `lab04/app/Dockerfile`) e liga
   as variáveis de conexão automaticamente. Informe `SEED_PROFESSOR_PASSWORD` (ou deixe vazio:
   padrão `123456`, só para teste). Aguarde o build; o healthcheck é `/login`.
2. **Vercel** — *Add New > Project*, importe o repositório com **Root Directory** `lab04/vercel`.
   O `vercel.json` já aponta para o serviço no Render (`https://moeda-estudantil-er6s.onrender.com`);
   se o serviço for recriado com outra URL, atualize-o (ver [lab04/vercel/README.md](vercel/README.md)).
3. Acesse a URL do Vercel e entre com um professor semeado (ver Credenciais de teste).
4. *(Opcional)* E-mail real: no Render, adicione `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`,
   `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD` e `MAIL_FROM` (sem elas, os e-mails vão para o log).

### Variáveis de ambiente (Render)

| Variável | Origem | Uso |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | `prod` (fixa) | ativa `application-prod.properties` |
| `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD` | do banco (Blueprint) | conexão JDBC com o PostgreSQL |
| `PORT` | Render | porta HTTP do Tomcat |
| `SEED_PROFESSOR_PASSWORD` | você | senha inicial dos professores pré-cadastrados |
| `SPRING_MAIL_*`, `MAIL_FROM` | você (opcional) | e-mail real via SMTP |

### Limitações do plano gratuito

- O web service **hiberna após ~15 min sem acessos**; a primeira requisição depois disso leva cerca de 1 minuto.
- O PostgreSQL gratuito do Render **expira após 30 dias** (recriar o banco ou migrar de plano).
- O esquema é mantido pelo Hibernate (`ddl-auto=update`); para evolução em produção o ideal seria uma
  ferramenta de migração (Flyway).

### Validação feita localmente

O Docker não está disponível na máquina de desenvolvimento, então a imagem não foi construída
localmente. Foram validados: o **mesmo comando de build do Dockerfile**
(`mvnw -Dmaven.test.skip=true package`), o **jar empacotado** com o perfil `prod` (porta via `PORT`,
cookie `Secure; HttpOnly`, redirect relativo, console H2 desligado) e o **comportamento em PostgreSQL
real** (`ProducaoPostgresTest`). O deploy no Render e no Vercel depende das contas do grupo.

## Modelo ER

![Modelo Entidade-Relacionamento do Sistema de Moeda Estudantil](docs/modelo-er.png)

**Observações sobre o diagrama:**

- `Aluno`, `Professor` e `EmpresaParceira` viram tabelas independentes (sem tabela
  `USUARIO` compartilhada) — cada uma guarda suas próprias colunas de login/senha/nome,
  para simplificar o mapeamento objeto-relacional nesta sprint.
- `TRANSACAO` concentra envio de moedas e resgate de vantagem numa única tabela, com a
  coluna `tipo` distinguindo os dois casos (`ENVIO`/`RESGATE`) — reflete a herança
  `Transacao`→`EnvioMoeda`/`Resgate` do diagrama de classes, mapeada como herança de
  tabela única (`SINGLE_TABLE`) no JPA.
- `professor_id`, `motivo`, `vantagem_id` e `codigo_cupom` em `TRANSACAO` são nulos
  dependendo do tipo (um envio não tem vantagem/cupom; um resgate não tem professor).

**Para editar este diagrama:** mesmo fluxo dos demais — o fonte é
[docs/modelo-er.mmd](docs/modelo-er.mmd) (sintaxe [Mermaid](https://mermaid.js.org/)).
Edite o `.mmd` e cole em [mermaid.live](https://mermaid.live/) para visualizar/exportar o
PNG novamente.

## Estratégia de Persistência

Projeto Java com **Spring Boot** em [app/](app/), usando:

- **ORM**: Spring Data JPA + Hibernate — as entidades (`Aluno`, `Professor`,
  `EmpresaParceira`, `Instituicao`, `Vantagem`, `Transacao`/`EnvioMoeda`/`Resgate`) ficam em
  [app/src/main/java/br/puc/moedaestudantil/model](app/src/main/java/br/puc/moedaestudantil/model),
  anotadas com `@Entity` e mapeadas para as tabelas do Modelo ER acima.
- **Padrão DAO**: implementado pelas interfaces `Repository` (ex.:
  [AlunoRepository](app/src/main/java/br/puc/moedaestudantil/repository/AlunoRepository.java)),
  que estendem `JpaRepository` — o Spring Data gera a implementação do acesso a dados em
  tempo de execução.
- **Banco de dados**: em desenvolvimento, **H2 em arquivo** (`app/data/moedaestudantil`), a opção mais
  simples para rodar sem instalar um servidor de banco (o console web `/h2-console` fica habilitado
  para inspecionar as tabelas). Em **produção** (perfil `prod`, Render), **PostgreSQL**; o mesmo
  código roda nos dois, e há um teste de integração em PostgreSQL real.
- **Arquitetura MVC**: `Controller` (Spring MVC) → `Service` (regra de negócio) →
  `Repository` (DAO/ORM) → banco; a View é renderizada em **Thymeleaf**, no próprio
  Spring Boot (sem front-end separado nesta sprint).
- Os métodos do diagrama de classes (`autenticar()`, `consultarExtrato()`, `enviarMoedas()`,
  etc.) estão implementados nas entidades, mantendo o alinhamento entre modelo e código.

## CRUDs (versão final)

**Aluno**, **Empresa Parceira** e **Vantagem** — criar, listar, editar e excluir, com tela
(Thymeleaf) e persistência via back-end. O cadastro de Aluno escolhe a Instituição numa
lista pré-cadastrada; o cadastro de Vantagem é sempre vinculado à Empresa Parceira
logada (não existe mais seleção manual). As demais entidades do domínio (Professor,
Instituição, Transação) existem como tabelas/classes JPA, mas sem tela de CRUD própria —
Professor e Instituição são pré-cadastrados (ver seed abaixo), e Transação é criada pelo
próprio fluxo de negócio (envio de moeda / resgate), não por um formulário genérico.

## Dados de apoio (seed)

O enunciado trata Instituição e Professor como **pré-cadastrados** (a instituição manda a
lista de professores na parceria) — não há caso de uso para o aluno ou qualquer ator
cadastrá-los pelo sistema. Por isso, em vez de tela de CRUD, uma classe
[DataSeeder](app/src/main/java/br/puc/moedaestudantil/config/DataSeeder.java)
(`CommandLineRunner`) popula 2 instituições e 2 professores de exemplo na primeira
inicialização do banco (só roda se a tabela de instituições estiver vazia, então não
duplica em restarts seguintes).

## Autenticação

Login por sessão HTTP própria (sem Spring Security completo — só a dependência
`spring-security-crypto` para hash de senha). Aluno, Professor e Empresa Parceira
compartilham a mesma tela de login (`/login`); o sistema tenta achar o `login` nas três
tabelas e confirma a senha com `BCrypt.checkpw(...)` (ver `Aluno`/`Professor`/
`EmpresaParceira.autenticar(senha)`). Rotas protegidas por um `HandlerInterceptor`
redirecionam para `/login` se ninguém estiver autenticado. **Cadastro de Aluno e de
Empresa Parceira continuam públicos** (é o próprio fluxo de entrada no sistema) — pequeno
ajuste em relação ao diagrama de casos de uso da Sprint 1, que modelou "Cadastrar-se"
incluindo "Autenticar-se" (logicamente não dá pra exigir login antes de existir conta).
**Autorização (Lab04S01):** cada aluno e cada empresa só edita/exclui o próprio cadastro; o
professor apenas consulta a lista de alunos (para enviar moedas); a empresa não acessa dados
de alunos e só ela edita as próprias vantagens; `/resgates` é exclusivo da empresa.

## Fluxo de moedas

Professor logado envia moedas a um Aluno em `/moedas/enviar`, informando quantidade e
motivo (obrigatório). A regra de negócio (validar saldo, debitar/creditar, montar a
transação) está em `Professor.enviarMoedas(...)`, modelada como no diagrama de classes;
quem persiste tudo é o `MoedaService`. Extrato (`/extrato`)
mostra o saldo e o histórico — de recebimentos para o Aluno, de envios para o Professor.

## Crédito semestral

`CreditoSemestralService.creditarSemestreAtual()` soma 1.000 moedas ao saldo de cada
professor (acumulando o que sobrou) uma vez por semestre letivo (jan–jun = `AAAA-1`,
jul–dez = `AAAA-2`). Roda na inicialização da aplicação e todo dia à meia-noite
(`@Scheduled`); o campo `Professor.semestreUltimoCredito` (coluna `semestre_ultimo_credito`, já refletida nos diagramas de classes e ER) impede crédito duplicado no mesmo
semestre, mesmo com reinícios. Professores semeados já recebem as 1.000 moedas iniciais e
apenas têm o semestre registrado.

## E-mail real (SMTP opcional)

Por padrão os e-mails são **simulados** (registrados no log). Para enviar de verdade, defina as
variáveis de ambiente antes de subir a aplicação:

```powershell
$env:SPRING_MAIL_HOST="smtp.exemplo.com"; $env:SPRING_MAIL_PORT="587"
$env:SPRING_MAIL_USERNAME="usuario"; $env:SPRING_MAIL_PASSWORD="senha"
$env:MAIL_FROM="moeda@exemplo.com"   # remetente (opcional)
# MAIL_AUTH=false se o servidor SMTP não exigir autenticação
```

Falha no SMTP é registrada no log e não desfaz o resgate/envio já confirmado.

## Resgate de vantagem

Aluno logado resgata uma Vantagem na própria listagem (`/vantagens`, botão "Resgatar").
`Aluno.resgatarVantagem(...)` valida saldo suficiente, debita e gera o código do cupom
(`UUID`); o `ResgateService` persiste e aciona as notificações.

## Notificações por e-mail

`NotificacaoEmailService` envia o e-mail ao aluno ao receber moeda e ao resgatar vantagem
(cupom), e à empresa parceira (código para conferência). Com SMTP configurado (ver
[E-mail real](#e-mail-real-smtp-opcional)) o envio é real; sem SMTP, o conteúdo é registrado
no **log da aplicação** (modo simulado). Os e-mails são disparados após o commit da transação.

## Credenciais de teste

Professores semeados pelo `DataSeeder` (senha antes do hash):

| Login            | Senha  | Instituição |
| ----------------- | ------ | ----------- |
| `milena.adao`      | `123456` | PUC Minas   |
| `carlos.andrade`   | `123456` | UFMG        |

Alunos e Empresas Parceiras se cadastram pela própria tela de login (`/alunos/novo` e
`/empresas-parceiras/novo`).

## Como executar

Pré-requisito: **JDK 17 ou superior** instalado (`java -version`; no Windows, com `JAVA_HOME`
configurado). O Maven é baixado automaticamente pelo Maven Wrapper, não precisa instalar nada além
do JDK. Porta usada: **8080**.

```powershell
# Windows (PowerShell)
cd lab04/app
.\mvnw.cmd spring-boot:run
```

```bash
# Linux / macOS
cd lab04/app
./mvnw spring-boot:run
```

Para rodar os testes: `./mvnw test` (ou `.\mvnw.cmd test`). Os dados locais ficam em `app/data/`
(apague a pasta para recomeçar do zero; os professores e instituições são recriados na subida).

Depois, acesse http://localhost:8080/ — redireciona pra `/login` se ninguém estiver
autenticado. A partir daí:

- Entrar com um professor semeado (ver Credenciais de teste) ou cadastrar um Aluno/Empresa
  Parceira novo em `/alunos/novo` / `/empresas-parceiras/novo`.
- http://localhost:8080/extrato — saldo e histórico (Aluno ou Professor logado).
- http://localhost:8080/moedas/enviar — Professor envia moedas a um Aluno.
- http://localhost:8080/vantagens — listar/cadastrar vantagens (Empresa Parceira) e
  resgatar (Aluno).
- http://localhost:8080/h2-console — console do banco H2 (JDBC URL:
  `jdbc:h2:file:./data/moedaestudantil`, usuário `sa`, senha em branco).

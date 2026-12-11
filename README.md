# Projeto de Software — PUC Minas (Engenharia de Software)

Repositório da disciplina **Projeto de Software** (Profa. Milena Menezes Adão), 2º semestre/2026,
organizado como *monorepo*: cada laboratório fica em uma pasta, e a `master` guarda a **versão
final** de todos eles.

## Como rodar o projeto (passo a passo)

> Quer só ver funcionando, sem instalar nada? Acesse **https://labdesenvsoft-vercel.vercel.app**
> (na primeira vez pode levar ~1 minuto: é o plano gratuito acordando) e use o login de teste do passo 5.

**1. Pré-requisitos**
- **JDK 17 ou superior** (confira com `java -version`). Não precisa instalar Maven: o projeto traz o Maven Wrapper.
- **Git** e a porta **8080** livre.

**2. Baixar o código e entrar na pasta do sistema**
```bash
git clone https://github.com/tiagosaraivadev/labDesenvSoft.git
cd labDesenvSoft/lab04/app
```

**3. Iniciar a aplicação**
```powershell
# Windows (PowerShell)
.\mvnw.cmd spring-boot:run
```
```bash
# Linux / macOS
./mvnw spring-boot:run
```
Na primeira vez ele baixa o Maven e as dependências (2 a 5 minutos). Está pronto quando o terminal
mostrar `Started MoedaEstudantilApplication`. Deixe esse terminal aberto.

**4. Abrir no navegador:** http://localhost:8080 (redireciona para a tela de login).

**5. Entrar**
- Professor já cadastrado: login `milena.adao` (ou `carlos.andrade`), senha `123456`.
- Aluno e empresa parceira se cadastram em http://localhost:8080/alunos/novo e http://localhost:8080/empresas-parceiras/novo.

**6. Roteiro rápido para testar o fluxo completo**
1. Cadastre uma **empresa parceira**, entre com ela e cadastre uma **vantagem** (descrição, foto/URL e custo em moedas).
2. Cadastre um **aluno** (em outra janela anônima, para manter as sessões separadas).
3. Entre como **professor** e use *Enviar Moedas* para dar moedas ao aluno (o motivo é obrigatório).
4. Entre como **aluno**, abra *Vantagens* e clique em *Resgatar*; confira o *Extrato*.
5. Entre como **empresa** e abra *Resgates* para ver o código do cupom.
6. Os e-mails (recebimento de moedas, cupom e aviso à empresa) aparecem **no terminal** como `[E-MAIL SIMULADO]`;
   para envio real, veja [E-mail real](lab04/README.md#e-mail-real-smtp-opcional).

**7. Rodar os testes automatizados** (62 testes), na mesma pasta `lab04/app`:
```bash
./mvnw test        # Windows: .\mvnw.cmd test
```

**Problemas comuns**
| Sintoma | Solução |
| --- | --- |
| `JAVA_HOME not found` (Windows) | Defina `JAVA_HOME` com a pasta do JDK e abra um novo terminal |
| `Port 8080 was already in use` | Feche o outro programa ou rode com `--server.port=8081` |
| `Permission denied` ao rodar `./mvnw` | `chmod +x mvnw` (já vem executável no clone recente) |
| Quero começar do zero | Pare a aplicação e apague a pasta `lab04/app/data` |

## Mapa do repositório

| Pasta | Laboratório | O que é | Tecnologias |
| --- | --- | --- | --- |
| [`lab01/`](lab01) | Laboratório 1 | Portfólio profissional (site estático) | HTML, CSS, JavaScript, EmailJS |
| [`lab02/`](lab02) | Laboratório 2 | Modelagem inicial (casos de uso e classes) | UML / Mermaid |
| [`lab03/`](lab03) | Laboratório 3 | **Sistema de Moeda Estudantil** — versão da Release 1 | Java 17, Spring Boot, Thymeleaf, JPA, H2 |
| [`lab04/`](lab04) | Laboratório 4 | **Sistema de Moeda Estudantil** — Release 2 (versão mais recente) | + PostgreSQL, Docker, Render, Vercel |
| [`lab05/`](lab05) | Laboratório 5 | **Sistema de Moeda Estudantil**: Release 3 (padrões de projeto; em andamento) | Singleton, State, GRASP |

> O sistema que deve ser avaliado é o de **[`lab04/`](lab04)** (contém tudo o que o `lab03/` tem,
> mais as correções, diagramas de sequência/implantação e o deploy). Comece pelo
> [README do lab04](lab04/README.md).

Cada pasta tem o seu próprio README, os diagramas em `docs/` e o enunciado em `docs/enunciado.pdf`.

## Sistema de Moeda Estudantil (lab04)

Professores distribuem moedas virtuais a alunos como reconhecimento; os alunos trocam as moedas por
vantagens oferecidas por empresas parceiras, com notificação por e-mail e cupom de resgate.

- **Arquitetura:** MVC — Controller → Service → Repository (Spring Data JPA) → banco.
- **Modelagem:** casos de uso, histórias de usuário, classes, componentes, ER, sequência,
  visão geral de interação e implantação (em [`lab04/docs`](lab04/docs)).
- **Testes:** 62 testes automatizados, incluindo um em PostgreSQL real.
- **Execução local:** veja o [passo a passo](#como-rodar-o-projeto-passo-a-passo) no topo deste README.
- **Nuvem:** https://labdesenvsoft-vercel.vercel.app (Vercel → Render, aplicação + PostgreSQL) — ver
  [Implantação na nuvem](lab04/README.md#implantação-na-nuvem-lab04s02).

## Histórico das entregas (branches)

A `master` é o estado final. O histórico de cada sprint continua disponível nas branches abaixo
(cada uma parte da anterior):

| Laboratório | Sprints |
| --- | --- |
| Lab 1 | `lab/01/s01` · `lab/01/s02` · `lab/01/s03` |
| Lab 2 | `lab/02/s01` · `lab/02/s02` |
| Lab 3 | `lab/03/s01` · `lab/03/s02` · `lab/03/s03` |
| Lab 4 | `lab/04/s01` · `lab/04/s02` |
| Lab 5 | `lab/05/s01` |

## Outros arquivos da raiz

- [`render.yaml`](render.yaml) — Blueprint do Render (banco + serviço web do lab04).
- [`.github/workflows/pages.yml`](.github/workflows/pages.yml) — publica o portfólio (`lab01/`) no GitHub Pages.
- Portfólio publicado: https://tiagosaraivadev.github.io/labDesenvSoft/

# Projeto de Software — PUC Minas (Engenharia de Software)

Repositório da disciplina **Projeto de Software** (Profa. Milena Menezes Adão), 2º semestre/2026,
organizado como *monorepo*: cada laboratório fica em uma pasta, e a `master` guarda a **versão
final** de todos eles.

## Mapa do repositório

| Pasta | Laboratório | O que é | Tecnologias |
| --- | --- | --- | --- |
| [`lab01/`](lab01) | Laboratório 1 | Portfólio profissional (site estático) | HTML, CSS, JavaScript, EmailJS |
| [`lab02/`](lab02) | Laboratório 2 | Modelagem inicial (casos de uso e classes) | UML / Mermaid |
| [`lab03/`](lab03) | Laboratório 3 | **Sistema de Moeda Estudantil** — versão da Release 1 | Java 17, Spring Boot, Thymeleaf, JPA, H2 |
| [`lab04/`](lab04) | Laboratório 4 | **Sistema de Moeda Estudantil** — Release 2 (versão mais recente) | + PostgreSQL, Docker, Render, Vercel |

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
- **Execução local:** `cd lab04/app` e `.\mvnw.cmd spring-boot:run` (só precisa de JDK 17+).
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

## Outros arquivos da raiz

- [`render.yaml`](render.yaml) — Blueprint do Render (banco + serviço web do lab04).
- [`.github/workflows/pages.yml`](.github/workflows/pages.yml) — publica o portfólio (`lab01/`) no GitHub Pages.
- Portfólio publicado: https://tiagosaraivadev.github.io/labDesenvSoft/

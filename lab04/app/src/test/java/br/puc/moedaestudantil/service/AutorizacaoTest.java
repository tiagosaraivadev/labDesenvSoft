package br.puc.moedaestudantil.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.puc.moedaestudantil.auth.Sessao;
import br.puc.moedaestudantil.model.Aluno;
import br.puc.moedaestudantil.model.EmpresaParceira;
import br.puc.moedaestudantil.model.Vantagem;
import br.puc.moedaestudantil.repository.AlunoRepository;
import br.puc.moedaestudantil.repository.EmpresaParceiraRepository;
import br.puc.moedaestudantil.repository.InstituicaoRepository;
import br.puc.moedaestudantil.repository.ProfessorRepository;
import br.puc.moedaestudantil.repository.VantagemRepository;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class AutorizacaoTest {

    private static final String FORM = "application/x-www-form-urlencoded";

    @Autowired
    private AlunoService alunoService;

    @Autowired
    private EmpresaParceiraService empresaService;

    @Autowired
    private VantagemService vantagemService;

    @Autowired
    private AlunoRepository alunoRepository;

    @Autowired
    private EmpresaParceiraRepository empresaRepository;

    @Autowired
    private VantagemRepository vantagemRepository;

    @Autowired
    private ProfessorRepository professorRepository;

    @Autowired
    private InstituicaoRepository instituicaoRepository;

    @Autowired
    private MockMvc mockMvc;

    private Aluno aluno(String sufixo) {
        Aluno a = new Aluno();
        a.setNome("Aluno " + sufixo);
        a.setLogin("az-" + sufixo);
        a.setSenha("abc123");
        a.setCpf("cpf-az-" + sufixo);
        a.setRg("rg");
        a.setEndereco("Rua A");
        a.setEmail("az" + sufixo + "@x.com");
        a.setCurso("ES");
        a.setInstituicao(instituicaoRepository.findAll().get(0));
        return alunoService.cadastrar(a);
    }

    private EmpresaParceira empresa(String sufixo) {
        EmpresaParceira e = new EmpresaParceira();
        e.setNome("Empresa " + sufixo);
        e.setLogin("az-emp-" + sufixo);
        e.setSenha("abc123");
        e.setCnpj("cnpj-az-" + sufixo);
        e.setNomeFantasia("Fantasia " + sufixo);
        e.setEmail("empresa@x.com");
        return empresaService.cadastrar(e);
    }

    private MockHttpSession sessao(String tipo, Long id) {
        MockHttpSession session = new MockHttpSession();
        Sessao.logar(session, tipo, id, "Fulano");
        return session;
    }

    private String edicaoAluno(String nome, String login, String cpf, String email) {
        return "nome=" + nome + "&login=" + login + "&senha=&cpf=" + cpf
                + "&rg=1&endereco=r&email=" + email + "&curso=ES&instituicaoId=1";
    }

    @Test
    void alunoNaoEditaNemExcluiOutroAluno() throws Exception {
        Aluno a = aluno("a1");
        Aluno b = aluno("b1");
        MockHttpSession comoA = sessao(Sessao.TIPO_ALUNO, a.getId());

        mockMvc.perform(post("/alunos/" + b.getId() + "/editar").session(comoA).contentType(FORM)
                .content(edicaoAluno("HACK", "az-b1", "cpf-az-b1", "azb1@x.com")))
                .andExpect(redirectedUrl("/alunos"));
        mockMvc.perform(get("/alunos/" + b.getId() + "/editar").session(comoA))
                .andExpect(redirectedUrl("/alunos"));
        mockMvc.perform(post("/alunos/" + b.getId() + "/excluir").session(comoA))
                .andExpect(redirectedUrl("/alunos"));

        Aluno depois = alunoRepository.findById(b.getId()).orElseThrow();
        assertEquals("Aluno b1", depois.getNome());
    }

    @Test
    void alunoEditaOProprioCadastro() throws Exception {
        Aluno a = aluno("a2");

        mockMvc.perform(post("/alunos/" + a.getId() + "/editar").session(sessao(Sessao.TIPO_ALUNO, a.getId()))
                .contentType(FORM).content(edicaoAluno("NovoNome", "az-a2", "cpf-az-a2", "aza2@x.com")))
                .andExpect(redirectedUrl("/alunos"));

        assertEquals("NovoNome", alunoRepository.findById(a.getId()).orElseThrow().getNome());
    }

    @Test
    void alunoExcluiAPropriaContaEASessaoEncerra() throws Exception {
        Aluno a = aluno("a3");
        MockHttpSession session = sessao(Sessao.TIPO_ALUNO, a.getId());

        mockMvc.perform(post("/alunos/" + a.getId() + "/excluir").session(session))
                .andExpect(redirectedUrl("/login"));

        assertEquals(false, alunoRepository.findById(a.getId()).isPresent());
        assertTrue(session.isInvalid());
    }

    @Test
    void listaDeAlunosDependeDoPerfil() throws Exception {
        Aluno a = aluno("l1");
        aluno("l2");
        Long professorId = professorRepository.findAll().get(0).getId();
        Long empresaId = empresa("l1").getId();

        mockMvc.perform(get("/alunos").session(sessao(Sessao.TIPO_ALUNO, a.getId()))).andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Aluno l1")))
                .andExpect(content().string(Matchers.not(Matchers.containsString("Aluno l2"))));

        mockMvc.perform(get("/alunos").session(sessao(Sessao.TIPO_PROFESSOR, professorId))).andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Aluno l2")))
                .andExpect(content().string(Matchers.not(Matchers.containsString("Excluir"))));

        mockMvc.perform(get("/alunos").session(sessao(Sessao.TIPO_EMPRESA, empresaId)))
                .andExpect(redirectedUrl("/vantagens"));
    }

    @Test
    void professorNaoExcluiAluno() throws Exception {
        Aluno a = aluno("p1");
        Long professorId = professorRepository.findAll().get(0).getId();

        mockMvc.perform(post("/alunos/" + a.getId() + "/excluir").session(sessao(Sessao.TIPO_PROFESSOR, professorId)))
                .andExpect(redirectedUrl("/alunos"));

        assertNotNull(alunoRepository.findById(a.getId()).orElse(null));
    }

    @Test
    void empresaNaoEditaNemExcluiOutraEmpresa() throws Exception {
        EmpresaParceira dona = empresa("e1");
        EmpresaParceira intrusa = empresa("e2");
        MockHttpSession comoIntrusa = sessao(Sessao.TIPO_EMPRESA, intrusa.getId());

        mockMvc.perform(post("/empresas-parceiras/" + dona.getId() + "/editar").session(comoIntrusa)
                .contentType(FORM).content("nome=HACK&login=az-emp-e1&senha=&cnpj=cnpj-az-e1&email=e@x.com&nomeFantasia=H"))
                .andExpect(redirectedUrl("/empresas-parceiras"));
        mockMvc.perform(post("/empresas-parceiras/" + dona.getId() + "/excluir").session(comoIntrusa))
                .andExpect(redirectedUrl("/empresas-parceiras"));

        assertEquals("Empresa e1", empresaRepository.findById(dona.getId()).orElseThrow().getNome());
    }

    @Test
    void alunoNaoEditaEmpresaNemCadastraVantagem() throws Exception {
        Aluno a = aluno("v1");
        EmpresaParceira e = empresa("v1");
        MockHttpSession comoAluno = sessao(Sessao.TIPO_ALUNO, a.getId());
        long antes = vantagemRepository.count();

        mockMvc.perform(post("/empresas-parceiras/" + e.getId() + "/editar").session(comoAluno).contentType(FORM)
                .content("nome=HACK&login=az-emp-v1&senha=&cnpj=cnpj-az-v1&email=e@x.com&nomeFantasia=H"))
                .andExpect(redirectedUrl("/empresas-parceiras"));
        mockMvc.perform(get("/vantagens/novo").session(comoAluno)).andExpect(redirectedUrl("/vantagens"));
        mockMvc.perform(post("/vantagens").session(comoAluno).contentType(FORM)
                .content("descricao=x&foto=x&custoEmMoedas=1")).andExpect(redirectedUrl("/login"));

        assertEquals("Empresa v1", empresaRepository.findById(e.getId()).orElseThrow().getNome());
        assertEquals(antes, vantagemRepository.count());
    }

    @Test
    void botoesDeVantagemAparecemSoParaAEmpresaDona() throws Exception {
        EmpresaParceira dona = empresa("b1");
        EmpresaParceira outra = empresa("b2");
        Vantagem v = new Vantagem();
        v.setDescricao("Vantagem da dona");
        v.setFoto("x");
        v.setCustoEmMoedas(10);
        v.setEmpresaParceira(dona);
        vantagemService.salvar(v);

        mockMvc.perform(get("/vantagens").session(sessao(Sessao.TIPO_EMPRESA, dona.getId())))
                .andExpect(content().string(Matchers.containsString("Excluir")))
                .andExpect(content().string(Matchers.containsString("+ Nova Vantagem")));

        mockMvc.perform(get("/vantagens").session(sessao(Sessao.TIPO_EMPRESA, outra.getId())))
                .andExpect(content().string(Matchers.not(Matchers.containsString("Excluir"))));

        mockMvc.perform(get("/vantagens").session(sessao(Sessao.TIPO_ALUNO, aluno("btn1").getId())))
                .andExpect(content().string(Matchers.not(Matchers.containsString("+ Nova Vantagem"))))
                .andExpect(content().string(Matchers.not(Matchers.containsString("Excluir"))));
    }
}

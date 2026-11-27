package br.puc.moedaestudantil.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.puc.moedaestudantil.auth.Sessao;
import br.puc.moedaestudantil.model.Aluno;
import br.puc.moedaestudantil.model.EmpresaParceira;
import br.puc.moedaestudantil.model.OperacaoNaoPermitidaException;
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
class ExclusaoComHistoricoTest {

    @Autowired
    private AlunoService alunoService;

    @Autowired
    private EmpresaParceiraService empresaService;

    @Autowired
    private VantagemService vantagemService;

    @Autowired
    private MoedaService moedaService;

    @Autowired
    private ResgateService resgateService;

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
        a.setLogin("ex-" + sufixo);
        a.setSenha("abc123");
        a.setCpf("cpf-ex-" + sufixo);
        a.setRg("rg");
        a.setEndereco("Rua A");
        a.setEmail("ex" + sufixo + "@x.com");
        a.setCurso("ES");
        a.setInstituicao(instituicaoRepository.findAll().get(0));
        return alunoService.cadastrar(a);
    }

    private EmpresaParceira empresa(String sufixo) {
        EmpresaParceira e = new EmpresaParceira();
        e.setNome("Empresa " + sufixo);
        e.setLogin("ex-emp-" + sufixo);
        e.setSenha("abc123");
        e.setCnpj("cnpj-ex-" + sufixo);
        e.setNomeFantasia("Fantasia");
        e.setEmail("empresa@x.com");
        return empresaService.cadastrar(e);
    }

    private Vantagem vantagem(EmpresaParceira empresa, int custo) {
        Vantagem v = new Vantagem();
        v.setDescricao("Desc");
        v.setFoto("x");
        v.setCustoEmMoedas(custo);
        v.setEmpresaParceira(empresa);
        return vantagemService.salvar(v);
    }

    private MockHttpSession sessao(String tipo, Long id) {
        MockHttpSession session = new MockHttpSession();
        Sessao.logar(session, tipo, id, "Fulano");
        return session;
    }

    /** Dá moedas ao aluno (via professor) e resgata a vantagem, gerando histórico dos dois tipos. */
    private void gerarHistorico(Aluno aluno, Vantagem vantagem) {
        Long professorId = professorRepository.findAll().get(0).getId();
        moedaService.enviar(professorId, aluno.getId(), 50, "Participação");
        resgateService.resgatar(aluno.getId(), vantagem.getId());
    }

    @Test
    void alunoSemHistoricoPodeSerExcluido() {
        Aluno a = aluno("limpo");

        alunoService.excluir(a.getId());

        assertFalse(alunoRepository.findById(a.getId()).isPresent());
    }

    @Test
    void alunoComHistoricoNaoPodeSerExcluido() {
        Aluno a = aluno("hist");
        gerarHistorico(a, vantagem(empresa("hist"), 10));

        assertThrows(OperacaoNaoPermitidaException.class, () -> alunoService.excluir(a.getId()));
        assertTrue(alunoRepository.findById(a.getId()).isPresent());
    }

    @Test
    void vantagemJaResgatadaNaoPodeSerExcluidaMasSemResgateSim() {
        Aluno a = aluno("vres");
        EmpresaParceira e = empresa("vres");
        Vantagem resgatada = vantagem(e, 10);
        Vantagem livre = vantagem(e, 20);
        gerarHistorico(a, resgatada);

        assertThrows(OperacaoNaoPermitidaException.class, () -> vantagemService.excluir(resgatada.getId()));
        assertTrue(vantagemRepository.findById(resgatada.getId()).isPresent());

        vantagemService.excluir(livre.getId());
        assertFalse(vantagemRepository.findById(livre.getId()).isPresent());
    }

    @Test
    void empresaSemResgatesApagaTambemSuasVantagens() {
        EmpresaParceira e = empresa("semres");
        Vantagem v = vantagem(e, 10);

        empresaService.excluir(e.getId());

        assertFalse(empresaRepository.findById(e.getId()).isPresent());
        assertFalse(vantagemRepository.findById(v.getId()).isPresent());
    }

    @Test
    void empresaComVantagemResgatadaNaoPodeSerExcluida() {
        EmpresaParceira e = empresa("comres");
        Vantagem v = vantagem(e, 10);
        gerarHistorico(aluno("comres"), v);

        assertThrows(OperacaoNaoPermitidaException.class, () -> empresaService.excluir(e.getId()));
        assertTrue(empresaRepository.findById(e.getId()).isPresent());
        assertTrue(vantagemRepository.findById(v.getId()).isPresent());
    }

    @Test
    void telaMostraMensagemEMantemASessaoQuandoExclusaoEBloqueada() throws Exception {
        Aluno a = aluno("tela");
        gerarHistorico(a, vantagem(empresa("tela"), 10));
        MockHttpSession session = sessao(Sessao.TIPO_ALUNO, a.getId());

        mockMvc.perform(post("/alunos/" + a.getId() + "/excluir").session(session)).andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Não é possível excluir")));

        assertFalse(session.isInvalid());
        assertEquals(true, alunoRepository.findById(a.getId()).isPresent());
    }

    @Test
    void telaDeVantagemMostraMensagemQuandoJaFoiResgatada() throws Exception {
        EmpresaParceira e = empresa("tv");
        Vantagem v = vantagem(e, 10);
        gerarHistorico(aluno("tv"), v);

        mockMvc.perform(post("/vantagens/" + v.getId() + "/excluir").session(sessao(Sessao.TIPO_EMPRESA, e.getId())))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("já foi resgatada")));
    }

    @Test
    void telaDeEmpresaMostraMensagemQuandoHaResgates() throws Exception {
        EmpresaParceira e = empresa("te");
        gerarHistorico(aluno("te"), vantagem(e, 10));

        mockMvc.perform(post("/empresas-parceiras/" + e.getId() + "/excluir")
                .session(sessao(Sessao.TIPO_EMPRESA, e.getId()))).andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Não é possível excluir")));
    }

    @Test
    void exclusaoPermitidaRedirecionaParaLogin() throws Exception {
        Aluno a = aluno("redir");

        mockMvc.perform(post("/alunos/" + a.getId() + "/excluir").session(sessao(Sessao.TIPO_ALUNO, a.getId())))
                .andExpect(redirectedUrl("/login"));
    }
}

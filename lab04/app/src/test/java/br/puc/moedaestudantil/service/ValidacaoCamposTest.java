package br.puc.moedaestudantil.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.puc.moedaestudantil.auth.Sessao;
import br.puc.moedaestudantil.model.Aluno;
import br.puc.moedaestudantil.model.CadastroInvalidoException;
import br.puc.moedaestudantil.model.EmpresaParceira;
import br.puc.moedaestudantil.model.Vantagem;
import br.puc.moedaestudantil.repository.AlunoRepository;
import br.puc.moedaestudantil.repository.InstituicaoRepository;
import java.util.function.Consumer;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ValidacaoCamposTest {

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
    private InstituicaoRepository instituicaoRepository;

    @Autowired
    private MockMvc mockMvc;

    private Aluno alunoValido(String sufixo) {
        Aluno a = new Aluno();
        a.setNome("Aluno " + sufixo);
        a.setLogin("vc-" + sufixo);
        a.setSenha("abc123");
        a.setCpf("cpf-vc-" + sufixo);
        a.setRg("rg");
        a.setEndereco("Rua A");
        a.setEmail("vc" + sufixo + "@x.com");
        a.setCurso("ES");
        a.setInstituicao(instituicaoRepository.findAll().get(0));
        return a;
    }

    private void exigeMensagem(Aluno a, String trecho) {
        CadastroInvalidoException e = assertThrows(CadastroInvalidoException.class, () -> alunoService.cadastrar(a));
        assertTrue(e.getMessage().contains(trecho), e.getMessage());
    }

    private void campoVazio(String id, Consumer<Aluno> quebra, String campo) {
        Aluno a = alunoValido("caso-" + id);
        quebra.accept(a);
        exigeMensagem(a, campo);
    }

    @Test
    void alunoSemCadaCampoObrigatorioERecusado() {
        campoVazio("nome", a -> a.setNome(" "), "Nome");
        campoVazio("login", a -> a.setLogin(""), "Login");
        campoVazio("senha", a -> a.setSenha(null), "Senha");
        campoVazio("cpf", a -> a.setCpf(""), "CPF");
        campoVazio("rg", a -> a.setRg(""), "RG");
        campoVazio("endereco", a -> a.setEndereco(""), "Endereço");
        campoVazio("email", a -> a.setEmail(""), "E-mail");
        campoVazio("curso", a -> a.setCurso(""), "Curso");
    }

    @Test
    void alunoSemInstituicaoOuComEmailInvalidoERecusado() {
        Aluno semInstituicao = alunoValido("sem-inst");
        semInstituicao.setInstituicao(null);
        exigeMensagem(semInstituicao, "instituição");

        Aluno emailRuim = alunoValido("email-ruim");
        emailRuim.setEmail("naoehemail");
        exigeMensagem(emailRuim, "e-mail válido");
    }

    @Test
    void edicaoComSenhaEmBrancoMantemASenhaAtual() {
        Aluno salvo = alunoService.cadastrar(alunoValido("edit"));
        String hash = alunoRepository.findById(salvo.getId()).orElseThrow().getSenha();

        Aluno form = alunoValido("edit");
        form.setSenha("");
        assertDoesNotThrow(() -> alunoService.atualizar(salvo.getId(), form));

        assertEquals(hash, alunoRepository.findById(salvo.getId()).orElseThrow().getSenha());
    }

    @Test
    void empresaSemCamposObrigatoriosERecusada() {
        EmpresaParceira e = new EmpresaParceira();
        e.setNome("E");
        e.setLogin("vc-emp");
        e.setSenha("abc123");
        e.setCnpj("cnpj-vc");
        CadastroInvalidoException ex = assertThrows(CadastroInvalidoException.class, () -> empresaService.cadastrar(e));
        assertTrue(ex.getMessage().contains("Nome fantasia"));

        e.setNomeFantasia("F");
        e.setEmail("empresa@x.com");
        e.setSenha("");
        assertThrows(CadastroInvalidoException.class, () -> empresaService.cadastrar(e));
    }

    @Test
    void empresaSemEmailOuComEmailInvalidoERecusada() {
        EmpresaParceira e = new EmpresaParceira();
        e.setNome("E");
        e.setLogin("vc-emp-mail");
        e.setSenha("abc123");
        e.setCnpj("cnpj-vc-mail");
        e.setNomeFantasia("F");

        CadastroInvalidoException semEmail = assertThrows(CadastroInvalidoException.class,
                () -> empresaService.cadastrar(e));
        assertTrue(semEmail.getMessage().contains("E-mail"));

        e.setEmail("naoehemail");
        CadastroInvalidoException invalido = assertThrows(CadastroInvalidoException.class,
                () -> empresaService.cadastrar(e));
        assertTrue(invalido.getMessage().contains("e-mail válido"));

        e.setEmail("contato@empresa.com");
        assertEquals("contato@empresa.com", empresaService.cadastrar(e).getEmail());
    }

    @Test
    void vantagemSemDescricaoOuFotoERecusada() {
        Vantagem v = new Vantagem();
        v.setFoto("x");
        v.setCustoEmMoedas(10);
        assertThrows(CadastroInvalidoException.class, () -> vantagemService.salvar(v));

        v.setDescricao("Desc");
        v.setFoto(" ");
        assertThrows(CadastroInvalidoException.class, () -> vantagemService.salvar(v));
    }

    @Test
    void telaRecusaCadastroVazioSemCriarRegistro() throws Exception {
        long antes = alunoRepository.count();

        mockMvc.perform(post("/alunos").contentType(FORM).content("nome=&login=&senha="))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("é obrigatório")));

        mockMvc.perform(post("/empresas-parceiras").contentType(FORM).content("nome=&login=&senha="))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("é obrigatório")));

        assertEquals(antes, alunoRepository.count());
    }

    @Test
    void telaDeVantagemRecusaDescricaoVazia() throws Exception {
        EmpresaParceira e = new EmpresaParceira();
        e.setNome("E");
        e.setLogin("vc-emp2");
        e.setSenha("abc123");
        e.setCnpj("cnpj-vc2");
        e.setNomeFantasia("F");
        e.setEmail("empresa@x.com");
        EmpresaParceira salva = empresaService.cadastrar(e);
        MockHttpSession session = new MockHttpSession();
        Sessao.logar(session, Sessao.TIPO_EMPRESA, salva.getId(), "E");

        mockMvc.perform(post("/vantagens").session(session).contentType(FORM)
                .content("descricao=&foto=x&custoEmMoedas=10")).andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Descrição é obrigatório")));
    }
}

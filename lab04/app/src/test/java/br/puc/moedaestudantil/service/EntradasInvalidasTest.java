package br.puc.moedaestudantil.service;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.puc.moedaestudantil.auth.Sessao;
import br.puc.moedaestudantil.model.Aluno;
import br.puc.moedaestudantil.repository.InstituicaoRepository;
import br.puc.moedaestudantil.repository.ProfessorRepository;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class EntradasInvalidasTest {

    private static final String FORM = "application/x-www-form-urlencoded";

    @Autowired
    private AlunoService alunoService;

    @Autowired
    private ProfessorRepository professorRepository;

    @Autowired
    private InstituicaoRepository instituicaoRepository;

    @Autowired
    private MockMvc mockMvc;

    private MockHttpSession sessao(String tipo, Long id) {
        MockHttpSession session = new MockHttpSession();
        Sessao.logar(session, tipo, id, "Fulano");
        return session;
    }

    private MockHttpSession professor() {
        return sessao(Sessao.TIPO_PROFESSOR, professorRepository.findAll().get(0).getId());
    }

    private Aluno aluno(String sufixo) {
        Aluno a = new Aluno();
        a.setNome("Aluno " + sufixo);
        a.setLogin("ei-" + sufixo);
        a.setSenha("abc123");
        a.setCpf("cpf-ei-" + sufixo);
        a.setRg("rg");
        a.setEndereco("Rua A");
        a.setEmail("ei" + sufixo + "@x.com");
        a.setCurso("ES");
        a.setInstituicao(instituicaoRepository.findAll().get(0));
        return alunoService.cadastrar(a);
    }

    @Test
    void enviarMoedasParaAlunoInexistenteMostraMensagemNoFormulario() throws Exception {
        mockMvc.perform(post("/moedas/enviar").session(professor()).contentType(FORM)
                .content("alunoId=999999&quantidade=1&motivo=x")).andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Aluno não encontrado.")));
    }

    @Test
    void resgatarVantagemInexistenteMostraMensagem() throws Exception {
        Aluno a = aluno("res");

        mockMvc.perform(post("/vantagens/999999/resgatar").session(sessao(Sessao.TIPO_ALUNO, a.getId())))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Vantagem não encontrada.")));
    }

    @Test
    void quantidadeNaoNumericaRetornaPaginaDeErroAmigavel() throws Exception {
        mockMvc.perform(post("/moedas/enviar").session(professor()).contentType(FORM)
                .content("alunoId=1&quantidade=abc&motivo=x")).andExpect(status().isBadRequest())
                .andExpect(content().string(Matchers.containsString("Requisição inválida")));
    }

    @Test
    void parametroObrigatorioAusenteRetornaPaginaDeErroAmigavel() throws Exception {
        mockMvc.perform(post("/moedas/enviar").session(professor()).contentType(FORM).content("alunoId=1"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(Matchers.containsString("Requisição inválida")));
    }

    @Test
    void editarEExcluirRegistrosInexistentesNaoGeramErro500() throws Exception {
        Aluno a = aluno("inex");
        MockHttpSession comoAluno = sessao(Sessao.TIPO_ALUNO, a.getId());

        mockMvc.perform(get("/alunos/999999/editar").session(comoAluno)).andExpect(status().is3xxRedirection());
        mockMvc.perform(post("/alunos/999999/excluir").session(comoAluno)).andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/vantagens/999999/editar").session(comoAluno)).andExpect(status().is3xxRedirection());
        mockMvc.perform(post("/vantagens/999999/excluir").session(comoAluno)).andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/empresas-parceiras/999999/editar").session(comoAluno))
                .andExpect(status().is3xxRedirection());
    }
}

package br.puc.moedaestudantil.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.puc.moedaestudantil.auth.Sessao;
import br.puc.moedaestudantil.model.Aluno;
import br.puc.moedaestudantil.model.EmpresaParceira;
import br.puc.moedaestudantil.model.Resgate;
import br.puc.moedaestudantil.model.Vantagem;
import br.puc.moedaestudantil.repository.AlunoRepository;
import br.puc.moedaestudantil.repository.InstituicaoRepository;
import java.util.List;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ConsultaResgatesTest {

    @Autowired
    private AlunoService alunoService;

    @Autowired
    private EmpresaParceiraService empresaService;

    @Autowired
    private VantagemService vantagemService;

    @Autowired
    private ResgateService resgateService;

    @Autowired
    private ConsultaResgatesService consultaResgatesService;

    @Autowired
    private AlunoRepository alunoRepository;

    @Autowired
    private InstituicaoRepository instituicaoRepository;

    @Autowired
    private MockMvc mockMvc;

    private Aluno aluno(String sufixo) {
        Aluno a = new Aluno();
        a.setNome("Aluno " + sufixo);
        a.setLogin("cr-" + sufixo);
        a.setSenha("abc123");
        a.setCpf("cpf-cr-" + sufixo);
        a.setRg("rg");
        a.setEndereco("Rua A");
        a.setEmail("cr" + sufixo + "@x.com");
        a.setCurso("ES");
        a.setInstituicao(instituicaoRepository.findAll().get(0));
        Aluno salvo = alunoService.cadastrar(a);
        salvo.setSaldoMoedas(1000);
        return alunoRepository.save(salvo);
    }

    private EmpresaParceira empresa(String sufixo) {
        EmpresaParceira e = new EmpresaParceira();
        e.setNome("Empresa " + sufixo);
        e.setLogin("cr-emp-" + sufixo);
        e.setSenha("abc123");
        e.setCnpj("cnpj-cr-" + sufixo);
        e.setNomeFantasia("Fantasia");
        e.setEmail("empresa@x.com");
        return empresaService.cadastrar(e);
    }

    private Vantagem vantagem(EmpresaParceira empresa, String descricao) {
        Vantagem v = new Vantagem();
        v.setDescricao(descricao);
        v.setFoto("x");
        v.setCustoEmMoedas(10);
        v.setEmpresaParceira(empresa);
        return vantagemService.salvar(v);
    }

    private MockHttpSession sessao(String tipo, Long id) {
        MockHttpSession session = new MockHttpSession();
        Sessao.logar(session, tipo, id, "Fulano");
        return session;
    }

    @Test
    void empresaVeSomenteOsResgatesDasSuasVantagens() {
        EmpresaParceira minha = empresa("a");
        EmpresaParceira outra = empresa("b");
        Aluno aluno = aluno("a");
        Resgate meu = resgateService.resgatar(aluno.getId(), vantagem(minha, "Minha vantagem").getId());
        resgateService.resgatar(aluno.getId(), vantagem(outra, "Vantagem alheia").getId());

        List<Resgate> lista = consultaResgatesService.listarDaEmpresa(minha.getId(), null);

        assertEquals(1, lista.size());
        assertEquals(meu.getCodigoCupom(), lista.get(0).getCodigoCupom());
    }

    @Test
    void filtroPorCodigoIgnoraMaiusculasEAcheiaPorTrecho() {
        EmpresaParceira e = empresa("f");
        Aluno aluno = aluno("f");
        Resgate r1 = resgateService.resgatar(aluno.getId(), vantagem(e, "V1").getId());
        resgateService.resgatar(aluno.getId(), vantagem(e, "V2").getId());

        List<Resgate> achados = consultaResgatesService.listarDaEmpresa(e.getId(),
                r1.getCodigoCupom().toLowerCase().substring(0, 6));

        assertEquals(true, achados.stream().anyMatch(r -> r.getId().equals(r1.getId())));
        assertEquals(0, consultaResgatesService.listarDaEmpresa(e.getId(), "ZZZZZZZZZZ").size());
    }

    @Test
    void telaMostraCodigoEAlunoParaAEmpresaEBloqueiaOutrosPerfis() throws Exception {
        EmpresaParceira e = empresa("t");
        Aluno a = aluno("t");
        Resgate r = resgateService.resgatar(a.getId(), vantagem(e, "Vantagem tela").getId());

        mockMvc.perform(get("/resgates").session(sessao(Sessao.TIPO_EMPRESA, e.getId()))).andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString(r.getCodigoCupom())))
                .andExpect(content().string(Matchers.containsString("Aluno t")));

        mockMvc.perform(get("/resgates").session(sessao(Sessao.TIPO_ALUNO, a.getId())))
                .andExpect(redirectedUrl("/vantagens"));
        mockMvc.perform(get("/resgates")).andExpect(redirectedUrl("/login"));
    }
}

package br.puc.moedaestudantil;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.puc.moedaestudantil.auth.Sessao;
import br.puc.moedaestudantil.model.Aluno;
import br.puc.moedaestudantil.model.EmpresaParceira;
import br.puc.moedaestudantil.model.Professor;
import br.puc.moedaestudantil.model.Vantagem;
import br.puc.moedaestudantil.repository.AlunoRepository;
import br.puc.moedaestudantil.repository.InstituicaoRepository;
import br.puc.moedaestudantil.repository.ProfessorRepository;
import br.puc.moedaestudantil.repository.ResgateRepository;
import br.puc.moedaestudantil.service.AlunoService;
import br.puc.moedaestudantil.service.EmpresaParceiraService;
import br.puc.moedaestudantil.service.MoedaService;
import br.puc.moedaestudantil.service.ResgateService;
import br.puc.moedaestudantil.service.VantagemService;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import java.io.IOException;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import javax.sql.DataSource;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Sobe a aplicação com o perfil "prod" (o mesmo usado no Render) contra um PostgreSQL real,
 * em vez do H2 dos demais testes. Garante que o esquema gerado pelo Hibernate, o seed e as
 * regras de saldo (inclusive a concorrência) funcionam no banco de produção.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("prod")
class ProducaoPostgresTest {

    private static EmbeddedPostgres postgres;

    @DynamicPropertySource
    static void bancoPostgres(DynamicPropertyRegistry registry) throws IOException {
        postgres = EmbeddedPostgres.builder().start();
        registry.add("DB_HOST", () -> "localhost");
        registry.add("DB_PORT", () -> postgres.getPort());
        registry.add("DB_NAME", () -> "postgres");
        registry.add("DB_USER", () -> "postgres");
        registry.add("DB_PASSWORD", () -> "postgres");
    }

    @AfterAll
    static void encerrarPostgres() throws IOException {
        if (postgres != null) {
            postgres.close();
        }
    }

    @Autowired
    private DataSource dataSource;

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
    private ProfessorRepository professorRepository;

    @Autowired
    private ResgateRepository resgateRepository;

    @Autowired
    private InstituicaoRepository instituicaoRepository;

    @Autowired
    private MockMvc mockMvc;

    private Aluno aluno(String sufixo) {
        Aluno a = new Aluno();
        a.setNome("Aluno " + sufixo);
        a.setLogin("pg-" + sufixo);
        a.setSenha("abc123");
        a.setCpf("cpf-pg-" + sufixo);
        a.setRg("rg");
        a.setEndereco("Rua A");
        a.setEmail("pg" + sufixo + "@x.com");
        a.setCurso("ES");
        a.setInstituicao(instituicaoRepository.findAll().get(0));
        return alunoService.cadastrar(a);
    }

    private Vantagem vantagem(String sufixo, int custo) {
        EmpresaParceira e = new EmpresaParceira();
        e.setNome("Empresa " + sufixo);
        e.setLogin("pg-emp-" + sufixo);
        e.setSenha("abc123");
        e.setCnpj("cnpj-pg-" + sufixo);
        e.setNomeFantasia("Fantasia");
        e.setEmail("empresa@x.com");
        Vantagem v = new Vantagem();
        v.setDescricao("Desconto " + sufixo);
        v.setFoto("x");
        v.setCustoEmMoedas(custo);
        v.setEmpresaParceira(empresaService.cadastrar(e));
        return vantagemService.salvar(v);
    }

    @Test
    void usaPostgresESemeiaInstituicoesEProfessores() throws Exception {
        try (Connection c = dataSource.getConnection()) {
            assertEquals("PostgreSQL", c.getMetaData().getDatabaseProductName());
        }
        assertEquals(2, professorRepository.count());
        assertTrue(instituicaoRepository.count() >= 2);
    }

    @Test
    void fluxoCompletoDeMoedasEResgateNoPostgres() throws Exception {
        Aluno a = aluno("fluxo");
        Professor p = professorRepository.findAll().get(0);
        int saldoProfessor = p.getSaldoMoedas();
        Vantagem v = vantagem("fluxo", 30);

        moedaService.enviar(p.getId(), a.getId(), 100, "Participação");
        resgateService.resgatar(a.getId(), v.getId());

        assertEquals(70, alunoRepository.findById(a.getId()).orElseThrow().getSaldoMoedas());
        assertEquals(saldoProfessor - 100, professorRepository.findById(p.getId()).orElseThrow().getSaldoMoedas());
        assertEquals(1, resgateRepository.findByAluno(a).size());

        MockHttpSession session = new MockHttpSession();
        Sessao.logar(session, Sessao.TIPO_ALUNO, a.getId(), a.getNome());
        mockMvc.perform(get("/extrato").session(session)).andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Resgate de vantagem")))
                .andExpect(content().string(Matchers.containsString("Participação")));
    }

    @Test
    void resgatesSimultaneosNaoGastamOMesmoSaldoNoPostgres() throws Exception {
        Aluno a = aluno("conc");
        a.setSaldoMoedas(10);
        alunoRepository.save(a);
        Vantagem v = vantagem("conc", 10);
        int tentativas = 6;
        ExecutorService pool = Executors.newFixedThreadPool(tentativas);
        CountDownLatch largada = new CountDownLatch(1);
        List<Future<Boolean>> resultados = new ArrayList<>();
        for (int i = 0; i < tentativas; i++) {
            resultados.add(pool.submit(() -> {
                largada.await();
                try {
                    resgateService.resgatar(a.getId(), v.getId());
                    return true;
                } catch (RuntimeException e) {
                    return false;
                }
            }));
        }
        largada.countDown();
        int sucessos = 0;
        for (Future<Boolean> f : resultados) {
            if (f.get()) {
                sucessos++;
            }
        }
        pool.shutdown();

        assertEquals(1, sucessos);
        assertEquals(0, alunoRepository.findById(a.getId()).orElseThrow().getSaldoMoedas());
        assertEquals(1, resgateRepository.findByAluno(a).size());
    }

    @Test
    void paginaDeLoginResponde() throws Exception {
        mockMvc.perform(get("/login")).andExpect(status().isOk());
    }
}

package br.puc.moedaestudantil.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import br.puc.moedaestudantil.model.Aluno;
import br.puc.moedaestudantil.model.EmpresaParceira;
import br.puc.moedaestudantil.model.EnvioMoeda;
import br.puc.moedaestudantil.model.Professor;
import br.puc.moedaestudantil.model.Resgate;
import br.puc.moedaestudantil.model.Vantagem;
import br.puc.moedaestudantil.repository.AlunoRepository;
import br.puc.moedaestudantil.repository.EnvioMoedaRepository;
import br.puc.moedaestudantil.repository.InstituicaoRepository;
import br.puc.moedaestudantil.repository.ProfessorRepository;
import br.puc.moedaestudantil.repository.ResgateRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;

@SpringBootTest
class TransacaoTest {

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
    private InstituicaoRepository instituicaoRepository;

    @SpyBean
    private ResgateRepository resgateRepository;

    @SpyBean
    private EnvioMoedaRepository envioMoedaRepository;

    @SpyBean
    private NotificacaoEmailService notificacaoEmailService;

    @BeforeEach
    void limparSpies() {
        reset(resgateRepository, envioMoedaRepository, notificacaoEmailService);
    }

    private Aluno aluno(String sufixo, int saldo) {
        Aluno a = new Aluno();
        a.setNome("Aluno " + sufixo);
        a.setLogin("tx-" + sufixo);
        a.setSenha("abc123");
        a.setCpf("cpf-tx-" + sufixo);
        a.setRg("rg");
        a.setEndereco("Rua A");
        a.setEmail("tx" + sufixo + "@x.com");
        a.setCurso("ES");
        a.setInstituicao(instituicaoRepository.findAll().get(0));
        Aluno salvo = alunoService.cadastrar(a);
        salvo.setSaldoMoedas(saldo);
        return alunoRepository.save(salvo);
    }

    private Vantagem vantagem(String sufixo, int custo) {
        EmpresaParceira e = new EmpresaParceira();
        e.setNome("Empresa " + sufixo);
        e.setLogin("tx-emp-" + sufixo);
        e.setSenha("abc123");
        e.setCnpj("cnpj-tx-" + sufixo);
        e.setNomeFantasia("Fantasia");
        e.setEmail("empresa@x.com");
        EmpresaParceira empresa = empresaService.cadastrar(e);
        Vantagem v = new Vantagem();
        v.setDescricao("Desc");
        v.setFoto("x");
        v.setCustoEmMoedas(custo);
        v.setEmpresaParceira(empresa);
        return vantagemService.salvar(v);
    }

    @Test
    void falhaAoGravarResgateDesfazOsDescontoDoSaldoENaoEnviaEmail() {
        Aluno a = aluno("rb1", 100);
        Vantagem v = vantagem("rb1", 30);
        doThrow(new IllegalStateException("falha simulada")).when(resgateRepository).save(any(Resgate.class));

        assertThrows(IllegalStateException.class, () -> resgateService.resgatar(a.getId(), v.getId()));

        assertEquals(100, alunoRepository.findById(a.getId()).orElseThrow().getSaldoMoedas());
        verify(notificacaoEmailService, never()).notificarCupomResgate(any());
        verify(notificacaoEmailService, never()).notificarParceiro(any());
    }

    @Test
    void falhaAoGravarEnvioDesfazOsSaldosDeProfessorEAluno() {
        Aluno a = aluno("rb2", 0);
        Professor p = professorRepository.findAll().get(0);
        int saldoProfessor = p.getSaldoMoedas();
        doThrow(new IllegalStateException("falha simulada")).when(envioMoedaRepository).save(any(EnvioMoeda.class));

        assertThrows(IllegalStateException.class, () -> moedaService.enviar(p.getId(), a.getId(), 10, "x"));

        assertEquals(0, alunoRepository.findById(a.getId()).orElseThrow().getSaldoMoedas());
        assertEquals(saldoProfessor, professorRepository.findById(p.getId()).orElseThrow().getSaldoMoedas());
        verify(notificacaoEmailService, never()).notificarRecebimentoMoeda(any());
    }

    @Test
    void emailsSaemUmaVezQuandoATransacaoConfirma() {
        Aluno a = aluno("ok1", 100);
        Vantagem v = vantagem("ok1", 30);

        resgateService.resgatar(a.getId(), v.getId());

        assertEquals(70, alunoRepository.findById(a.getId()).orElseThrow().getSaldoMoedas());
        verify(notificacaoEmailService, times(1)).notificarCupomResgate(any());
        verify(notificacaoEmailService, times(1)).notificarParceiro(any());
    }

    @Test
    void resgatesSimultaneosNaoGastamOMesmoSaldoDuasVezes() throws Exception {
        Aluno a = aluno("conc", 10);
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

        assertEquals(1, sucessos, "apenas um resgate pode usar o saldo de 10 moedas");
        assertEquals(0, alunoRepository.findById(a.getId()).orElseThrow().getSaldoMoedas());
        assertEquals(1, resgateRepository.findByAluno(a).size());
        assertTrue(alunoRepository.findById(a.getId()).orElseThrow().getSaldoMoedas() >= 0);
    }
}

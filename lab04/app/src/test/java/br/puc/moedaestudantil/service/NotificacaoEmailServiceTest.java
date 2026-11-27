package br.puc.moedaestudantil.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import br.puc.moedaestudantil.model.Aluno;
import br.puc.moedaestudantil.model.EmpresaParceira;
import br.puc.moedaestudantil.model.EnvioMoeda;
import br.puc.moedaestudantil.model.Professor;
import br.puc.moedaestudantil.model.Resgate;
import br.puc.moedaestudantil.model.Vantagem;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

class NotificacaoEmailServiceTest {

    private Resgate resgate(String emailAluno, String emailEmpresa) {
        Aluno aluno = new Aluno();
        aluno.setNome("Ana");
        aluno.setEmail(emailAluno);
        EmpresaParceira empresa = new EmpresaParceira();
        empresa.setNome("Cantina");
        empresa.setEmail(emailEmpresa);
        Vantagem vantagem = new Vantagem();
        vantagem.setDescricao("Desconto 10%");
        vantagem.setEmpresaParceira(empresa);
        Resgate resgate = new Resgate();
        resgate.setAluno(aluno);
        resgate.setVantagem(vantagem);
        resgate.setCodigoCupom("ABC12345");
        return resgate;
    }

    private EnvioMoeda envio(String emailAluno) {
        Aluno aluno = new Aluno();
        aluno.setEmail(emailAluno);
        Professor professor = new Professor();
        professor.setNome("Milena");
        EnvioMoeda envio = new EnvioMoeda();
        envio.setAluno(aluno);
        envio.setProfessor(professor);
        envio.setValorEmMoedas(50);
        envio.setMotivo("Participação");
        return envio;
    }

    private SimpleMailMessage capturar(JavaMailSender sender) {
        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(sender).send(captor.capture());
        return captor.getValue();
    }

    @Test
    void semSmtpApenasSimulaENaoLancaErro() {
        NotificacaoEmailService service = new NotificacaoEmailService(null, "no-reply@x.com");

        assertDoesNotThrow(() -> {
            service.notificarRecebimentoMoeda(envio("ana@x.com"));
            service.notificarCupomResgate(resgate("ana@x.com", "cantina@x.com"));
            service.notificarParceiro(resgate("ana@x.com", "cantina@x.com"));
        });
    }

    @Test
    void cupomVaiParaOAlunoComCodigoNoCorpo() {
        JavaMailSender sender = mock(JavaMailSender.class);
        new NotificacaoEmailService(sender, "no-reply@x.com").notificarCupomResgate(resgate("ana@x.com", "c@x.com"));

        SimpleMailMessage msg = capturar(sender);
        assertEquals("ana@x.com", msg.getTo()[0]);
        assertEquals("no-reply@x.com", msg.getFrom());
        assertEquals("Cupom de resgate - Desconto 10%", msg.getSubject());
        assertTrue(msg.getText().contains("ABC12345"));
    }

    @Test
    void avisoDoParceiroVaiParaOEmailDaEmpresaComOMesmoCodigo() {
        JavaMailSender sender = mock(JavaMailSender.class);
        new NotificacaoEmailService(sender, "no-reply@x.com").notificarParceiro(resgate("ana@x.com", "cantina@x.com"));

        SimpleMailMessage msg = capturar(sender);
        assertEquals("cantina@x.com", msg.getTo()[0]);
        assertTrue(msg.getText().contains("ABC12345"));
        assertTrue(msg.getText().contains("Ana"));
    }

    @Test
    void recebimentoDeMoedaVaiParaOAlunoComMotivo() {
        JavaMailSender sender = mock(JavaMailSender.class);
        new NotificacaoEmailService(sender, "no-reply@x.com").notificarRecebimentoMoeda(envio("ana@x.com"));

        SimpleMailMessage msg = capturar(sender);
        assertEquals("ana@x.com", msg.getTo()[0]);
        assertEquals("Você recebeu 50 moedas!", msg.getSubject());
        assertTrue(msg.getText().contains("Participação"));
        assertTrue(msg.getText().contains("Milena"));
    }

    @Test
    void falhaDoSmtpNaoPropagaExcecao() {
        JavaMailSender sender = mock(JavaMailSender.class);
        doThrow(new MailSendException("smtp fora do ar")).when(sender).send(any(SimpleMailMessage.class));

        assertDoesNotThrow(() -> new NotificacaoEmailService(sender, "no-reply@x.com")
                .notificarCupomResgate(resgate("ana@x.com", "c@x.com")));
    }

    @Test
    void destinatarioSemEmailNaoTentaEnviar() {
        JavaMailSender sender = mock(JavaMailSender.class);
        NotificacaoEmailService service = new NotificacaoEmailService(sender, "no-reply@x.com");

        service.notificarParceiro(resgate("ana@x.com", null));
        service.notificarCupomResgate(resgate(" ", "c@x.com"));

        verify(sender, never()).send(any(SimpleMailMessage.class));
    }
}

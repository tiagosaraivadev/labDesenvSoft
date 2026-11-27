package br.puc.moedaestudantil.service;

import br.puc.moedaestudantil.model.EnvioMoeda;
import br.puc.moedaestudantil.model.Resgate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.lang.Nullable;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Envia as notificações por e-mail do sistema (recebimento de moedas, cupom de resgate e
 * aviso ao parceiro). Com SMTP configurado (variável SPRING_MAIL_HOST, ver README) o e-mail
 * é enviado de verdade; sem SMTP, o e-mail é apenas registrado no log ("simulado"), o que
 * permite rodar o sistema sem nenhuma configuração externa.
 */
@Service
public class NotificacaoEmailService {

    private static final Logger log = LoggerFactory.getLogger(NotificacaoEmailService.class);

    private final JavaMailSender mailSender;
    private final String remetente;

    public NotificacaoEmailService(@Nullable JavaMailSender mailSender,
            @Value("${app.mail.from:no-reply@moedaestudantil.local}") String remetente) {
        this.mailSender = mailSender;
        this.remetente = remetente;
    }

    public void notificarRecebimentoMoeda(EnvioMoeda envio) {
        enviar(envio.getAluno().getEmail(),
                "Você recebeu " + envio.getValorEmMoedas() + " moedas!",
                envio.getProfessor().getNome() + " te reconheceu com " + envio.getValorEmMoedas()
                        + " moedas.\nMotivo: \"" + envio.getMotivo() + "\"");
    }

    public void notificarCupomResgate(Resgate resgate) {
        String descricao = resgate.getVantagem().getDescricao();
        enviar(resgate.getAluno().getEmail(),
                "Cupom de resgate - " + descricao,
                "Apresente o código " + resgate.getCodigoCupom() + " para retirar \"" + descricao + "\".");
    }

    public void notificarParceiro(Resgate resgate) {
        String descricao = resgate.getVantagem().getDescricao();
        enviar(resgate.getVantagem().getEmpresaParceira().getEmail(),
                "Novo resgate - " + descricao,
                "O aluno " + resgate.getAluno().getNome() + " resgatou \"" + descricao + "\" com o código "
                        + resgate.getCodigoCupom() + ". Confira na troca presencial.");
    }

    private void enviar(String para, String assunto, String corpo) {
        if (para == null || para.isBlank()) {
            log.warn("E-mail não enviado (destinatário sem e-mail cadastrado). Assunto: {}", assunto);
            return;
        }
        if (mailSender == null) {
            log.info("[E-MAIL SIMULADO] Para: {} | Assunto: {} | Corpo: {}", para, assunto, corpo);
            return;
        }
        try {
            SimpleMailMessage mensagem = new SimpleMailMessage();
            mensagem.setFrom(remetente);
            mensagem.setTo(para);
            mensagem.setSubject(assunto);
            mensagem.setText(corpo);
            mailSender.send(mensagem);
            log.info("E-mail enviado para {} | Assunto: {}", para, assunto);
        } catch (MailException e) {
            // a operação de negócio já foi confirmada; falha de e-mail não pode desfazê-la
            log.error("Falha ao enviar e-mail para {} | Assunto: {} | Motivo: {}", para, assunto, e.getMessage());
        }
    }
}

package br.puc.moedaestudantil.config;

import br.puc.moedaestudantil.model.Instituicao;
import br.puc.moedaestudantil.model.Professor;
import br.puc.moedaestudantil.repository.InstituicaoRepository;
import br.puc.moedaestudantil.repository.ProfessorRepository;
import br.puc.moedaestudantil.service.CreditoSemestralService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Popula Instituicao e Professor, que o enunciado trata como pré-cadastrados
 * (não há caso de uso de cadastro para eles). Só roda se as tabelas estiverem vazias,
 * para não duplicar dados a cada restart da aplicação.
 *
 * Credenciais de teste (senha em texto puro, antes do hash): milena.adao / 123456,
 * carlos.andrade / 123456.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private final InstituicaoRepository instituicaoRepository;
    private final ProfessorRepository professorRepository;
    private final PasswordEncoder passwordEncoder;
    private final String senhaProfessores;

    public DataSeeder(InstituicaoRepository instituicaoRepository, ProfessorRepository professorRepository,
            PasswordEncoder passwordEncoder, @Value("${app.seed.senha-professores:123456}") String senhaProfessores) {
        // variável de ambiente vazia (ex.: não preenchida no painel) cai no padrão de teste
        this.senhaProfessores = senhaProfessores == null || senhaProfessores.isBlank() ? "123456" : senhaProfessores;
        this.instituicaoRepository = instituicaoRepository;
        this.professorRepository = professorRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (instituicaoRepository.count() > 0) {
            return;
        }

        Instituicao pucMinas = new Instituicao();
        pucMinas.setNome("PUC Minas");
        pucMinas.setEndereco("Av. Dom José Gaspar, 500 - Belo Horizonte/MG");
        instituicaoRepository.save(pucMinas);

        Instituicao ufmg = new Instituicao();
        ufmg.setNome("UFMG");
        ufmg.setEndereco("Av. Antônio Carlos, 6627 - Belo Horizonte/MG");
        instituicaoRepository.save(ufmg);

        Professor milena = new Professor();
        milena.setNome("Milena Menezes Adão");
        milena.setLogin("milena.adao");
        milena.setSenha(passwordEncoder.encode(senhaProfessores));
        milena.setCpf("11111111111");
        milena.setDepartamento("Engenharia de Software");
        milena.setSaldoMoedas(1000);
        milena.setSemestreUltimoCredito(CreditoSemestralService.semestreAtual());
        milena.setInstituicao(pucMinas);
        professorRepository.save(milena);

        Professor carlos = new Professor();
        carlos.setNome("Carlos Andrade");
        carlos.setLogin("carlos.andrade");
        carlos.setSenha(passwordEncoder.encode(senhaProfessores));
        carlos.setCpf("22222222222");
        carlos.setDepartamento("Ciência da Computação");
        carlos.setSaldoMoedas(1000);
        carlos.setSemestreUltimoCredito(CreditoSemestralService.semestreAtual());
        carlos.setInstituicao(ufmg);
        professorRepository.save(carlos);
    }
}

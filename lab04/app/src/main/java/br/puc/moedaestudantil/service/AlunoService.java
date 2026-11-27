package br.puc.moedaestudantil.service;

import br.puc.moedaestudantil.model.Aluno;
import br.puc.moedaestudantil.model.OperacaoNaoPermitidaException;
import br.puc.moedaestudantil.model.Transacao;
import br.puc.moedaestudantil.repository.AlunoRepository;
import br.puc.moedaestudantil.repository.EnvioMoedaRepository;
import br.puc.moedaestudantil.repository.ResgateRepository;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AlunoService {

    private final AlunoRepository alunoRepository;
    private final EnvioMoedaRepository envioMoedaRepository;
    private final ResgateRepository resgateRepository;
    private final PasswordEncoder passwordEncoder;
    private final UnicidadeCadastroService unicidadeCadastroService;

    public AlunoService(AlunoRepository alunoRepository, EnvioMoedaRepository envioMoedaRepository,
            ResgateRepository resgateRepository, PasswordEncoder passwordEncoder,
            UnicidadeCadastroService unicidadeCadastroService) {
        this.alunoRepository = alunoRepository;
        this.envioMoedaRepository = envioMoedaRepository;
        this.resgateRepository = resgateRepository;
        this.passwordEncoder = passwordEncoder;
        this.unicidadeCadastroService = unicidadeCadastroService;
    }

    /**
     * Implementação real de Aluno.consultarExtrato() — fica aqui (e não na entidade)
     * porque precisa consultar o banco. Junta recebimentos de moeda e resgates,
     * ordenados do mais recente para o mais antigo.
     */
    public List<Transacao> consultarExtrato(Aluno aluno) {
        List<Transacao> extrato = new ArrayList<>();
        extrato.addAll(envioMoedaRepository.findByAluno(aluno));
        extrato.addAll(resgateRepository.findByAluno(aluno));
        extrato.sort(Comparator.comparing(Transacao::getData).reversed());
        return extrato;
    }

    public List<Aluno> listarTodos() {
        return alunoRepository.findAll();
    }

    public Aluno buscarPorId(Long id) {
        return alunoRepository.findById(id).orElse(null);
    }

    public Aluno cadastrar(Aluno aluno) {
        CamposObrigatorios.validarAluno(aluno, true);
        unicidadeCadastroService.validarAluno(aluno, null);
        aluno.setId(null);
        // Saldo nunca vem do formulário de cadastro — só muda via enviarMoedas()/
        // resgatarVantagem(), para não dar brecha de um aluno se auto-creditar moedas.
        aluno.setSaldoMoedas(0);
        aluno.setSenha(passwordEncoder.encode(aluno.getSenha()));
        return alunoRepository.save(aluno);
    }

    public Aluno atualizar(Long id, Aluno dadosForm) {
        Aluno existente = alunoRepository.findById(id).orElseThrow();
        CamposObrigatorios.validarAluno(dadosForm, false);
        unicidadeCadastroService.validarAluno(dadosForm, id);
        existente.setNome(dadosForm.getNome());
        existente.setLogin(dadosForm.getLogin());
        existente.setCpf(dadosForm.getCpf());
        existente.setRg(dadosForm.getRg());
        existente.setEndereco(dadosForm.getEndereco());
        existente.setEmail(dadosForm.getEmail());
        existente.setCurso(dadosForm.getCurso());
        // saldoMoedas é propositalmente preservado — não vem do formulário de edição.
        existente.setInstituicao(dadosForm.getInstituicao());
        if (dadosForm.getSenha() != null && !dadosForm.getSenha().isBlank()) {
            existente.setSenha(passwordEncoder.encode(dadosForm.getSenha()));
        }
        return alunoRepository.save(existente);
    }

    public void excluir(Long id) {
        Aluno aluno = alunoRepository.findById(id).orElseThrow();
        if (envioMoedaRepository.existsByAluno(aluno) || resgateRepository.existsByAluno(aluno)) {
            throw new OperacaoNaoPermitidaException(
                    "Não é possível excluir o cadastro: há moedas recebidas ou vantagens resgatadas no extrato.");
        }
        alunoRepository.deleteById(id);
    }
}

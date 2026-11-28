package br.puc.moedaestudantil.service;

import br.puc.moedaestudantil.model.Aluno;
import br.puc.moedaestudantil.model.CadastroInvalidoException;
import br.puc.moedaestudantil.model.EmpresaParceira;
import br.puc.moedaestudantil.model.TipoUsuario;
import br.puc.moedaestudantil.repository.AlunoRepository;
import br.puc.moedaestudantil.repository.EmpresaParceiraRepository;
import java.util.Optional;
import java.util.function.Supplier;
import org.springframework.stereotype.Service;

/**
 * Garante que login, CPF, e-mail e CNPJ não se repitam. O login é único entre os três
 * tipos de usuário (aluno, professor, empresa), já que a autenticação procura o mesmo
 * login nas três tabelas. Em edição, o próprio registro (tipo + id) é ignorado.
 */
@Service
public class UnicidadeCadastroService {

    private final AlunoRepository alunoRepository;
    private final EmpresaParceiraRepository empresaParceiraRepository;
    private final LocalizadorDeUsuarios localizador;

    public UnicidadeCadastroService(AlunoRepository alunoRepository,
            EmpresaParceiraRepository empresaParceiraRepository, LocalizadorDeUsuarios localizador) {
        this.alunoRepository = alunoRepository;
        this.empresaParceiraRepository = empresaParceiraRepository;
        this.localizador = localizador;
    }

    public void validarAluno(Aluno aluno, Long idAtual) {
        validarLogin(aluno.getLogin(), TipoUsuario.ALUNO, idAtual);
        preenchido(aluno.getCpf(), () -> alunoRepository.findByCpf(aluno.getCpf())).filter(a -> !a.getId().equals(idAtual)).ifPresent(a -> {
            throw new CadastroInvalidoException("Já existe um aluno cadastrado com este CPF.");
        });
        preenchido(aluno.getEmail(), () -> alunoRepository.findByEmail(aluno.getEmail())).filter(a -> !a.getId().equals(idAtual)).ifPresent(a -> {
            throw new CadastroInvalidoException("Já existe um aluno cadastrado com este e-mail.");
        });
    }

    public void validarEmpresa(EmpresaParceira empresa, Long idAtual) {
        validarLogin(empresa.getLogin(), TipoUsuario.EMPRESA, idAtual);
        preenchido(empresa.getCnpj(), () -> empresaParceiraRepository.findByCnpj(empresa.getCnpj()))
                .filter(e -> !e.getId().equals(idAtual)).ifPresent(e -> {
                    throw new CadastroInvalidoException("Já existe uma empresa parceira cadastrada com este CNPJ.");
                });
    }

    // Valor vazio não é duplicata (a obrigatoriedade dos campos é validada em outro ponto).
    private <T> Optional<T> preenchido(String valor, Supplier<Optional<T>> busca) {
        return valor == null || valor.isBlank() ? Optional.empty() : busca.get();
    }

    // Em edição, o próprio registro (mesmo tipo e mesmo id) não conta como repetido.
    private void validarLogin(String login, TipoUsuario tipoAtual, Long idAtual) {
        if (login == null || login.isBlank()) {
            return;
        }
        boolean emUso = localizador.porLogin(login)
                .anyMatch(u -> u.getTipo() != tipoAtual || !u.getId().equals(idAtual));
        if (emUso) {
            throw new CadastroInvalidoException("Este login já está em uso. Escolha outro.");
        }
    }
}

package br.puc.moedaestudantil.service;

import br.puc.moedaestudantil.model.Usuario;
import br.puc.moedaestudantil.repository.AlunoRepository;
import br.puc.moedaestudantil.repository.EmpresaParceiraRepository;
import br.puc.moedaestudantil.repository.ProfessorRepository;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

/**
 * Procura um login em todos os tipos de usuário. É o único ponto que conhece as três
 * tabelas: um tipo novo de usuário entra só aqui.
 */
@Component
public class LocalizadorDeUsuarios {

    private final List<Function<String, Optional<? extends Usuario>>> buscas;

    public LocalizadorDeUsuarios(AlunoRepository alunoRepository, ProfessorRepository professorRepository,
            EmpresaParceiraRepository empresaParceiraRepository) {
        this.buscas = List.of(
                alunoRepository::findByLogin,
                professorRepository::findByLogin,
                empresaParceiraRepository::findByLogin);
    }

    /** Usuários com este login, na ordem aluno, professor e empresa. Só consulta o que for usado. */
    public Stream<Usuario> porLogin(String login) {
        return buscas.stream().flatMap(busca -> busca.apply(login).stream());
    }
}

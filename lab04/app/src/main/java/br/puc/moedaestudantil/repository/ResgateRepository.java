package br.puc.moedaestudantil.repository;

import br.puc.moedaestudantil.model.Aluno;
import br.puc.moedaestudantil.model.EmpresaParceira;
import br.puc.moedaestudantil.model.Resgate;
import br.puc.moedaestudantil.model.Vantagem;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ResgateRepository extends JpaRepository<Resgate, Long> {

    List<Resgate> findByAluno(Aluno aluno);

    boolean existsByAluno(Aluno aluno);

    List<Resgate> findByVantagemEmpresaParceiraOrderByDataDescIdDesc(EmpresaParceira empresaParceira);

    boolean existsByVantagem(Vantagem vantagem);

    boolean existsByVantagemEmpresaParceira(EmpresaParceira empresaParceira);
}

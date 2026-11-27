package br.puc.moedaestudantil.service;

import br.puc.moedaestudantil.model.CadastroInvalidoException;
import br.puc.moedaestudantil.model.OperacaoNaoPermitidaException;
import br.puc.moedaestudantil.model.Vantagem;
import br.puc.moedaestudantil.repository.ResgateRepository;
import br.puc.moedaestudantil.repository.VantagemRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class VantagemService {

    private final VantagemRepository vantagemRepository;
    private final ResgateRepository resgateRepository;

    public VantagemService(VantagemRepository vantagemRepository, ResgateRepository resgateRepository) {
        this.vantagemRepository = vantagemRepository;
        this.resgateRepository = resgateRepository;
    }

    public List<Vantagem> listarTodas() {
        return vantagemRepository.findAll();
    }

    public Vantagem buscarPorId(Long id) {
        return vantagemRepository.findById(id).orElse(null);
    }

    public Vantagem salvar(Vantagem vantagem) {
        CamposObrigatorios.validarVantagem(vantagem);
        if (vantagem.getCustoEmMoedas() <= 0) {
            throw new CadastroInvalidoException("O custo da vantagem deve ser maior que zero.");
        }
        return vantagemRepository.save(vantagem);
    }

    public void excluir(Long id) {
        Vantagem vantagem = vantagemRepository.findById(id).orElseThrow();
        if (resgateRepository.existsByVantagem(vantagem)) {
            throw new OperacaoNaoPermitidaException(
                    "Não é possível excluir: esta vantagem já foi resgatada por algum aluno.");
        }
        vantagemRepository.deleteById(id);
    }
}

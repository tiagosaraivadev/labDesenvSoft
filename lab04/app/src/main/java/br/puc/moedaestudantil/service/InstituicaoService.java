package br.puc.moedaestudantil.service;

import br.puc.moedaestudantil.model.Instituicao;
import br.puc.moedaestudantil.repository.InstituicaoRepository;
import java.util.List;
import org.springframework.stereotype.Service;

/** Consulta das instituições de ensino pré-cadastradas. */
@Service
public class InstituicaoService {

    private final InstituicaoRepository instituicaoRepository;

    public InstituicaoService(InstituicaoRepository instituicaoRepository) {
        this.instituicaoRepository = instituicaoRepository;
    }

    public List<Instituicao> listarTodas() {
        return instituicaoRepository.findAll();
    }

    public Instituicao buscarPorId(Long id) {
        return instituicaoRepository.findById(id).orElse(null);
    }
}

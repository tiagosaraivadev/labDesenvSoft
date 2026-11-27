package br.puc.moedaestudantil.service;

import br.puc.moedaestudantil.model.EmpresaParceira;
import br.puc.moedaestudantil.model.RecursoNaoEncontradoException;
import br.puc.moedaestudantil.model.Resgate;
import br.puc.moedaestudantil.repository.EmpresaParceiraRepository;
import br.puc.moedaestudantil.repository.ResgateRepository;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;

/**
 * Consulta dos resgates feitos nas vantagens de uma empresa parceira — é com essa lista (e o
 * código do cupom) que a empresa confere a troca presencial.
 */
@Service
public class ConsultaResgatesService {

    private final ResgateRepository resgateRepository;
    private final EmpresaParceiraRepository empresaParceiraRepository;

    public ConsultaResgatesService(ResgateRepository resgateRepository,
            EmpresaParceiraRepository empresaParceiraRepository) {
        this.resgateRepository = resgateRepository;
        this.empresaParceiraRepository = empresaParceiraRepository;
    }

    /** Resgates da empresa, do mais recente ao mais antigo; {@code codigo} (opcional) filtra por trecho do cupom. */
    public List<Resgate> listarDaEmpresa(Long empresaId, String codigo) {
        EmpresaParceira empresa = empresaParceiraRepository.findById(empresaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Empresa parceira não encontrada."));
        List<Resgate> resgates = resgateRepository.findByVantagemEmpresaParceiraOrderByDataDescIdDesc(empresa);
        if (codigo == null || codigo.isBlank()) {
            return resgates;
        }
        String busca = codigo.trim().toUpperCase(Locale.ROOT);
        return resgates.stream().filter(r -> r.getCodigoCupom().toUpperCase(Locale.ROOT).contains(busca)).toList();
    }
}

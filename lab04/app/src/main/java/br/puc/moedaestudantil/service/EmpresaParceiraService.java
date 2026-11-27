package br.puc.moedaestudantil.service;

import br.puc.moedaestudantil.model.OperacaoNaoPermitidaException;
import br.puc.moedaestudantil.model.EmpresaParceira;
import br.puc.moedaestudantil.repository.EmpresaParceiraRepository;
import br.puc.moedaestudantil.repository.ResgateRepository;
import br.puc.moedaestudantil.repository.VantagemRepository;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

@Service
public class EmpresaParceiraService {

    private final EmpresaParceiraRepository empresaParceiraRepository;
    private final PasswordEncoder passwordEncoder;
    private final UnicidadeCadastroService unicidadeCadastroService;
    private final VantagemRepository vantagemRepository;
    private final ResgateRepository resgateRepository;

    public EmpresaParceiraService(EmpresaParceiraRepository empresaParceiraRepository, PasswordEncoder passwordEncoder,
            UnicidadeCadastroService unicidadeCadastroService, VantagemRepository vantagemRepository,
            ResgateRepository resgateRepository) {
        this.vantagemRepository = vantagemRepository;
        this.resgateRepository = resgateRepository;
        this.empresaParceiraRepository = empresaParceiraRepository;
        this.passwordEncoder = passwordEncoder;
        this.unicidadeCadastroService = unicidadeCadastroService;
    }

    public List<EmpresaParceira> listarTodas() {
        return empresaParceiraRepository.findAll();
    }

    public EmpresaParceira buscarPorId(Long id) {
        return empresaParceiraRepository.findById(id).orElse(null);
    }

    public EmpresaParceira cadastrar(EmpresaParceira empresaParceira) {
        CamposObrigatorios.validarEmpresa(empresaParceira, true);
        unicidadeCadastroService.validarEmpresa(empresaParceira, null);
        empresaParceira.setId(null);
        empresaParceira.setSenha(passwordEncoder.encode(empresaParceira.getSenha()));
        return empresaParceiraRepository.save(empresaParceira);
    }

    public EmpresaParceira atualizar(Long id, EmpresaParceira dadosForm) {
        EmpresaParceira existente = empresaParceiraRepository.findById(id).orElseThrow();
        CamposObrigatorios.validarEmpresa(dadosForm, false);
        unicidadeCadastroService.validarEmpresa(dadosForm, id);
        existente.setNome(dadosForm.getNome());
        existente.setLogin(dadosForm.getLogin());
        existente.setCnpj(dadosForm.getCnpj());
        existente.setNomeFantasia(dadosForm.getNomeFantasia());
        if (dadosForm.getSenha() != null && !dadosForm.getSenha().isBlank()) {
            existente.setSenha(passwordEncoder.encode(dadosForm.getSenha()));
        }
        return empresaParceiraRepository.save(existente);
    }

    /** Exclui a empresa e suas vantagens, desde que nenhuma delas tenha sido resgatada. */
    @Transactional
    public void excluir(Long id) {
        EmpresaParceira empresa = empresaParceiraRepository.findById(id).orElseThrow();
        if (resgateRepository.existsByVantagemEmpresaParceira(empresa)) {
            throw new OperacaoNaoPermitidaException(
                    "Não é possível excluir o cadastro: há vantagens da empresa já resgatadas por alunos.");
        }
        vantagemRepository.deleteAll(vantagemRepository.findByEmpresaParceira(empresa));
        empresaParceiraRepository.deleteById(id);
    }
}

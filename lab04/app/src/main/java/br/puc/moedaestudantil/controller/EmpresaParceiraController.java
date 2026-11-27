package br.puc.moedaestudantil.controller;

import br.puc.moedaestudantil.auth.Sessao;
import br.puc.moedaestudantil.model.CadastroInvalidoException;
import br.puc.moedaestudantil.model.EmpresaParceira;
import br.puc.moedaestudantil.model.OperacaoNaoPermitidaException;
import br.puc.moedaestudantil.service.EmpresaParceiraService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Regras de acesso: o cadastro é público; qualquer usuário logado consulta a lista de
 * empresas parceiras, mas só a própria empresa edita ou exclui o seu cadastro.
 */
@Controller
@RequestMapping("/empresas-parceiras")
public class EmpresaParceiraController {

    private final EmpresaParceiraService empresaParceiraService;

    public EmpresaParceiraController(EmpresaParceiraService empresaParceiraService) {
        this.empresaParceiraService = empresaParceiraService;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("empresas", empresaParceiraService.listarTodas());
        return "empresas/list";
    }

    // Rota pública: é o próprio fluxo de cadastro/entrada no sistema.
    @GetMapping("/novo")
    public String novoFormulario(Model model) {
        model.addAttribute("empresa", new EmpresaParceira());
        return "empresas/form";
    }

    // Rota pública: cria uma empresa parceira nova.
    @PostMapping
    public String cadastrar(@ModelAttribute EmpresaParceira empresa, Model model) {
        try {
            empresaParceiraService.cadastrar(empresa);
        } catch (CadastroInvalidoException e) {
            return formularioComErro(empresa, e, model);
        }
        return "redirect:/login";
    }

    @GetMapping("/{id}/editar")
    public String editarFormulario(@PathVariable Long id, HttpServletRequest request, Model model) {
        if (!donaDoCadastro(request, id)) {
            return "redirect:/empresas-parceiras";
        }
        model.addAttribute("empresa", empresaParceiraService.buscarPorId(id));
        return "empresas/form";
    }

    @PostMapping("/{id}/editar")
    public String atualizar(@PathVariable Long id, @ModelAttribute EmpresaParceira empresa,
            HttpServletRequest request, Model model) {
        if (!donaDoCadastro(request, id)) {
            return "redirect:/empresas-parceiras";
        }
        try {
            empresaParceiraService.atualizar(id, empresa);
        } catch (CadastroInvalidoException e) {
            empresa.setId(id);
            return formularioComErro(empresa, e, model);
        }
        return "redirect:/empresas-parceiras";
    }

    @PostMapping("/{id}/excluir")
    public String excluir(@PathVariable Long id, HttpServletRequest request, Model model) {
        if (!donaDoCadastro(request, id)) {
            return "redirect:/empresas-parceiras";
        }
        try {
            empresaParceiraService.excluir(id);
        } catch (OperacaoNaoPermitidaException e) {
            model.addAttribute("erro", e.getMessage());
            return listar(model);
        }
        // a conta deixou de existir: encerra a sessão
        Sessao.deslogar(request.getSession(false));
        return "redirect:/login";
    }

    private boolean donaDoCadastro(HttpServletRequest request, Long id) {
        return Sessao.ehDono(request.getSession(false), Sessao.TIPO_EMPRESA, id);
    }

    private String formularioComErro(EmpresaParceira empresa, CadastroInvalidoException e, Model model) {
        model.addAttribute("empresa", empresa);
        model.addAttribute("erro", e.getMessage());
        return "empresas/form";
    }
}

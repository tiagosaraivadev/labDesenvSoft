package br.puc.moedaestudantil.controller;

import br.puc.moedaestudantil.auth.Sessao;
import br.puc.moedaestudantil.service.ConsultaResgatesService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Resgates feitos nas vantagens da empresa parceira logada (conferência da troca presencial). */
@Controller
@RequestMapping("/resgates")
public class ResgateController {

    private final ConsultaResgatesService consultaResgatesService;

    public ResgateController(ConsultaResgatesService consultaResgatesService) {
        this.consultaResgatesService = consultaResgatesService;
    }

    @GetMapping
    public String listar(HttpServletRequest request, @RequestParam(required = false) String codigo, Model model) {
        var session = request.getSession(false);
        if (!Sessao.TIPO_EMPRESA.equals(Sessao.getTipo(session))) {
            return "redirect:/vantagens";
        }
        model.addAttribute("resgates", consultaResgatesService.listarDaEmpresa(Sessao.getId(session), codigo));
        model.addAttribute("codigo", codigo);
        return "resgates/list";
    }
}

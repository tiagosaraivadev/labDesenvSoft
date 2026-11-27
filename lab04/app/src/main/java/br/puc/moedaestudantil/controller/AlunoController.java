package br.puc.moedaestudantil.controller;

import br.puc.moedaestudantil.auth.Sessao;
import br.puc.moedaestudantil.model.Aluno;
import br.puc.moedaestudantil.model.CadastroInvalidoException;
import br.puc.moedaestudantil.model.OperacaoNaoPermitidaException;
import br.puc.moedaestudantil.repository.InstituicaoRepository;
import br.puc.moedaestudantil.service.AlunoService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Regras de acesso: o cadastro é público; cada aluno só enxerga e altera o próprio
 * cadastro; o professor apenas consulta a lista de alunos (para enviar moedas); a empresa
 * parceira não acessa dados de alunos.
 */
@Controller
@RequestMapping("/alunos")
public class AlunoController {

    private final AlunoService alunoService;
    private final InstituicaoRepository instituicaoRepository;

    public AlunoController(AlunoService alunoService, InstituicaoRepository instituicaoRepository) {
        this.alunoService = alunoService;
        this.instituicaoRepository = instituicaoRepository;
    }

    @GetMapping
    public String listar(HttpServletRequest request, Model model) {
        var session = request.getSession(false);
        String tipo = Sessao.getTipo(session);
        if (Sessao.TIPO_ALUNO.equals(tipo)) {
            Aluno proprio = alunoService.buscarPorId(Sessao.getId(session));
            model.addAttribute("alunos", proprio == null ? List.of() : List.of(proprio));
        } else if (Sessao.TIPO_PROFESSOR.equals(tipo)) {
            model.addAttribute("alunos", alunoService.listarTodos());
        } else {
            return "redirect:/vantagens";
        }
        return "alunos/list";
    }

    // Rota pública: é o próprio fluxo de cadastro/entrada no sistema.
    @GetMapping("/novo")
    public String novoFormulario(Model model) {
        model.addAttribute("aluno", new Aluno());
        model.addAttribute("instituicoes", instituicaoRepository.findAll());
        return "alunos/form";
    }

    // Rota pública: cria um aluno novo (id sempre ignorado/zerado no service).
    @PostMapping
    public String cadastrar(@ModelAttribute Aluno aluno, @RequestParam(required = false) Long instituicaoId,
            Model model) {
        if (instituicaoId != null) {
            aluno.setInstituicao(instituicaoRepository.findById(instituicaoId).orElse(null));
        }
        try {
            alunoService.cadastrar(aluno);
        } catch (CadastroInvalidoException e) {
            return formularioComErro(aluno, e, model);
        }
        return "redirect:/login";
    }

    @GetMapping("/{id}/editar")
    public String editarFormulario(@PathVariable Long id, HttpServletRequest request, Model model) {
        if (!donoDoCadastro(request, id)) {
            return "redirect:/alunos";
        }
        model.addAttribute("aluno", alunoService.buscarPorId(id));
        model.addAttribute("instituicoes", instituicaoRepository.findAll());
        return "alunos/form";
    }

    @PostMapping("/{id}/editar")
    public String atualizar(@PathVariable Long id, @ModelAttribute Aluno aluno,
            @RequestParam(required = false) Long instituicaoId, HttpServletRequest request, Model model) {
        if (!donoDoCadastro(request, id)) {
            return "redirect:/alunos";
        }
        if (instituicaoId != null) {
            aluno.setInstituicao(instituicaoRepository.findById(instituicaoId).orElse(null));
        }
        try {
            alunoService.atualizar(id, aluno);
        } catch (CadastroInvalidoException e) {
            aluno.setId(id);
            return formularioComErro(aluno, e, model);
        }
        return "redirect:/alunos";
    }

    @PostMapping("/{id}/excluir")
    public String excluir(@PathVariable Long id, HttpServletRequest request, Model model) {
        if (!donoDoCadastro(request, id)) {
            return "redirect:/alunos";
        }
        try {
            alunoService.excluir(id);
        } catch (OperacaoNaoPermitidaException e) {
            model.addAttribute("erro", e.getMessage());
            return listar(request, model);
        }
        // a conta deixou de existir: encerra a sessão
        Sessao.deslogar(request.getSession(false));
        return "redirect:/login";
    }

    private boolean donoDoCadastro(HttpServletRequest request, Long id) {
        return Sessao.ehDono(request.getSession(false), Sessao.TIPO_ALUNO, id);
    }

    private String formularioComErro(Aluno aluno, CadastroInvalidoException e, Model model) {
        model.addAttribute("aluno", aluno);
        model.addAttribute("instituicoes", instituicaoRepository.findAll());
        model.addAttribute("erro", e.getMessage());
        return "alunos/form";
    }
}

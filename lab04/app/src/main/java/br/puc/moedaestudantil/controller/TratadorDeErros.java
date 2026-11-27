package br.puc.moedaestudantil.controller;

import br.puc.moedaestudantil.model.RecursoNaoEncontradoException;
import java.util.NoSuchElementException;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.ModelAndView;

/**
 * Converte falhas de entrada (id inexistente, parâmetro ausente ou com tipo inválido) em uma
 * página de erro amigável, em vez de um erro 500 genérico.
 */
@ControllerAdvice
public class TratadorDeErros {

    @ExceptionHandler({RecursoNaoEncontradoException.class, NoSuchElementException.class})
    public ModelAndView naoEncontrado(RuntimeException e) {
        String mensagem = e instanceof RecursoNaoEncontradoException ? e.getMessage()
                : "O registro solicitado não foi encontrado.";
        return pagina(HttpStatus.NOT_FOUND, mensagem);
    }

    @ExceptionHandler({MethodArgumentTypeMismatchException.class, MissingServletRequestParameterException.class})
    public ModelAndView requisicaoInvalida(Exception e) {
        return pagina(HttpStatus.BAD_REQUEST, "Requisição inválida: verifique os dados informados.");
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ModelAndView conflitoDeConcorrencia(ObjectOptimisticLockingFailureException e) {
        return pagina(HttpStatus.CONFLICT,
                "O saldo foi alterado por outra operação ao mesmo tempo. Tente novamente.");
    }

    private ModelAndView pagina(HttpStatus status, String mensagem) {
        ModelAndView mv = new ModelAndView("erro");
        mv.setStatus(status);
        mv.addObject("mensagem", mensagem);
        return mv;
    }
}

package br.puc.moedaestudantil.model;

/** O registro referenciado (por id) não existe — ex.: vantagem ou aluno já excluído. */
public class RecursoNaoEncontradoException extends RuntimeException {

    public RecursoNaoEncontradoException(String message) {
        super(message);
    }
}

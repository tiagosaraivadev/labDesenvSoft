package br.puc.moedaestudantil.model;

/** Operação recusada por regra de negócio (ex.: excluir um registro que já tem histórico). */
public class OperacaoNaoPermitidaException extends RuntimeException {

    public OperacaoNaoPermitidaException(String message) {
        super(message);
    }
}

package br.puc.moedaestudantil.service;

import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Executa uma ação (ex.: enviar e-mail) somente depois que a transação atual for confirmada,
 * para não notificar sobre algo que foi desfeito por rollback. Sem transação ativa, executa
 * imediatamente.
 */
final class AposCommit {

    private AposCommit() {
    }

    static void executar(Runnable acao) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            acao.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                acao.run();
            }
        });
    }
}

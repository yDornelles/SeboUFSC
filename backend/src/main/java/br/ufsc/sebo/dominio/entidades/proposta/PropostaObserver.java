package br.ufsc.sebo.dominio.entidades.proposta;

// Observer: equivale a Observer.update() do diagrama (ServicoChat, ServicoNotificacao, ServicoEmail).
public interface PropostaObserver {
    void onPropostaAtualizada(Proposta proposta);
}

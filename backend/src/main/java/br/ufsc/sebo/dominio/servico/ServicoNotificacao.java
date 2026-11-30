package br.ufsc.sebo.dominio.servico;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import br.ufsc.sebo.dominio.entidades.Notificacao;
import br.ufsc.sebo.dominio.entidades.Usuario;
import br.ufsc.sebo.dominio.entidades.item.Item;
import br.ufsc.sebo.dominio.entidades.proposta.Proposta;
import br.ufsc.sebo.dominio.entidades.proposta.PropostaObserver;
import br.ufsc.sebo.dominio.entidades.proposta.StatusProposta;

@Service
public class ServicoNotificacao implements PropostaObserver {

    private final List<Notificacao> notificacoes = new ArrayList<>();
    private final ServicoEmail servicoEmail;

    public ServicoNotificacao(ServicoEmail servicoEmail) {
        this.servicoEmail = servicoEmail;
    }

    public void criarNotificacao(Usuario destinatario, String mensagem) {
        criarNotificacao(destinatario, mensagem, null, null);
    }

    public void criarNotificacao(Usuario destinatario, String mensagem, Proposta proposta) {
        criarNotificacao(destinatario, mensagem, proposta, null);
    }

    public void criarNotificacao(Usuario destinatario, String mensagem, Proposta proposta, Usuario remetente) {
        Notificacao notificacao = new Notificacao(destinatario, mensagem, proposta, remetente);
        destinatario.adicionarNotificacao(notificacao);
        notificacoes.add(notificacao);
        servicoEmail.enviarEmail(destinatario.getEmail(), "Sebo UFSC - Nova notificação", mensagem);
    }

    public List<Notificacao> listarNotificacoes(String usuarioId) {
        return notificacoes.stream()
            .filter(n -> n.getDestinatario() != null && n.getDestinatario().getId().equals(usuarioId))
            .sorted(Comparator.comparing(Notificacao::getIdNotificacao).reversed())
            .collect(Collectors.toList());
    }

    public void marcarComoLida(Integer notificacaoId) {
        Notificacao notificacao = notificacoes.stream()
            .filter(n -> n.getIdNotificacao().equals(notificacaoId))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Notificação não encontrada."));
        notificacao.marcarComoLida();
    }

    public void marcarTodasComoLidas(String usuarioId) {
        notificacoes.stream()
            .filter(n -> n.getDestinatario() != null && n.getDestinatario().getId().equals(usuarioId))
            .forEach(Notificacao::marcarComoLida);
    }

    @Override
    public void onPropostaAtualizada(Proposta proposta) {
        StatusProposta status = proposta.getStatus();
        if (status != StatusProposta.CONFIRMADA && status != StatusProposta.CANCELADA) {
            return;
        }

        for (Usuario participante : proposta.getParticipantes()) {
            String mensagem = proposta.ehVenda()
                ? mensagemDeVenda(proposta, participante, status)
                : mensagemDeTroca(status);

            // O remetente é o outro participante da proposta (o comprador, na notificação do vendedor)
            Usuario remetente = proposta.getParticipantes().stream()
                .filter(u -> !u.getId().equals(participante.getId()))
                .findFirst()
                .orElse(null);

            criarNotificacao(participante, mensagem, proposta, remetente);
        }
    }

    private String mensagemDeTroca(StatusProposta status) {
        return status == StatusProposta.CONFIRMADA
            ? "Todos os participantes aceitaram! A proposta de troca foi confirmada."
            : "A proposta de troca foi cancelada ou recusada.";
    }

    // Venda: o vendedor é o dono do único item da proposta; o comprador é o outro participante
    private String mensagemDeVenda(Proposta proposta, Usuario destinatario, StatusProposta status) {
        Item item = proposta.getItens().get(0);
        boolean destinatarioEhVendedor = destinatario.getId().equals(item.getUsuarioId());
        String comprador = proposta.getParticipantes().stream()
            .filter(u -> !u.getId().equals(item.getUsuarioId()))
            .map(Usuario::getNomeUsuario)
            .findFirst()
            .orElse("um usuário");

        if (status == StatusProposta.CONFIRMADA) {
            return destinatarioEhVendedor
                ? "@" + comprador + " solicitou a compra do seu item \"" + item.getTitulo()
                    + "\". O item foi reservado e o chat exclusivo já está liberado para combinarem pagamento e entrega."
                : "Sua solicitação de compra de \"" + item.getTitulo()
                    + "\" foi registrada e o item está reservado para você. O chat com o vendedor já está liberado para combinarem pagamento e entrega.";
        }
        return "A compra de \"" + item.getTitulo() + "\" foi cancelada e o item voltou a ficar disponível.";
    }
}

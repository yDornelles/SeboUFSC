package br.ufsc.sebo.dominio.servico;

import java.util.List;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.ufsc.sebo.dominio.entidades.Chat;
import br.ufsc.sebo.dominio.entidades.Mensagem;
import br.ufsc.sebo.dominio.entidades.Usuario;
import br.ufsc.sebo.dominio.entidades.item.Item;
import br.ufsc.sebo.dominio.entidades.item.StatusItem;
import br.ufsc.sebo.dominio.entidades.proposta.CanceladaState;
import br.ufsc.sebo.dominio.entidades.proposta.Proposta;
import br.ufsc.sebo.dominio.entidades.proposta.PropostaObserver;
import br.ufsc.sebo.dominio.entidades.proposta.StatusProposta;
import br.ufsc.sebo.servicotecnico.persistencia.RepositorioChat;

/**
 * Observer de Proposta: cria (libera) o chat quando a proposta é confirmada
 * e o encerra quando ela é cancelada.
 */
@Service
@Transactional(noRollbackFor = IllegalArgumentException.class)
public class ServicoChat implements PropostaObserver {

    private final RepositorioChat repositorio;
    // ObjectProvider evita dependência circular: o ServicoProposta recebe este serviço como observer
    private final ObjectProvider<ServicoProposta> servicoProposta;

    public ServicoChat(RepositorioChat repositorio, ObjectProvider<ServicoProposta> servicoProposta) {
        this.repositorio = repositorio;
        this.servicoProposta = servicoProposta;
    }

    public void enviarMensagem(Integer chatId, Usuario u, String msg) {
        buscarPorId(chatId).enviarMensagem(u, msg);
    }

    public List<Mensagem> carregarHistorico(Integer chatId) {
        return buscarPorId(chatId).carregarHistorico();
    }

    public Chat buscarPorId(Integer id) {
        return repositorio.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Chat não encontrado."));
    }

    // Extra: usado pela aba "Chat" para listar as conversas de um usuário (mais recentes primeiro)
    public List<Chat> listarPorUsuario(String usuarioId) {
        return repositorio.listarDoUsuario(usuarioId);
    }

    public Proposta buscarPropostaDoChat(Integer chatId) {
        return buscarPorId(chatId).getProposta();
    }

    /**
     * Finaliza a negociação: marca os itens como TROCADO/VENDIDO e encerra o chat.
     * Só quem entrega algum item da proposta (vendedor ou trocador) pode finalizar.
     */
    public void finalizarTransacao(Integer chatId, Usuario u) {
        Chat chat = buscarPorId(chatId);
        Proposta proposta = chat.getProposta();

        if (!chat.estaAtivo()) {
            throw new IllegalArgumentException("Esta negociação já foi finalizada.");
        }
        boolean entregaItem = proposta.getItens().stream()
            .anyMatch(i -> i.getUsuarioId().equals(u.getId()));
        if (!entregaItem) {
            throw new IllegalArgumentException("Apenas quem entrega itens nesta negociação pode finalizá-la.");
        }

        for (Item item : proposta.getItens()) {
            if (item.getStatus() == StatusItem.RESERVADO_PARA_TROCA) {
                item.setStatus(StatusItem.TROCADO);
            } else if (item.getStatus() == StatusItem.RESERVADO_PARA_VENDA) {
                item.setStatus(StatusItem.VENDIDO);
            }
        }
        chat.encerrarChat();
    }

    /**
     * Cancela a negociação (algo deu errado): devolve os itens ao catálogo, cancela a proposta
     * para todos e encerra o chat. Qualquer participante pode cancelar.
     */
    public void cancelarTransacao(Integer chatId, Usuario u) {
        Chat chat = buscarPorId(chatId);
        Proposta proposta = chat.getProposta();

        if (!chat.estaAtivo()) {
            throw new IllegalArgumentException("Esta negociação já foi encerrada.");
        }
        if (!chat.ehParticipante(u)) {
            throw new IllegalArgumentException("Você não participa deste chat.");
        }

        for (Item item : proposta.getItens()) {
            if (item.getStatus() == StatusItem.RESERVADO_PARA_TROCA || item.getStatus() == StatusItem.RESERVADO_PARA_VENDA) {
                item.setStatus(StatusItem.DISPONIVEL);
            }
        }
        chat.encerrarChat();
        // A proposta veio do banco: precisa dos observers de volta para notificar os participantes
        servicoProposta.getObject().anexarObservadores(proposta);
        proposta.setEstado(new CanceladaState());
        proposta.notificarObservadores(); // notificação e e-mail avisam os participantes
    }

    @Override
    public void onPropostaAtualizada(Proposta proposta) {
        StatusProposta status = proposta.getStatus();
        Chat chat = proposta.getChatSessao();

        if (status == StatusProposta.CONFIRMADA && chat == null) {
            Chat novo = repositorio.save(new Chat(Chat.ATIVO, proposta));
            proposta.setChatSessao(novo);
        } else if (status == StatusProposta.CANCELADA && chat != null) {
            chat.encerrarChat();
        }
    }
}

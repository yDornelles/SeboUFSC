package br.ufsc.sebo.aplicacao.dto.proposta;

import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import br.ufsc.sebo.aplicacao.dto.item.RespostaItemPublico;
import br.ufsc.sebo.dominio.entidades.Chat;
import br.ufsc.sebo.dominio.entidades.Usuario;
import br.ufsc.sebo.dominio.entidades.item.Item;
import br.ufsc.sebo.dominio.entidades.proposta.Proposta;
import br.ufsc.sebo.dominio.entidades.proposta.StatusProposta;
import br.ufsc.sebo.dominio.servico.ServicoItem;

public class RespostaProposta {

    public record Participante(
        String id,
        String nomeUsuario,
        boolean aceitou,
        List<Integer> entrega,
        List<Integer> recebe
    ) {}

    private final Integer id;
    private final String tipo;
    private final Date data;
    private final StatusProposta status;
    private final List<RespostaItemPublico> itens;
    private final List<Participante> participantes;
    private final Integer chatId;
    private final boolean chatAtivo;

    private RespostaProposta(Integer id, String tipo, Date data, StatusProposta status,
                             List<RespostaItemPublico> itens, List<Participante> participantes,
                             Integer chatId, boolean chatAtivo) {
        this.id = id;
        this.tipo = tipo;
        this.data = data;
        this.status = status;
        this.itens = itens;
        this.participantes = participantes;
        this.chatId = chatId;
        this.chatAtivo = chatAtivo;
    }

    public static RespostaProposta de(Proposta proposta, ServicoItem servicoItem) {
        List<RespostaItemPublico> itens = proposta.getItens().stream()
            .map(i -> new RespostaItemPublico(i, servicoItem.buscarNomeProprietario(i.getUsuarioId())))
            .collect(Collectors.toList());

        Set<String> idsQueAceitaram = proposta.getAceites().stream()
            .map(Usuario::getId)
            .collect(Collectors.toSet());

        List<Participante> participantes = proposta.getParticipantes().stream()
            .map(u -> {
                Set<Integer> idsInteresse = u.getItensInteresse().stream()
                    .map(Item::getId)
                    .collect(Collectors.toSet());
                List<Integer> entrega = proposta.getItens().stream()
                    .filter(i -> u.getId().equals(i.getUsuarioId()))
                    .map(Item::getId)
                    .collect(Collectors.toList());
                // Na venda o comprador recebe o item do vendedor, mesmo sem ter marcado interesse nele
                List<Integer> recebe = proposta.getItens().stream()
                    .filter(i -> !u.getId().equals(i.getUsuarioId())
                        && (proposta.ehVenda() || idsInteresse.contains(i.getId())))
                    .map(Item::getId)
                    .collect(Collectors.toList());
                return new Participante(u.getId(), u.getNomeUsuario(),
                    idsQueAceitaram.contains(u.getId()), entrega, recebe);
            })
            .collect(Collectors.toList());

        Chat chat = proposta.getChatSessao();
        return new RespostaProposta(proposta.getIdProposta(), proposta.ehVenda() ? "VENDA" : "TROCA", proposta.getData(), proposta.getStatus(),
            itens, participantes,
            chat == null ? null : chat.getIdChat(),
            chat != null && chat.estaAtivo());
    }

    public Integer getId() { return id; }
    // VENDA (compra de um único item) ou TROCA
    public String getTipo() { return tipo; }
    public Date getData() { return data; }
    public StatusProposta getStatus() { return status; }
    public List<RespostaItemPublico> getItens() { return itens; }
    public List<Participante> getParticipantes() { return participantes; }
    public Integer getChatId() { return chatId; }
    public boolean isChatAtivo() { return chatAtivo; }
}

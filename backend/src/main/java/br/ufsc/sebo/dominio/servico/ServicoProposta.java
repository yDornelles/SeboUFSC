package br.ufsc.sebo.dominio.servico;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import br.ufsc.sebo.dominio.entidades.Usuario;
import br.ufsc.sebo.dominio.entidades.item.Item;
import br.ufsc.sebo.dominio.entidades.item.OpcaoNegocio;
import br.ufsc.sebo.dominio.entidades.item.StatusItem;
import br.ufsc.sebo.dominio.entidades.proposta.Proposta;
import br.ufsc.sebo.dominio.entidades.proposta.PropostaObserver;
import br.ufsc.sebo.dominio.entidades.proposta.StatusProposta;

@Service
public class ServicoProposta {

    private static int proximoId = 1;

    private final List<Proposta> propostas = new ArrayList<>();
    private final ServicoItem servicoItem;
    private final ServicoUsuario servicoUsuario;
    private final List<PropostaObserver> observadores;

    public ServicoProposta(ServicoItem servicoItem, ServicoUsuario servicoUsuario, List<PropostaObserver> observadores) {
        this.servicoItem = servicoItem;
        this.servicoUsuario = servicoUsuario;
        this.observadores = observadores;
    }

    public Proposta criarProposta(List<String> itemIds, List<String> participanteIds) {
        List<Item> itens = itemIds.stream()
            .map(servicoItem::buscarPorId)
            .collect(Collectors.toList());
        List<Usuario> participantes = participanteIds.stream()
            .map(servicoUsuario::buscarPorId)
            .collect(Collectors.toList());
        return registrarProposta(itens, participantes);
    }

    public synchronized Proposta registrarProposta(List<Item> itensEnvolvidos, List<Usuario> participantes) {
        Proposta existente = buscarPendenteComMesmosItens(itensEnvolvidos);
        if (existente != null) {
            return existente;
        }

        Proposta proposta = new Proposta(proximoId++, new Date(), StatusProposta.AGUARDANDO_CONFIRMACAO,
            itensEnvolvidos, participantes, null);

        if (proposta.ehVenda()) {
            // Valida antes de registrar: uma compra inválida não deixa rastro nem notifica ninguém
            validarCompra(proposta);
        }

        if (observadores != null) {
            observadores.forEach(proposta::adicionarObservador);
        }

        propostas.add(proposta);

        if (proposta.ehVenda()) {
            confirmarCompra(proposta);
            return proposta;
        }

        proposta.notificarObservadores();

        return proposta;
    }

    /**
     * Compra: o item precisa estar DISPONIVEL e aceitar venda (SO_VENDA ou TROCA_E_VENDA),
     * e os participantes são exatamente o comprador e o dono do item.
     */
    private void validarCompra(Proposta proposta) {
        Item item = proposta.getItens().get(0);
        List<Usuario> participantes = proposta.getParticipantes();

        if (participantes.size() == 2 && participantes.get(0).getId().equals(participantes.get(1).getId())) {
            throw new IllegalArgumentException("Você não pode comprar o seu próprio item.");
        }
        boolean vendedorParticipa = participantes.stream().anyMatch(u -> u.getId().equals(item.getUsuarioId()));
        if (participantes.size() != 2 || !vendedorParticipa) {
            throw new IllegalArgumentException("Uma compra envolve apenas o comprador e o vendedor do item.");
        }
        if (item.getStatus() != StatusItem.DISPONIVEL) {
            throw new IllegalArgumentException("Este item não está mais disponível para compra.");
        }
        if (item.getOpcaoNegocio() == OpcaoNegocio.SO_TROCA) {
            throw new IllegalArgumentException("Este item é apenas para troca e não está à venda.");
        }
    }

    /**
     * A compra não depende de resposta do vendedor: a solicitação do comprador já reserva o item.
     * Os dois aceites são registrados em seguida, o que leva a proposta a CONFIRMADA
     * (item RESERVADO_PARA_VENDA) e dispara os observers: chat exclusivo, notificação e e-mail.
     */
    private void confirmarCompra(Proposta proposta) {
        Item item = proposta.getItens().get(0);
        Usuario comprador = proposta.getParticipantes().stream()
            .filter(u -> !u.getId().equals(item.getUsuarioId()))
            .findFirst()
            .orElseThrow();
        Usuario vendedor = proposta.getParticipantes().stream()
            .filter(u -> u.getId().equals(item.getUsuarioId()))
            .findFirst()
            .orElseThrow();

        proposta.aceitar(comprador);
        proposta.aceitar(vendedor);

        // Quem estava em propostas de troca pendentes com este item deixa de poder concluí-las
        cancelarPendentesConflitantes(proposta);
    }

    public synchronized Proposta responderProposta(Integer propostaId, String usuarioId, boolean aceite) {
        Proposta proposta = buscarPorId(propostaId);
        Usuario usuario = servicoUsuario.buscarPorId(usuarioId);

        if (aceite) {
            proposta.aceitar(usuario);
        } else {
            proposta.recusar(usuario);
        }

        if (proposta.getStatus() == StatusProposta.CONFIRMADA) {
            cancelarPendentesConflitantes(proposta);
        }

        return proposta;
    }

    public Proposta buscarPorId(Integer id) {
        return propostas.stream()
            .filter(p -> p.getIdProposta().equals(id))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Proposta não encontrada."));
    }

    public List<Proposta> listarPorUsuario(String usuarioId) {
        return propostas.stream()
            .filter(p -> p.getParticipantes().stream().anyMatch(u -> u.getId().equals(usuarioId)))
            .sorted(Comparator.comparing(Proposta::getIdProposta).reversed())
            .collect(Collectors.toList());
    }

    private Proposta buscarPendenteComMesmosItens(List<Item> itens) {
        Set<String> ids = itens.stream().map(Item::getId).collect(Collectors.toSet());
        return propostas.stream()
            .filter(p -> p.getStatus() == StatusProposta.AGUARDANDO_CONFIRMACAO)
            .filter(p -> p.getItens().stream().map(Item::getId).collect(Collectors.toSet()).equals(ids))
            .findFirst()
            .orElse(null);
    }

    public void cancelarPendentesComItem(Item item) {
        for (Proposta pendente : propostas) {
            if (pendente.getStatus() != StatusProposta.AGUARDANDO_CONFIRMACAO) {
                continue;
            }
            boolean usaItem = pendente.getItens().stream().anyMatch(i -> i.getId().equals(item.getId()));
            if (usaItem) {
                pendente.recusar(pendente.getParticipantes().get(0));
            }
        }
    }

    public void cancelarPendentesConflitantes(Proposta confirmada) {
        Set<String> idsConfirmados = new HashSet<>();
        confirmada.getItens().forEach(i -> idsConfirmados.add(i.getId()));

        for (Proposta outra : propostas) {
            if (outra == confirmada || outra.getStatus() != StatusProposta.AGUARDANDO_CONFIRMACAO) {
                continue;
            }
            boolean usaItemReservado = outra.getItens().stream().anyMatch(i -> idsConfirmados.contains(i.getId()));
            if (usaItemReservado) {
                outra.recusar(outra.getParticipantes().get(0));
            }
        }
    }
}
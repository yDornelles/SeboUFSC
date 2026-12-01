package br.ufsc.sebo.dominio.servico;

import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.ufsc.sebo.dominio.entidades.Usuario;
import br.ufsc.sebo.dominio.entidades.item.Item;
import br.ufsc.sebo.dominio.entidades.item.OpcaoNegocio;
import br.ufsc.sebo.dominio.entidades.item.StatusItem;
import br.ufsc.sebo.dominio.entidades.proposta.Proposta;
import br.ufsc.sebo.dominio.entidades.proposta.PropostaObserver;
import br.ufsc.sebo.dominio.entidades.proposta.StatusProposta;
import br.ufsc.sebo.servicotecnico.persistencia.RepositorioProposta;

// noRollbackFor: quando um aceite revela que um item não está mais disponível, a proposta é
// cancelada (e os observers avisam todo mundo) e só depois a IllegalArgumentException é lançada.
// Sem isso o cancelamento seria desfeito junto com a exceção.
@Service
@Transactional(noRollbackFor = IllegalArgumentException.class)
public class ServicoProposta {

    private final RepositorioProposta repositorio;
    private final ServicoItem servicoItem;
    private final ServicoUsuario servicoUsuario;
    private final List<PropostaObserver> observadores;

    public ServicoProposta(RepositorioProposta repositorio, ServicoItem servicoItem,
                            ServicoUsuario servicoUsuario, List<PropostaObserver> observadores) {
        this.repositorio = repositorio;
        this.servicoItem = servicoItem;
        this.servicoUsuario = servicoUsuario;
        this.observadores = observadores;
    }

    public Proposta criarProposta(List<Integer> itemIds, List<String> participanteIds) {
        List<Item> itens = itemIds.stream()
            .map(servicoItem::buscarPorId)
            .collect(Collectors.toList());
        List<Usuario> participantes = participanteIds.stream()
            .map(servicoUsuario::buscarPorId)
            .collect(Collectors.toList());
        return registrarProposta(itens, participantes);
    }

    public Proposta registrarProposta(List<Item> itensEnvolvidos, List<Usuario> participantes) {
        Proposta existente = buscarPendenteComMesmosItens(itensEnvolvidos);
        if (existente != null) {
            anexarObservadores(existente);
            return existente;
        }

        Proposta proposta = new Proposta(new Date(), StatusProposta.AGUARDANDO_CONFIRMACAO,
            itensEnvolvidos, participantes, null);

        if (proposta.ehVenda()) {
            // Valida antes de registrar: uma compra inválida não deixa rastro nem notifica ninguém
            validarCompra(proposta);
        }

        proposta = repositorio.save(proposta);
        anexarObservadores(proposta);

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

    public Proposta responderProposta(Integer propostaId, String usuarioId, boolean aceite) {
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
        Proposta proposta = repositorio.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Proposta não encontrada."));
        anexarObservadores(proposta);
        return proposta;
    }

    public List<Proposta> listarPorUsuario(String usuarioId) {
        List<Proposta> propostas = repositorio.listarDoUsuario(usuarioId);
        propostas.forEach(this::anexarObservadores);
        return propostas;
    }

    /**
     * Os observers (chat, notificação, e-mail) não são gravados no banco: toda proposta
     * carregada do repositório precisa recebê-los de volta antes de aceitar/recusar/cancelar.
     * É idempotente. Também é usado pelo ServicoChat ao cancelar uma transação.
     */
    public void anexarObservadores(Proposta proposta) {
        if (observadores != null) {
            observadores.forEach(proposta::adicionarObservador);
        }
    }

    private Proposta buscarPendenteComMesmosItens(List<Item> itens) {
        if (itens.isEmpty()) {
            return null;
        }
        Set<Integer> ids = itens.stream().map(Item::getId).collect(Collectors.toSet());
        return repositorio.buscarPorItemEStatus(itens.get(0).getId(), StatusProposta.AGUARDANDO_CONFIRMACAO).stream()
            .filter(p -> p.getItens().stream().map(Item::getId).collect(Collectors.toSet()).equals(ids))
            .findFirst()
            .orElse(null);
    }

    public void cancelarPendentesComItem(Item item) {
        for (Proposta pendente : repositorio.buscarPorItemEStatus(item.getId(), StatusProposta.AGUARDANDO_CONFIRMACAO)) {
            anexarObservadores(pendente);
            pendente.recusar(pendente.getParticipantes().get(0));
        }
    }

    public void cancelarPendentesConflitantes(Proposta confirmada) {
        Set<Integer> idsConfirmados = new HashSet<>();
        confirmada.getItens().forEach(i -> idsConfirmados.add(i.getId()));

        // Propostas pendentes (de qualquer item reservado) sem repetir nenhuma
        Map<Integer, Proposta> conflitantes = new LinkedHashMap<>();
        for (Integer itemId : idsConfirmados) {
            for (Proposta outra : repositorio.buscarPorItemEStatus(itemId, StatusProposta.AGUARDANDO_CONFIRMACAO)) {
                if (!outra.getIdProposta().equals(confirmada.getIdProposta())) {
                    conflitantes.putIfAbsent(outra.getIdProposta(), outra);
                }
            }
        }

        for (Proposta outra : conflitantes.values()) {
            anexarObservadores(outra);
            outra.recusar(outra.getParticipantes().get(0));
        }
    }
}

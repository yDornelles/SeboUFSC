package br.ufsc.sebo.dominio.servico;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSender;

import br.ufsc.sebo.dominio.entidades.Chat;
import br.ufsc.sebo.dominio.entidades.Notificacao;
import br.ufsc.sebo.dominio.entidades.Usuario;
import br.ufsc.sebo.dominio.entidades.item.EstadoConservacao;
import br.ufsc.sebo.dominio.entidades.item.Item;
import br.ufsc.sebo.dominio.entidades.item.OpcaoNegocio;
import br.ufsc.sebo.dominio.entidades.item.StatusItem;
import br.ufsc.sebo.dominio.entidades.item.TipoMidia;
import br.ufsc.sebo.dominio.entidades.proposta.Proposta;
import br.ufsc.sebo.dominio.entidades.proposta.PropostaObserver;
import br.ufsc.sebo.dominio.entidades.proposta.StatusProposta;

/** Fluxo de compra: solicitar a compra reserva o item, notifica o vendedor e libera o chat. */
class ServicoPropostaVendaTest {

    private ServicoUsuario servicoUsuario;
    private ServicoItem servicoItem;
    private ServicoNotificacao servicoNotificacao;
    private ServicoChat servicoChat;
    private ServicoProposta servicoProposta;

    private Usuario vendedor;
    private Usuario comprador;
    private Usuario outroComprador;

    @BeforeEach
    void preparar() {
        servicoUsuario = new ServicoUsuario();
        servicoItem = new ServicoItem(servicoUsuario);
        ServicoEmail servicoEmail = new ServicoEmail(mock(JavaMailSender.class));
        servicoNotificacao = new ServicoNotificacao(servicoEmail);
        servicoChat = new ServicoChat();
        List<PropostaObserver> observadores = List.of(servicoChat, servicoNotificacao, servicoEmail);
        servicoProposta = new ServicoProposta(servicoItem, servicoUsuario, observadores);

        vendedor = servicoUsuario.cadastrarUsuario("u-vendedor", "Vera", "Vendedora", "vera", "vera@ufsc.br");
        comprador = servicoUsuario.cadastrarUsuario("u-comprador", "Caio", "Comprador", "caio", "caio@ufsc.br");
        outroComprador = servicoUsuario.cadastrarUsuario("u-outro", "Otto", "Outro", "otto", "otto@ufsc.br");
    }

    private Item cadastrar(OpcaoNegocio opcao, double preco) {
        return servicoItem.cadastrarItem(vendedor.getId(), "Dom Casmurro", TipoMidia.LIVRO, "Machado de Assis",
            "Ática", StatusItem.DISPONIVEL, EstadoConservacao.USADO, opcao, preco,
            "Livro em bom estado, poucas marcas de uso.", "img.png");
    }

    private Proposta comprar(Usuario quem, Item item) {
        return servicoProposta.criarProposta(List.of(item.getId()), List.of(quem.getId(), item.getUsuarioId()));
    }

    @Test
    void compraDeItemSoVendaReservaItemELiberaChat() {
        Item item = cadastrar(OpcaoNegocio.SO_VENDA, 30.0);

        Proposta proposta = comprar(comprador, item);

        assertTrue(proposta.ehVenda());
        assertEquals(StatusProposta.CONFIRMADA, proposta.getStatus());
        assertEquals(StatusItem.RESERVADO_PARA_VENDA, item.getStatus());
        Chat chat = proposta.getChatSessao();
        assertNotNull(chat);
        assertTrue(chat.estaAtivo());
        assertTrue(chat.ehParticipante(comprador));
        assertTrue(chat.ehParticipante(vendedor));
    }

    @Test
    void compraDeItemTrocaEVendaTambemEPermitida() {
        Item item = cadastrar(OpcaoNegocio.TROCA_E_VENDA, 25.0);

        Proposta proposta = comprar(comprador, item);

        assertEquals(StatusProposta.CONFIRMADA, proposta.getStatus());
        assertEquals(StatusItem.RESERVADO_PARA_VENDA, item.getStatus());
    }

    @Test
    void vendedorECompradorSaoNotificados() {
        Item item = cadastrar(OpcaoNegocio.SO_VENDA, 30.0);

        comprar(comprador, item);

        List<Notificacao> doVendedor = servicoNotificacao.listarNotificacoes(vendedor.getId());
        assertEquals(1, doVendedor.size());
        assertTrue(doVendedor.get(0).getMensagem().contains("@caio"));
        assertEquals(comprador.getId(), doVendedor.get(0).getRemetente().getId());
        assertEquals(1, servicoNotificacao.listarNotificacoes(comprador.getId()).size());
    }

    @Test
    void itemSoTrocaNaoPodeSerComprado() {
        Item item = cadastrar(OpcaoNegocio.SO_TROCA, 0.0);

        assertThrows(IllegalArgumentException.class, () -> comprar(comprador, item));

        assertEquals(StatusItem.DISPONIVEL, item.getStatus());
        assertTrue(servicoProposta.listarPorUsuario(comprador.getId()).isEmpty());
        assertTrue(servicoNotificacao.listarNotificacoes(vendedor.getId()).isEmpty());
    }

    @Test
    void itemJaReservadoNaoPodeSerCompradoPorOutraPessoa() {
        Item item = cadastrar(OpcaoNegocio.SO_VENDA, 30.0);
        comprar(comprador, item);

        assertThrows(IllegalArgumentException.class, () -> comprar(outroComprador, item));

        assertEquals(StatusItem.RESERVADO_PARA_VENDA, item.getStatus());
        assertTrue(servicoProposta.listarPorUsuario(outroComprador.getId()).isEmpty());
    }

    @Test
    void naoPodeComprarOProprioItem() {
        Item item = cadastrar(OpcaoNegocio.SO_VENDA, 30.0);

        assertThrows(IllegalArgumentException.class, () -> comprar(vendedor, item));

        assertEquals(StatusItem.DISPONIVEL, item.getStatus());
    }

    @Test
    void vendedorFinalizaAVendaEOItemFicaVendido() {
        Item item = cadastrar(OpcaoNegocio.SO_VENDA, 30.0);
        Proposta proposta = comprar(comprador, item);
        Integer chatId = proposta.getChatSessao().getIdChat();

        assertThrows(IllegalArgumentException.class, () -> servicoChat.finalizarTransacao(chatId, comprador));
        servicoChat.finalizarTransacao(chatId, vendedor);

        assertEquals(StatusItem.VENDIDO, item.getStatus());
        assertFalse(proposta.getChatSessao().estaAtivo());
    }

    @Test
    void compradorPodeCancelarEItemVoltaAFicarDisponivel() {
        Item item = cadastrar(OpcaoNegocio.SO_VENDA, 30.0);
        Proposta proposta = comprar(comprador, item);

        servicoChat.cancelarTransacao(proposta.getChatSessao().getIdChat(), comprador);

        assertEquals(StatusItem.DISPONIVEL, item.getStatus());
        assertEquals(StatusProposta.CANCELADA, proposta.getStatus());
        assertFalse(proposta.getChatSessao().estaAtivo());
        // Disponível de novo: outra pessoa já consegue comprar
        assertEquals(StatusItem.RESERVADO_PARA_VENDA, comprar(outroComprador, item).getItens().get(0).getStatus());
    }
}

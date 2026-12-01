package br.ufsc.sebo.dominio.servico;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import br.ufsc.sebo.dominio.entidades.item.EstadoConservacao;
import br.ufsc.sebo.dominio.entidades.item.Item;
import br.ufsc.sebo.dominio.entidades.item.OpcaoNegocio;
import br.ufsc.sebo.dominio.entidades.item.StatusItem;
import br.ufsc.sebo.dominio.entidades.item.TipoMidia;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ServicoItemTest {

    // Nenhum e-mail real é enviado
    @MockitoBean
    private JavaMailSender javaMailSender;

    @Autowired
    private ServicoUsuario servicoUsuario;
    @Autowired
    private ServicoItem servico;

    private Item cadastrar(String usuarioId, String titulo, OpcaoNegocio opcao, double preco) {
        return servico.cadastrarItem(usuarioId, titulo, TipoMidia.LIVRO, "Autor", "Editora",
            StatusItem.DISPONIVEL, EstadoConservacao.USADO, opcao, preco,
            "Livro em bom estado, poucas marcas de uso.", "img.png");
    }

    @Test
    void listarItensDisponiveisDeveRetornarApenasItensComStatusDisponivel() {
        servicoUsuario.cadastrarUsuario("usuario-1", "Ana", "Souza", "anasouza", "ana@ufsc.br");
        servicoUsuario.cadastrarUsuario("usuario-2", "Bruno", "Lima", "brunolima", "bruno@ufsc.br");

        servico.cadastrarItem("usuario-1", "Dom Casmurro", TipoMidia.LIVRO, "Machado de Assis",
            "Editora Ática", StatusItem.DISPONIVEL, EstadoConservacao.USADO,
            OpcaoNegocio.SO_VENDA, 20.0, "Livro em bom estado, poucas marcas de uso.", "img1.png");

        servico.cadastrarItem("usuario-2", "Watchmen", TipoMidia.HQ, "Alan Moore",
            "Panini", StatusItem.DISPONIVEL, EstadoConservacao.SEMI_NOVO,
            OpcaoNegocio.SO_TROCA, 0.0, "HQ completa, capa dura, sem rasuras.", "img2.png");

        List<Item> disponiveis = servico.listarItensDisponiveis();

        assertEquals(2, disponiveis.size());
        assertTrue(disponiveis.stream().allMatch(item -> item.getStatus() == StatusItem.DISPONIVEL));
    }

    @Test
    void itemCadastradoRecebeIdGeradoPeloBanco() {
        servicoUsuario.cadastrarUsuario("usuario-1", "Ana", "Souza", "anasouza", "ana@ufsc.br");

        Item item = cadastrar("usuario-1", "Dom Casmurro", OpcaoNegocio.SO_VENDA, 20.0);

        assertNotNull(item.getId());
        assertEquals(item.getId(), servico.buscarPorId(item.getId()).getId());
    }

    @Test
    void naoCadastraItemParaUsuarioInexistente() {
        assertThrows(IllegalArgumentException.class,
            () -> cadastrar("nao-existe", "Dom Casmurro", OpcaoNegocio.SO_VENDA, 20.0));
    }

    @Test
    void itemRemovidoSomeDoCatalogoEDosItensDoUsuario() {
        servicoUsuario.cadastrarUsuario("usuario-1", "Ana", "Souza", "anasouza", "ana@ufsc.br");
        Item item = cadastrar("usuario-1", "Dom Casmurro", OpcaoNegocio.SO_VENDA, 20.0);

        servico.removerItem(item.getId(), "usuario-1");

        assertEquals(StatusItem.REMOVIDO, item.getStatus());
        assertTrue(servico.listarItensDisponiveis().isEmpty());
        assertTrue(servico.listarTodosOsItens().isEmpty());
        assertTrue(servico.listarItensPorUsuario("usuario-1").isEmpty());
        assertThrows(IllegalArgumentException.class, () -> servico.buscarPorId(item.getId()));
    }

    @Test
    void soODonoPodeRemoverOItem() {
        servicoUsuario.cadastrarUsuario("usuario-1", "Ana", "Souza", "anasouza", "ana@ufsc.br");
        servicoUsuario.cadastrarUsuario("usuario-2", "Bruno", "Lima", "brunolima", "bruno@ufsc.br");
        Item item = cadastrar("usuario-1", "Dom Casmurro", OpcaoNegocio.SO_VENDA, 20.0);

        assertThrows(IllegalArgumentException.class, () -> servico.removerItem(item.getId(), "usuario-2"));

        assertEquals(StatusItem.DISPONIVEL, item.getStatus());
    }
}

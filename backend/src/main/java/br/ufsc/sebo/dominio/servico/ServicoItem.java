package br.ufsc.sebo.dominio.servico;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.ufsc.sebo.dominio.entidades.Usuario;
import br.ufsc.sebo.dominio.entidades.item.EstadoConservacao;
import br.ufsc.sebo.dominio.entidades.item.Item;
import br.ufsc.sebo.dominio.entidades.item.OpcaoNegocio;
import br.ufsc.sebo.dominio.entidades.item.StatusItem;
import br.ufsc.sebo.dominio.entidades.item.TipoMidia;
import br.ufsc.sebo.servicotecnico.persistencia.RepositorioItem;

@Service
@Transactional(noRollbackFor = IllegalArgumentException.class)
public class ServicoItem {

    private final RepositorioItem repositorio;
    private final ServicoUsuario servicoUsuario;

    public ServicoItem(RepositorioItem repositorio, ServicoUsuario servicoUsuario) {
        this.repositorio = repositorio;
        this.servicoUsuario = servicoUsuario;
    }

    public Item cadastrarItem(String usuarioId, String titulo, TipoMidia tipoMidia,
        String autor, String editora, StatusItem status,
        EstadoConservacao estadoConservacao, OpcaoNegocio opcaoNegocio,
        double preco, String descricao, String imagem) {

        validarRegrasDeNegocio(opcaoNegocio, preco, descricao);

        if (status != StatusItem.DISPONIVEL) {
            throw new IllegalArgumentException("Um novo item não pode ser cadastrado com status diferente de DISPONIVEL.");
        }

        // O dono precisa existir (id_usuario é FK no banco)
        servicoUsuario.buscarPorId(usuarioId);

        Item novoItem = repositorio.save(new Item(usuarioId, titulo, tipoMidia, autor, editora,
            status, estadoConservacao, opcaoNegocio, preco, descricao, imagem));

        System.out.println("Novo item registrado no sistema: " + novoItem.getTitulo());
        return novoItem;
    }

    public Item atualizarItem(Integer id, String usuarioId, String titulo, TipoMidia tipoMidia,
                              String autor, String editora, EstadoConservacao estadoConservacao,
                              OpcaoNegocio opcaoNegocio, double preco, String descricao, String imagem) {

        Item itemExistente = buscarPorId(id);

        if (!itemExistente.getUsuarioId().equals(usuarioId)) {
            throw new IllegalArgumentException("Acesso negado: Você só pode editar os seus próprios itens.");
        }

        validarRegrasDeNegocio(opcaoNegocio, preco, descricao);

        itemExistente.setTitulo(titulo);
        itemExistente.setTipoMidia(tipoMidia);
        itemExistente.setAutor(autor);
        itemExistente.setEditora(editora);
        itemExistente.setEstadoConservacao(estadoConservacao);
        itemExistente.setOpcaoNegocio(opcaoNegocio);
        itemExistente.setPreco(preco);
        itemExistente.setDescricao(descricao);
        itemExistente.setImagem(imagem);

        System.out.println("Item atualizado no sistema: " + itemExistente.getTitulo());

        return itemExistente;
    }

    // Statechart do item: só um item DISPONIVEL pode ser removido (vai para REMOVIDO).
    // A linha continua no banco (histórico de propostas), mas some do catálogo e dos interesses.
    public Item removerItem(Integer id, String usuarioId) {
        Item item = buscarPorId(id);

        if (!item.getUsuarioId().equals(usuarioId)) {
            throw new IllegalArgumentException("Acesso negado: Você só pode excluir os seus próprios itens.");
        }
        if (item.getStatus() != StatusItem.DISPONIVEL) {
            throw new IllegalArgumentException("Só é possível excluir itens disponíveis. Este item está em uma negociação ou já foi negociado.");
        }

        item.setStatus(StatusItem.REMOVIDO);
        repositorio.removerInteressesDoItem(item.getId());

        System.out.println("Item removido do sistema: " + item.getTitulo());
        return item;
    }

    private void validarRegrasDeNegocio(OpcaoNegocio opcaoNegocio, double preco, String descricao) {
        if (opcaoNegocio == OpcaoNegocio.SO_TROCA && preco > 0) {
            throw new IllegalArgumentException("Preço deve ser zero para itens de troca.");
        }

        if ((opcaoNegocio == OpcaoNegocio.SO_VENDA || opcaoNegocio == OpcaoNegocio.TROCA_E_VENDA) && preco <= 0) {
            throw new IllegalArgumentException("Itens disponíveis para venda devem ter um preço maior que R$ 0,00.");
        }

        if (preco > 500.00) {
            throw new IllegalArgumentException("O valor máximo permitido na plataforma do Sebo é de R$ 500,00.");
        }

        if (descricao == null || descricao.trim().length() < 10) {
            throw new IllegalArgumentException("A descrição do item deve conter no mínimo 10 caracteres.");
        }
    }

    public List<Item> listarTodosOsItens() {
        return repositorio.findByStatusNot(StatusItem.REMOVIDO);
    }

    public List<Item> listarItensDisponiveis() {
        return repositorio.findByStatus(StatusItem.DISPONIVEL);
    }

    // Item removido (REMOVIDO) é tratado como inexistente
    public Item buscarPorId(Integer id) {
        return repositorio.findByIdAndStatusNot(id, StatusItem.REMOVIDO)
            .orElseThrow(() -> new IllegalArgumentException("Item não encontrado."));
    }

    public List<Item> listarItensPorUsuario(String usuarioId) {
        return repositorio.findByUsuarioIdAndStatusNot(usuarioId, StatusItem.REMOVIDO);
    }

    public String buscarNomeProprietario(String usuarioId) {
        try {
            Usuario usuario = servicoUsuario.buscarPorId(usuarioId);
            return usuario.getNomeUsuario();
        } catch (Exception e) {
            return "Desconhecido";
        }
    }
}

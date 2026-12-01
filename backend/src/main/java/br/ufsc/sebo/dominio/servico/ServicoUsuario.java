package br.ufsc.sebo.dominio.servico;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.ufsc.sebo.dominio.entidades.Usuario;
import br.ufsc.sebo.servicotecnico.persistencia.RepositorioProposta;
import br.ufsc.sebo.servicotecnico.persistencia.RepositorioUsuario;

// noRollbackFor: as regras de negócio lançam IllegalArgumentException e o comportamento
// sempre foi "o que já foi feito antes do erro fica" (ex.: proposta cancelada por item indisponível)
@Service
@Transactional(noRollbackFor = IllegalArgumentException.class)
public class ServicoUsuario {

    private final RepositorioUsuario repositorio;
    private final RepositorioProposta repositorioProposta;

    public ServicoUsuario(RepositorioUsuario repositorio, RepositorioProposta repositorioProposta) {
        this.repositorio = repositorio;
        this.repositorioProposta = repositorioProposta;
    }

    public Usuario cadastrarUsuario(String idFirebase, String nome, String sobrenome, String nomeUsuario, String email) {

        if (repositorio.existsById(idFirebase)) {
            throw new IllegalArgumentException("Usuário já cadastrado no sistema.");
        }

        if (repositorio.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException("O e-mail informado já está em uso.");
        }

        if (repositorio.existsByNomeUsuario(nomeUsuario)) {
            throw new IllegalArgumentException("O nome de usuário informado já está em uso.");
        }

        return repositorio.save(new Usuario(idFirebase, nome, sobrenome, nomeUsuario, email));
    }

    public Usuario buscarPorId(String id) {
        return repositorio.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Usuário não encontrado."));
    }

    // Usado pelo AlgTrocas: dono inexistente não é erro, só não entra no ciclo
    public Usuario buscarPorIdOuNull(String id) {
        return repositorio.findById(id).orElse(null);
    }

    public Usuario atualizarUsuario(String id, String nome, String sobrenome, String nomeUsuario) {
        Usuario usuario = buscarPorId(id);

        if (!usuario.getNomeUsuario().equals(nomeUsuario) && repositorio.existsByNomeUsuario(nomeUsuario)) {
            throw new IllegalArgumentException("O nome de usuário informado já está em uso.");
        }

        usuario.setNome(nome);
        usuario.setSobrenome(sobrenome);
        usuario.setNomeUsuario(nomeUsuario);
        return usuario;
    }

    public void deletarUsuario(String id) {
        Usuario usuario = buscarPorId(id);

        // Quem já participou de propostas (e de chats) não pode ser excluído: o banco também bloqueia (RESTRICT)
        if (repositorioProposta.contarParticipacoesDoUsuario(id) > 0) {
            throw new IllegalArgumentException(
                "Não é possível excluir a conta: o usuário participa ou já participou de propostas.");
        }

        // Itens, interesses e notificações do usuário saem junto (ON DELETE CASCADE)
        repositorio.delete(usuario);
    }

    public List<Usuario> listarTodosUsuarios() {
        return repositorio.findAll();
    }
}

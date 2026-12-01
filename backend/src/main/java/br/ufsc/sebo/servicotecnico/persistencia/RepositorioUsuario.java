package br.ufsc.sebo.servicotecnico.persistencia;

import org.springframework.data.jpa.repository.JpaRepository;

import br.ufsc.sebo.dominio.entidades.Usuario;

// Tabela USUARIO.
public interface RepositorioUsuario extends JpaRepository<Usuario, String> {

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByNomeUsuario(String nomeUsuario);
}

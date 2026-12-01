package br.ufsc.sebo.servicotecnico.persistencia;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.ufsc.sebo.dominio.entidades.Chat;

// Tabelas CHAT e MENSAGEM.
public interface RepositorioChat extends JpaRepository<Chat, Integer> {

    Optional<Chat> findByProposta_IdProposta(Integer idProposta);

    @Query("SELECT DISTINCT c FROM Chat c JOIN c.proposta p JOIN p.participacoes pa "
         + "WHERE pa.usuario.id = :usuarioId ORDER BY c.idChat DESC")
    List<Chat> listarDoUsuario(@Param("usuarioId") String usuarioId);
}

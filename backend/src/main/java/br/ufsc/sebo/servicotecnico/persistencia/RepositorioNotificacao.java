package br.ufsc.sebo.servicotecnico.persistencia;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.ufsc.sebo.dominio.entidades.Notificacao;

// Tabela NOTIFICAÇÃO.
public interface RepositorioNotificacao extends JpaRepository<Notificacao, Integer> {

    @Query("SELECT n FROM Notificacao n WHERE n.destinatario.id = :usuarioId ORDER BY n.idNotificacao DESC")
    List<Notificacao> listarDoUsuario(@Param("usuarioId") String usuarioId);

    @Modifying(clearAutomatically = true)
    @Query("UPDATE Notificacao n SET n.lida = true WHERE n.destinatario.id = :usuarioId AND n.lida = false")
    int marcarTodasComoLidas(@Param("usuarioId") String usuarioId);
}

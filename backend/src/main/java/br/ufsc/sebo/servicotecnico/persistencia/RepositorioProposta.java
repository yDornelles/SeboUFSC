package br.ufsc.sebo.servicotecnico.persistencia;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.ufsc.sebo.dominio.entidades.proposta.Proposta;
import br.ufsc.sebo.dominio.entidades.proposta.StatusProposta;

public interface RepositorioProposta extends JpaRepository<Proposta, Integer> {

    List<Proposta> findByStatus(StatusProposta status);

    @Query("SELECT DISTINCT p FROM Proposta p JOIN p.participacoes pa "
         + "WHERE pa.usuario.id = :usuarioId ORDER BY p.idProposta DESC")
    List<Proposta> listarDoUsuario(@Param("usuarioId") String usuarioId);

    @Query("SELECT DISTINCT p FROM Proposta p JOIN p.itensEnvolvidos i "
         + "WHERE i.id = :itemId AND p.status = :status")
    List<Proposta> buscarPorItemEStatus(@Param("itemId") Integer itemId,
                                        @Param("status") StatusProposta status);

    // Usado para impedir a exclusão de usuários que já participaram de propostas
    @Query("SELECT COUNT(pa) FROM ParticipacaoProposta pa WHERE pa.usuario.id = :usuarioId")
    long contarParticipacoesDoUsuario(@Param("usuarioId") String usuarioId);
}

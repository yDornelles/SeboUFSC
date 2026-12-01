package br.ufsc.sebo.servicotecnico.persistencia;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.ufsc.sebo.dominio.entidades.item.Item;
import br.ufsc.sebo.dominio.entidades.item.StatusItem;

// Tabelas ITEM e INTERESSE; REMOVIDO fica fora das consultas.
public interface RepositorioItem extends JpaRepository<Item, Integer> {

    List<Item> findByStatusNot(StatusItem status);

    List<Item> findByStatus(StatusItem status);

    List<Item> findByUsuarioIdAndStatusNot(String usuarioId, StatusItem status);

    Optional<Item> findByIdAndStatusNot(Integer id, StatusItem status);

    @Modifying
    @Query(value = "DELETE FROM interesse WHERE id_item = :itemId", nativeQuery = true)
    void removerInteressesDoItem(@Param("itemId") Integer itemId);
}

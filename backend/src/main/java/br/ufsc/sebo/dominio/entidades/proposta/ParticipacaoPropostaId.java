package br.ufsc.sebo.dominio.entidades.proposta;

import java.io.Serializable;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

// Chave composta (ID_USUARIO, ID_PROPOSTA).
@Embeddable
public class ParticipacaoPropostaId implements Serializable {

    @Column(name = "id_usuario", length = 128)
    private String idUsuario;

    @Column(name = "id_proposta")
    private Integer idProposta;

    public ParticipacaoPropostaId() {
    }

    public String getIdUsuario() { return idUsuario; }
    public Integer getIdProposta() { return idProposta; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ParticipacaoPropostaId)) return false;
        ParticipacaoPropostaId outro = (ParticipacaoPropostaId) o;
        return Objects.equals(idUsuario, outro.idUsuario) && Objects.equals(idProposta, outro.idProposta);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idUsuario, idProposta);
    }
}

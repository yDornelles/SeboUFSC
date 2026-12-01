package br.ufsc.sebo.dominio.entidades.proposta;

import br.ufsc.sebo.dominio.entidades.Usuario;
import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;

/**
 * Linha da tabela usuario_proposta: um participante da proposta e se ele já aceitou.
 * aceitou = true significa que o usuário está em Proposta.aceites.
 */
@Entity
@Table(name = "usuario_proposta")
public class ParticipacaoProposta {

    @EmbeddedId
    private ParticipacaoPropostaId id = new ParticipacaoPropostaId();

    @ManyToOne(optional = false)
    @MapsId("idUsuario")
    @JoinColumn(name = "id_usuario")
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("idProposta")
    @JoinColumn(name = "id_proposta")
    private Proposta proposta;

    @Column(nullable = false)
    private boolean aceitou;

    protected ParticipacaoProposta() {
        // exigido pelo JPA
    }

    public ParticipacaoProposta(Proposta proposta, Usuario usuario) {
        this.proposta = proposta;
        this.usuario = usuario;
        this.aceitou = false;
    }

    public Usuario getUsuario() { return usuario; }
    public Proposta getProposta() { return proposta; }
    public boolean isAceitou() { return aceitou; }
    public void setAceitou(boolean aceitou) { this.aceitou = aceitou; }
}

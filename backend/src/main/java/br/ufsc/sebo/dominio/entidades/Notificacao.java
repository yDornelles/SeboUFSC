package br.ufsc.sebo.dominio.entidades;

import java.util.Date;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import br.ufsc.sebo.dominio.entidades.proposta.Proposta;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

// Tabela NOTIFICAÇÃO; id_usuario = destinatário, id_remetente = outro participante.
@Entity
@Table(name = "notificacao")
public class Notificacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer idNotificacao;

    @JsonIgnore
    @ManyToOne(optional = false)
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario destinatario;

    @JsonIgnoreProperties({"notificacoes", "itensInteresse", "hibernateLazyInitializer", "handler"})
    @ManyToOne
    @JoinColumn(name = "id_remetente")
    private Usuario remetente;

    @JsonIgnoreProperties({"participantes", "aceites", "hibernateLazyInitializer", "handler"})
    @ManyToOne
    @JoinColumn(name = "id_proposta")
    private Proposta proposta;

    @Column(nullable = false, length = 1000)
    private String mensagem;

    @Column(nullable = false)
    private boolean lida;

    @Column(name = "data_envio", nullable = false)
    private Date dataEnvio;

    protected Notificacao() {

    }

    public Notificacao(Usuario destinatario, String mensagem) {
        this(destinatario, mensagem, null, null);
    }

    public Notificacao(Usuario destinatario, String mensagem, Proposta proposta) {
        this(destinatario, mensagem, proposta, null);
    }

    public Notificacao(Usuario destinatario, String mensagem, Proposta proposta, Usuario remetente) {
        this.destinatario = destinatario;
        this.mensagem = mensagem;
        this.proposta = proposta;
        this.remetente = remetente;
        this.lida = false;
        this.dataEnvio = new Date();
    }

    public void marcarComoLida() {
        this.lida = true;
    }

    public Integer getIdNotificacao() { return idNotificacao; }
    public Usuario getDestinatario() { return destinatario; }
    public Usuario getRemetente() { return remetente; }
    public Proposta getProposta() { return proposta; }
    public String getMensagem() { return mensagem; }
    public boolean isLida() { return lida; }
    public Date getDataEnvio() { return dataEnvio; }
}

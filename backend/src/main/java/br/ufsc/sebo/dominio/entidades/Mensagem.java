package br.ufsc.sebo.dominio.entidades;

import java.util.Date;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "mensagem")
public class Mensagem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer idMensagem;

    @Column(nullable = false, length = 2000)
    private String texto;

    @Column(name = "data", nullable = false)
    private Date dataHora;

    // id_usuario = remetente
    @ManyToOne(optional = false)
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario remetente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_chat", nullable = false)
    private Chat chat;

    protected Mensagem() {
        // exigido pelo JPA
    }

    public Mensagem(String texto, Date dataHora, Usuario remetente, Chat chat) {
        this.texto = texto;
        this.dataHora = dataHora;
        this.remetente = remetente;
        this.chat = chat;
    }

    public Integer getIdMensagem() { return idMensagem; }
    public String getTexto() { return texto; }
    public Date getDataHora() { return dataHora; }
    public Usuario getRemetente() { return remetente; }
}

package br.ufsc.sebo.dominio.entidades;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;

import br.ufsc.sebo.dominio.entidades.proposta.Proposta;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

@Entity
@Table(name = "chat")
public class Chat {
    public static final String ATIVO = "ATIVO";
    public static final String ENCERRADO = "ENCERRADO";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer idChat;

    @Column(nullable = false, length = 100)
    private String status;

    // Dona da FK: chat.id_proposta (UNIQUE: um chat por proposta)
    @JsonIgnore
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_proposta", nullable = false, unique = true)
    private Proposta proposta;

    @JsonIgnore
    @OneToMany(mappedBy = "chat", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("dataHora ASC, idMensagem ASC")
    private List<Mensagem> mensagens = new ArrayList<>();

    protected Chat() {
        // exigido pelo JPA
    }

    public Chat(String status, Proposta proposta) {
        this.status = status;
        this.proposta = proposta;
    }

    public void enviarMensagem(Usuario remetente, String texto) {
        if (!estaAtivo()) {
            throw new IllegalArgumentException("Este chat foi encerrado e não aceita mais mensagens.");
        }
        if (!ehParticipante(remetente)) {
            throw new IllegalArgumentException("Você não é participante deste chat.");
        }
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException("A mensagem não pode estar vazia.");
        }
        mensagens.add(new Mensagem(texto.trim(), new Date(), remetente, this));
    }

    public List<Mensagem> carregarHistorico() {
        return new ArrayList<>(mensagens);
    }

    public void encerrarChat() {
        this.status = ENCERRADO;
    }

    public boolean estaAtivo() {
        return ATIVO.equals(status);
    }

    public boolean ehParticipante(Usuario u) {
        return getParticipantes().stream().anyMatch(p -> p.getId().equals(u.getId()));
    }

    public Integer getIdChat() { return idChat; }
    public String getStatus() { return status; }
    public Proposta getProposta() { return proposta; }
    // Os participantes do chat são os participantes da proposta (não há tabela própria)
    public List<Usuario> getParticipantes() { return proposta.getParticipantes(); }
    public List<Mensagem> getMensagens() { return new ArrayList<>(mensagens); }
}

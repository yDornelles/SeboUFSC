package br.ufsc.sebo.dominio.entidades.proposta;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

import com.fasterxml.jackson.annotation.JsonIgnore;

import br.ufsc.sebo.dominio.entidades.Chat;
import br.ufsc.sebo.dominio.entidades.Usuario;
import br.ufsc.sebo.dominio.entidades.item.Item;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PostLoad;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

// Tabela PROPOSTA. É o Subject do Observer e o contexto do State (diagramas de classes).
@Entity
@Table(name = "proposta")
public class Proposta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer idProposta;

    @Column(name = "data", nullable = false)
    private Date data;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatusProposta status;

    // State: estado atual; não é persistido, é reconstruído a partir de 'status'.
    @JsonIgnore
    @Transient
    private EstadoProposta estado;

    // Observer: ServicoChat, ServicoNotificacao e ServicoEmail; não persistido.
    @JsonIgnore
    @Transient
    private List<PropostaObserver> observadores = new ArrayList<>();

    // Tabela USUARIO X PROPOSTA (participantes e 'aceitou').
    @JsonIgnore
    @OneToMany(mappedBy = "proposta", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ParticipacaoProposta> participacoes = new ArrayList<>();

    // Tabela ITEM X PROPOSTA.
    @ManyToMany
    @JoinTable(name = "item_proposta",
        joinColumns = @JoinColumn(name = "id_proposta"),
        inverseJoinColumns = @JoinColumn(name = "id_item"))
    private List<Item> itensEnvolvidos = new ArrayList<>();

    // Chat da proposta (CHAT.ID_PROPOSTA); criado quando ela é confirmada.
    @JsonIgnore
    @OneToOne(mappedBy = "proposta", fetch = FetchType.LAZY)
    private Chat chatSessao;

    protected Proposta() {

    }

    public Proposta(Date data, StatusProposta status, List<Item> itensEnvolvidos,
                     List<Usuario> participantes, Chat chatSessao) {
        this.data = data;
        this.status = status;
        this.itensEnvolvidos = new ArrayList<>(itensEnvolvidos);
        participantes.forEach(u -> this.participacoes.add(new ParticipacaoProposta(this, u)));
        this.chatSessao = chatSessao;

        restaurarEstado();
    }

    // Recria o State a partir de 'status' ao carregar do banco.
    @PostLoad
    private void restaurarEstado() {
        if (status == null) {
            this.estado = new AguardandoConfirmacaoState();
            return;
        }
        switch (status) {
            case CONFIRMADA:
                this.estado = new ConfirmadaState();
                break;
            case CANCELADA:
                this.estado = new CanceladaState();
                break;
            default:
                this.estado = new AguardandoConfirmacaoState();
        }
    }

    // State: responder(aceite = true) do diagrama.
    public void aceitar(Usuario usuario) {
        if (this.estado == null) {
            restaurarEstado();
        }
        this.estado.aceitar(this, usuario);
    }

    // State: responder(aceite = false) do diagrama.
    public void recusar(Usuario usuario) {
        if (this.estado == null) {
            restaurarEstado();
        }
        this.estado.recusar(this, usuario);
    }

    // Transição de estado (statechart da proposta); atualiza 'status'.
    public void setEstado(EstadoProposta novoEstado) {
        this.estado = novoEstado;
        this.status = novoEstado.getStatusEnum();
    }

    // Observer: registrarObserver().
    public void adicionarObservador(PropostaObserver observador) {
        if (observador == null) return;
        if (this.observadores == null) {
            this.observadores = new ArrayList<>();
        }
        if (!this.observadores.contains(observador)) {
            this.observadores.add(observador);
        }
    }

    // Observer: removerObserver().
    public void removerObservador(PropostaObserver observador) {
        if (this.observadores != null) {
            this.observadores.remove(observador);
        }
    }

    // Observer: notificarObservers().
    public void notificarObservadores() {
        if (this.observadores == null) return;
        for (PropostaObserver obs : observadores) {
            obs.onPropostaAtualizada(this);
        }
    }

    // registrarAceite do statechart.
    public void registrarAceite(Usuario u) {
        ParticipacaoProposta participacao = participacoes.stream()
            .filter(p -> p.getUsuario().getId().equals(u.getId()))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Usuário não faz parte desta proposta."));
        participacao.setAceitou(true);
    }

    // Condição [todos aceitaram] do statechart.
    public boolean verificarAceites() {
        return participacoes.stream().allMatch(ParticipacaoProposta::isAceitou);
    }

    public void setStatus(StatusProposta s) {
        this.status = s;
    }

    public List<Item> getItens() {
        return itensEnvolvidos;
    }

    // Venda: 1 item; troca: 2 ou mais.
    public boolean ehVenda() {
        return itensEnvolvidos != null && itensEnvolvidos.size() == 1;
    }

    public Integer getIdProposta() { return idProposta; }
    public Date getData() { return data; }
    public StatusProposta getStatus() { return status; }

    public List<Usuario> getParticipantes() {
        return participacoes.stream()
            .map(ParticipacaoProposta::getUsuario)
            .collect(Collectors.toList());
    }

    public List<Usuario> getAceites() {
        return participacoes.stream()
            .filter(ParticipacaoProposta::isAceitou)
            .map(ParticipacaoProposta::getUsuario)
            .collect(Collectors.toList());
    }

    public Chat getChatSessao() { return chatSessao; }
    public void setChatSessao(Chat chatSessao) { this.chatSessao = chatSessao; }
}

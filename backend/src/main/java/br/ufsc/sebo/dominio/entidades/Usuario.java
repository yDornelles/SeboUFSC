package br.ufsc.sebo.dominio.entidades;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonIgnore;

import br.ufsc.sebo.dominio.entidades.item.Item;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

@Entity
@Table(name = "usuario")
public class Usuario {

    // UID do Firebase: gerado pelo Firebase Auth, por isso não tem @GeneratedValue
    @Id
    @Column(name = "id", length = 128, nullable = false)
    private String id;

    @Column(nullable = false)
    private String nome;

    @Column(nullable = false)
    private String sobrenome;

    @Column(name = "nome_usuario", nullable = false, unique = true)
    private String nomeUsuario;

    @Column(nullable = false, unique = true)
    private String email;

    // Lado inverso de Item.usuario (a coluna id_usuario é da tabela item)
    @JsonIgnore
    @OneToMany(mappedBy = "usuario")
    private List<Item> itensCadastrados = new ArrayList<>();

    // Tabela de junção "interesse" (id_usuario, id_item)
    @JsonIgnore
    @ManyToMany
    @JoinTable(name = "interesse",
        joinColumns = @JoinColumn(name = "id_usuario"),
        inverseJoinColumns = @JoinColumn(name = "id_item"))
    private Set<Item> itensInteresse = new LinkedHashSet<>();

    @JsonIgnore
    @OneToMany(mappedBy = "destinatario")
    private List<Notificacao> notificacoes = new ArrayList<>();

    protected Usuario() {
        // exigido pelo JPA
    }

    public Usuario(String id, String nome, String sobrenome, String nomeUsuario, String email) {
        this.id = id;
        this.nome = nome;
        this.sobrenome = sobrenome;
        this.nomeUsuario = nomeUsuario;
        this.email = email;
    }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getSobrenome() { return sobrenome; }
    public void setSobrenome(String sobrenome) { this.sobrenome = sobrenome; }
    public String getNomeUsuario() { return nomeUsuario; }
    public void setNomeUsuario(String nomeUsuario) { this.nomeUsuario = nomeUsuario; }
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public List<Item> getItensCadastrados() { return itensCadastrados; }
    // Cópia: quem usa só lê; mudanças passam por adicionarInteresse/removerInteresse
    public List<Item> getItensInteresse() { return new ArrayList<>(itensInteresse); }
    public List<Notificacao> getNotificacoes() { return notificacoes; }

    public boolean adicionarInteresse(Item i) {
        boolean jaExiste = itensInteresse.stream()
            .anyMatch(item -> item.getId().equals(i.getId()));
        if (jaExiste) {
            return false;
        }
        return itensInteresse.add(i);
    }

    public boolean removerInteresse(Item i) {
        return itensInteresse.removeIf(item -> item.getId().equals(i.getId()));
    }

    public void lerNotificacoes() {
        for (Notificacao notificacao : notificacoes) {
            notificacao.marcarComoLida();
        }
    }

    public void adicionarNotificacao(Notificacao n) {
        notificacoes.add(n);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Usuario)) return false;
        return id != null && id.equals(((Usuario) o).getId());
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}

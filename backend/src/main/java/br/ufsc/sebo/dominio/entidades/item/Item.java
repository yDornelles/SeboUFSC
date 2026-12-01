package br.ufsc.sebo.dominio.entidades.item;

import com.fasterxml.jackson.annotation.JsonIgnore;

import br.ufsc.sebo.dominio.entidades.Usuario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "item")
public class Item {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    // Coluna id_usuario: é por aqui que se grava o dono do item
    @Column(name = "id_usuario", nullable = false, length = 128)
    private String usuarioId;

    // Mesma coluna, só leitura: permite Usuario.itensCadastrados (mappedBy = "usuario")
    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_usuario", insertable = false, updatable = false)
    private Usuario usuario;

    @Column(nullable = false)
    private String titulo;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_midia", nullable = false, length = 30)
    private TipoMidia tipoMidia;

    private String autor;

    private String editora;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatusItem status;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 30)
    private EstadoConservacao estadoConservacao;

    @Enumerated(EnumType.STRING)
    @Column(name = "opcao", nullable = false, length = 30)
    private OpcaoNegocio opcaoNegocio;

    @Column(nullable = false)
    private double preco;

    @Column(length = 1000)
    private String descricao;

    @Column(length = 500)
    private String imagem;

    protected Item() {
        // exigido pelo JPA
    }

    public Item(String usuarioId, String titulo, TipoMidia tipoMidia, String autor, String editora,
                StatusItem status, EstadoConservacao estadoConservacao, OpcaoNegocio opcaoNegocio, double preco, String descricao,
                String imagem) {
        this.usuarioId = usuarioId;
        this.titulo = titulo;
        this.tipoMidia = tipoMidia;
        this.autor = autor;
        this.editora = editora;
        this.status = status;
        this.estadoConservacao = estadoConservacao;
        this.opcaoNegocio = opcaoNegocio;
        this.preco = preco;
        this.descricao = descricao;
        this.imagem = imagem;
    }

    public Integer getId() { return id; }
    public String getUsuarioId() { return usuarioId; }
    public Usuario getUsuario() { return usuario; }
    public String getTitulo() { return titulo; }
    public TipoMidia getTipoMidia() { return tipoMidia; }
    public String getAutor() { return autor; }
    public String getEditora() { return editora; }
    public StatusItem getStatus() { return status; }
    public EstadoConservacao getEstadoConservacao() { return estadoConservacao; }
    public OpcaoNegocio getOpcaoNegocio() { return opcaoNegocio; }
    public double getPreco() { return preco; }
    public String getDescricao() { return descricao; }
    public String getImagem() { return imagem; }

    public void setStatus(StatusItem status) { this.status = status; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public void setTipoMidia(TipoMidia tipoMidia) { this.tipoMidia = tipoMidia; }
    public void setAutor(String autor) { this.autor = autor; }
    public void setEditora(String editora) { this.editora = editora; }
    public void setEstadoConservacao(EstadoConservacao estadoConservacao) { this.estadoConservacao = estadoConservacao; }
    public void setOpcaoNegocio(OpcaoNegocio opcaoNegocio) { this.opcaoNegocio = opcaoNegocio; }
    public void setPreco(double preco) { this.preco = preco; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public void setImagem(String imagem) { this.imagem = imagem; }

    // Igualdade pelo id (padrão JPA); hashCode constante porque o id só existe depois do INSERT
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Item)) return false;
        return id != null && id.equals(((Item) o).getId());
    }

    @Override
    public int hashCode() {
        return Item.class.hashCode();
    }
}

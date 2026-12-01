package br.ufsc.sebo.aplicacao.dto.item;

public class RespostaItem {
    private Integer id;
    private String mensagem;

    public RespostaItem(Integer id, String mensagem) {
        this.id = id;
        this.mensagem = mensagem;
    }

    public Integer getId() { return id; }
    public String getMensagem() { return mensagem; }
}
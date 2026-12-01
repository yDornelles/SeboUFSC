package br.ufsc.sebo.dominio.entidades.item;

// Estados do statechart do item (inicial: DISPONIVEL; finais: TROCADO, VENDIDO, REMOVIDO).
public enum StatusItem {
    DISPONIVEL,
    VENDIDO,
    RESERVADO_PARA_VENDA,
    RESERVADO_PARA_TROCA,
    TROCADO,
    REMOVIDO
}

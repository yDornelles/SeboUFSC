package br.ufsc.sebo.aplicacao.dto.interesse;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record SolicitaInteresse(
    @NotBlank(message = "O ID do usuário é obrigatório.")
    String usuarioId,

    @NotNull(message = "O ID do item é obrigatório.")
    Integer itemId
) {}

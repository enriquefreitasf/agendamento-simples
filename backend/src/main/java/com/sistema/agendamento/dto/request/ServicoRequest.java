package com.sistema.agendamento.dto.request;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ServicoRequest(

    @NotNull(message = "O ID do profissional é obrigatório")
    Long profissionalId,

    @NotBlank(message = "O nome do serviço é obrigatório")
    String nome,

    String descricao,

    @NotNull(message = "A duração é obrigatória")
    @Min(value = 5, message = "A duração mínima é de 5 minutos")
    Integer duracaoMinutos,

    @NotNull(message = "O preço é obrigatório")
    @DecimalMin(value = "0.0", inclusive = true, message = "O preço não pode ser negativo")
    BigDecimal preco
) {}
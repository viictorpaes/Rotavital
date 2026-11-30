package com.rotavital.estoque.apresentacao.dto;

import java.util.List;

public record EstoqueDTO(
        String bancoDeSangueId,
        int totalBolsas,
        List<BolsaHemocomponenteDTO> bolsas
)

{
        
}
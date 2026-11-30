package com.rotavital.estoque.apresentacao.dto;

import com.rotavital.compartilhado.dominio.TipoComponente;

public record TotalPorComponenteDTO(
        TipoComponente tipoComponente,
        int unidades
)

{

}

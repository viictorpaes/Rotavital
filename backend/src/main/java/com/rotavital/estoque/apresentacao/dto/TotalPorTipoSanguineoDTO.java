package com.rotavital.estoque.apresentacao.dto;

import java.util.List;

import com.rotavital.compartilhado.dominio.TipoSanguineo;

public record TotalPorTipoSanguineoDTO(
        TipoSanguineo tipoSanguineo,
        int unidades,
        boolean abaixoNivelSeguranca,
        List<TotalPorComponenteDTO> componentes
)

{

}

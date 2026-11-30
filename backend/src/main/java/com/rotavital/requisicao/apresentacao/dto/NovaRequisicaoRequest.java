package com.rotavital.requisicao.apresentacao.dto;

import com.rotavital.compartilhado.dominio.TipoComponente;
import com.rotavital.compartilhado.dominio.TipoSanguineo;

public record NovaRequisicaoRequest(
        String hospitalId,
        TipoComponente tipoComponente,
        TipoSanguineo tipoSanguineo,
        int quantidade,
        NivelUrgencia urgencia
)

{
        
}
package com.rotavital.requisicao.apresentacao.dto;

import java.time.LocalDateTime;

import com.rotavital.requisicao.negocio.dominio.StatusRequisicao;
import com.rotavital.compartilhado.dominio.TipoComponente;
import com.rotavital.compartilhado.dominio.TipoSanguineo;

public record RequisicaoHospitalarDTO(
        String id,
        String hospitalId,
        TipoComponente tipoComponente,
        TipoSanguineo tipoSanguineo,
        int quantidade,
        NivelUrgencia urgencia,
        LocalDateTime dataSolicitacao,
        StatusRequisicao status
)

{
        
}
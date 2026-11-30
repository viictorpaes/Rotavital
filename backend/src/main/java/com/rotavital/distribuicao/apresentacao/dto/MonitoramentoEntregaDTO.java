package com.rotavital.distribuicao.apresentacao.dto;

import java.util.List;

import com.rotavital.requisicao.negocio.dominio.StatusRequisicao;

public record MonitoramentoEntregaDTO(
        String entregaId,
        StatusRequisicao statusEntrega,
        List<LeituraTelemetriaDTO> leituras
)

{

}
package com.rotavital.requisicao.apresentacao.dto;

import java.time.LocalDateTime;

import com.rotavital.requisicao.negocio.dominio.StatusRequisicao;

public record AlocacaoDTO(
        String requisicaoId,
        String bolsaAlocadaId,
        LocalDateTime dataAlocacao,
        StatusRequisicao status
)

{
        
}
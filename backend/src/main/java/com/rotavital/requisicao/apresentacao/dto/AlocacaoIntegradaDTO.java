package com.rotavital.requisicao.apresentacao.dto;

import java.util.List;

import com.rotavital.distribuicao.apresentacao.dto.RotaDeEntregaDTO;

/** Resposta de POST /api/v1/alocacoes: as alocações na ordem da fila e a rota de entrega. */
public record AlocacaoIntegradaDTO(
        String bancoId,
        int bolsasAlocadas,
        List<AlocacaoDaRequisicaoDTO> alocacoes,
        RotaDeEntregaDTO rota)
{
}

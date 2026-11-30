package com.rotavital.requisicao.apresentacao.dto;

import java.util.List;

/**
 * Corpo de POST /api/v1/alocacoes (AV2): o banco de sangue que despacha e os pedidos dos hospitais,
 * na ordem de chegada. Cada pedido tem o formato de {@link NovaRequisicaoRequest}.
 */
public record NovaAlocacaoRequest(String bancoId, List<NovaRequisicaoRequest> pedidos)
{
}

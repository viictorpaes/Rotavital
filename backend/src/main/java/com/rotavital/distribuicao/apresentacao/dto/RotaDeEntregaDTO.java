package com.rotavital.distribuicao.apresentacao.dto;

import java.util.List;

import com.rotavital.distribuicao.negocio.dominio.RotaDeEntrega;

/** Rota pelo vizinho mais próximo: paradas na ordem de visita e o caminho completo pela rede. */
public record RotaDeEntregaDTO(
        String origemId,
        List<String> paradas,
        List<String> caminho,
        double distanciaTotalKm,
        double tempoTotalMin,
        List<String> inalcancaveis)
{
    public static RotaDeEntregaDTO de(RotaDeEntrega rota)
    {
        // Uma casa decimal, como as distâncias e tempos da tabela conexao.
        return new RotaDeEntregaDTO(rota.origemId(), rota.paradas(), rota.caminho(),
                Math.round(rota.distanciaTotalKm() * 10.0) / 10.0,
                Math.round(rota.tempoTotalMin() * 10.0) / 10.0,
                rota.inalcancaveis());
    }
}

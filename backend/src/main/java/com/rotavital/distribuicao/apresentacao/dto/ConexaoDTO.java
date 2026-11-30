package com.rotavital.distribuicao.apresentacao.dto;

public record ConexaoDTO(
        String origemId,
        String destinoId,
        double distanciaKm,
        double tempoEstimadoMin
)

{
        
}
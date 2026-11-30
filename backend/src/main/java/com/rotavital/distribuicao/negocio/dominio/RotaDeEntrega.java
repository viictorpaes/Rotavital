package com.rotavital.distribuicao.negocio.dominio;

import java.util.List;

/**
 * Resultado do {@link RoteirizadorVizinhoMaisProximo}: os destinos na ordem de visita, o caminho
 * completo pela rede (com os pontos intermediários) e os destinos que nenhum caminho alcança.
 * Corresponde à struct {@code RotaEntrega} de {@code c/rota_vizinho.h}.
 */
public record RotaDeEntrega(
        String origemId,
        List<String> paradas,
        List<String> caminho,
        double distanciaTotalKm,
        double tempoTotalMin,
        List<String> inalcancaveis)
{
    public RotaDeEntrega
    {
        paradas = List.copyOf(paradas);
        caminho = List.copyOf(caminho);
        inalcancaveis = List.copyOf(inalcancaveis);
    }
}

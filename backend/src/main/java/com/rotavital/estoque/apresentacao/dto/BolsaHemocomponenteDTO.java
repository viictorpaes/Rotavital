package com.rotavital.estoque.apresentacao.dto;

import java.time.LocalDate;
import java.time.OffsetDateTime;

import com.rotavital.estoque.negocio.dominio.BolsaHemocomponente;
import com.rotavital.estoque.negocio.dominio.CategoriaDescarte;
import com.rotavital.estoque.negocio.dominio.StatusBolsa;
import com.rotavital.compartilhado.dominio.TipoComponente;
import com.rotavital.compartilhado.dominio.TipoSanguineo;

public record BolsaHemocomponenteDTO(
        String id,
        TipoComponente tipoComponente,
        TipoSanguineo tipoSanguineo,
        LocalDate dataColeta,
        LocalDate dataValidade,
        String loteSintetico,
        double volumeMl,
        double temperaturaCelsius,
        String localizacao,
        boolean foraDaFaixa,
        StatusBolsa status,
        String bancoOrigemId,
        String hospitalAtualId,
        String motivoDescarte,
        CategoriaDescarte categoriaDescarte,
        OffsetDateTime dataDescarte
)

{
        // Mesmo formato em toda resposta que traz bolsas (estoque, consulta, sugestão de lote).
        public static BolsaHemocomponenteDTO de(BolsaHemocomponente bolsa)
        {
                return new BolsaHemocomponenteDTO(
                        bolsa.getId(),
                        bolsa.getTipoComponente(),
                        bolsa.getTipoSanguineo(),
                        bolsa.getDataColeta(),
                        bolsa.getDataValidade(),
                        bolsa.getLoteSintetico(),
                        bolsa.getVolumeMl(),
                        bolsa.getTemperaturaCelsius(),
                        bolsa.getLocalizacao(),
                        bolsa.estaForaDaFaixa(),
                        bolsa.getStatus(),
                        bolsa.getBancoOrigem().getId(),
                        bolsa.getHospitalAtual() == null ? null : bolsa.getHospitalAtual().getId(),
                        bolsa.getMotivoDescarte(),
                        bolsa.getCategoriaDescarte(),
                        bolsa.getDataDescarte()
                );
        }
}
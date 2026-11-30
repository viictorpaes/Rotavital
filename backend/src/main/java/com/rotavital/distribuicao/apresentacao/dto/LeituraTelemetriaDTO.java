package com.rotavital.distribuicao.apresentacao.dto;

import java.time.LocalDateTime;

public record LeituraTelemetriaDTO(
        String entregaId,
        LocalDateTime timestamp,
        double latitude,
        double longitude,
        double temperaturaCelsius
)

{
        
}
package com.rotavital.distribuicao.apresentacao.dto;

import java.time.LocalDateTime;

public record RegistrarTelemetriaRequest(
        LocalDateTime timestamp,
        double latitude,
        double longitude,
        double temperaturaCelsius
)

{

}
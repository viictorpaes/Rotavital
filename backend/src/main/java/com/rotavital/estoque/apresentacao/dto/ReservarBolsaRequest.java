package com.rotavital.estoque.apresentacao.dto;

// Corpo de POST /api/v1/hemocomponentes/{id}/reserva (HU-11): a requisição que a bolsa vai atender.
public record ReservarBolsaRequest(String requisicaoId)
{
}

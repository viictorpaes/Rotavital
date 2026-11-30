package com.rotavital.captacao.apresentacao.dto;

import com.rotavital.atendimento.apresentacao.dto.PacienteDTO;
import java.time.OffsetDateTime;
import java.util.UUID;

import com.rotavital.captacao.negocio.dominio.StatusCampanha;

public record CampanhaDTO(
        UUID id,
        StatusCampanha status,
        OffsetDateTime publicadaEm,
        OffsetDateTime encerradaEm,
        String publicadaPorNome,
        long agendamentosEmAberto,
        PacienteDTO paciente
)
{
}

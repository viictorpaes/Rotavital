package com.rotavital.captacao.apresentacao.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.rotavital.captacao.negocio.dominio.StatusAgendamento;
import com.rotavital.compartilhado.dominio.TipoSanguineo;

public record AgendamentoDTO(
        UUID id,
        UUID campanhaId,
        String pacienteNome,
        UUID doadorId,
        String doadorNome,
        TipoSanguineo doadorTipoSanguineo,
        String bancoId,
        String bancoNome,
        OffsetDateTime agendadoPara,
        StatusAgendamento status,
        OffsetDateTime criadoEm
)
{
}

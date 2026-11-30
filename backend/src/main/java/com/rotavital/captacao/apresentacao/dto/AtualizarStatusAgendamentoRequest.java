package com.rotavital.captacao.apresentacao.dto;

import com.rotavital.captacao.negocio.dominio.StatusAgendamento;

public record AtualizarStatusAgendamentoRequest(
        StatusAgendamento status
)
{
}

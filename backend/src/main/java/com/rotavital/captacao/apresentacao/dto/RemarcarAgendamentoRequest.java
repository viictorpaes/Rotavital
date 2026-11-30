package com.rotavital.captacao.apresentacao.dto;

import java.time.OffsetDateTime;

public record RemarcarAgendamentoRequest(
        OffsetDateTime agendadoPara
)
{
}

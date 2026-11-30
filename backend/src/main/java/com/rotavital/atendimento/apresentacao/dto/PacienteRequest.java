package com.rotavital.atendimento.apresentacao.dto;

import java.time.LocalDate;

import com.rotavital.atendimento.negocio.dominio.Gravidade;
import com.rotavital.atendimento.negocio.dominio.Sexo;
import com.rotavital.compartilhado.dominio.TipoComponente;
import com.rotavital.compartilhado.dominio.TipoSanguineo;

// Corpo do POST e do PUT de /pacientes (PI3-194). Os mesmos campos da campanha de doação.
public record PacienteRequest(
        String hospitalId,
        String nome,
        Sexo sexo,
        LocalDate dataNascimento,
        TipoSanguineo tipoSanguineo,
        TipoComponente tipoComponente,
        Integer unidadesNecessarias,
        String causa,
        Gravidade gravidade
) implements DadosDoPaciente
{
}

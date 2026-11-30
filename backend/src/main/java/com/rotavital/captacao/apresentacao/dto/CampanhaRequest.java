package com.rotavital.captacao.apresentacao.dto;

import java.time.LocalDate;

import com.rotavital.atendimento.apresentacao.dto.DadosDoPaciente;
import com.rotavital.atendimento.negocio.dominio.Gravidade;
import com.rotavital.atendimento.negocio.dominio.Sexo;
import com.rotavital.compartilhado.dominio.TipoComponente;
import com.rotavital.compartilhado.dominio.TipoSanguineo;

// Corpo do POST e do PUT de /campanhas: os dados do paciente divulgado (HU-06).
// unidadesNecessarias é Integer para o serviço saber quando o campo não veio no JSON.
public record CampanhaRequest(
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

package com.rotavital.atendimento.negocio.aplicacao;

import org.springframework.stereotype.Service;

import com.rotavital.atendimento.dados.PacienteRepository;
import com.rotavital.atendimento.negocio.dominio.Paciente;

/**
 * Interface pública do Atendimento para a Captação (relação 5 do mapa de contextos, conformista): a
 * campanha grava o paciente divulgado por aqui, e não pelo repositório do Atendimento.
 */
@Service
public class RegistroDePacientes
{
    private final PacienteRepository pacientes;

    public RegistroDePacientes(PacienteRepository pacientes)
    {
        this.pacientes = pacientes;
    }

    public Paciente guardar(Paciente paciente)
    {
        return pacientes.save(paciente);
    }
}

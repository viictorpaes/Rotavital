package com.rotavital.distribuicao.negocio.aplicacao;

import java.util.Optional;

import org.springframework.stereotype.Service;

import com.rotavital.distribuicao.dados.HospitalRepository;
import com.rotavital.distribuicao.negocio.dominio.Hospital;

/**
 * Interface pública da Distribuição para os outros contextos (serviço aberto): quem precisa de um
 * hospital (Atendimento, Captação, Requisição) pede aqui, e não ao HospitalRepository.
 */
@Service
public class ConsultaDeHospitais
{
    private final HospitalRepository hospitais;

    public ConsultaDeHospitais(HospitalRepository hospitais)
    {
        this.hospitais = hospitais;
    }

    public Optional<Hospital> buscar(String hospitalId)
    {
        return hospitais.findById(hospitalId);
    }
}

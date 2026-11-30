package com.rotavital.estoque.negocio.aplicacao;

import java.util.Optional;

import org.springframework.stereotype.Service;

import com.rotavital.estoque.negocio.dominio.Bolsa;

/**
 * Interface pública do Estoque para a Distribuição (relação 2 do mapa de contextos): a transferência
 * pede a bolsa aqui, e não à porta BolsaRepository, que é só dos casos de uso do Estoque.
 */
@Service
public class ConsultaDeBolsas
{
    private final BolsaRepository bolsas;

    public ConsultaDeBolsas(BolsaRepository bolsas)
    {
        this.bolsas = bolsas;
    }

    public Optional<Bolsa> buscar(String codigoDaBolsa)
    {
        return bolsas.findById(codigoDaBolsa);
    }
}

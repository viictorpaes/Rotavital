package com.rotavital.distribuicao.negocio.aplicacao;

import org.springframework.stereotype.Component;

import com.rotavital.distribuicao.dados.TransferenciaDeBolsaRepository;
import com.rotavital.distribuicao.negocio.dominio.StatusTransferencia;
import com.rotavital.estoque.negocio.aplicacao.TransferenciasDaBolsa;

/** A Distribuição responde à porta TransferenciasDaBolsa do Estoque com as transferências dela. */
@Component
public class TransferenciasDaBolsaNaDistribuicao implements TransferenciasDaBolsa
{
    private final TransferenciaDeBolsaRepository transferencias;

    public TransferenciasDaBolsaNaDistribuicao(TransferenciaDeBolsaRepository transferencias)
    {
        this.transferencias = transferencias;
    }

    @Override
    public boolean estaEmTransferencia(String codigoDaBolsa)
    {
        return transferencias.findByBolsaIdAndStatus(codigoDaBolsa, StatusTransferencia.EM_TRANSITO).isPresent();
    }
}

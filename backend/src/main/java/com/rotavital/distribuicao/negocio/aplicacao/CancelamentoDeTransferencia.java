package com.rotavital.distribuicao.negocio.aplicacao;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import com.rotavital.distribuicao.dados.TransferenciaDeBolsaRepository;
import com.rotavital.distribuicao.negocio.dominio.StatusTransferencia;
import com.rotavital.distribuicao.negocio.dominio.TransferenciaDeBolsa;
import com.rotavital.estoque.negocio.dominio.BolsaDescartada;

/**
 * Consome o evento BolsaDescartada do Estoque (seção A.5 da Parte 2): bolsa descartada no caminho
 * (cadeia fria rompida) encerra a transferência dela. O listener roda na mesma transação do descarte,
 * então os dois são gravados juntos ou nenhum é.
 */
@Component
public class CancelamentoDeTransferencia
{
    private final TransferenciaDeBolsaRepository transferencias;

    public CancelamentoDeTransferencia(TransferenciaDeBolsaRepository transferencias)
    {
        this.transferencias = transferencias;
    }

    @EventListener
    public void quandoABolsaForDescartada(BolsaDescartada evento)
    {
        transferencias.findByBolsaIdAndStatus(evento.codigoDaBolsa(), StatusTransferencia.EM_TRANSITO)
                .ifPresent(TransferenciaDeBolsa::cancelar);
    }
}

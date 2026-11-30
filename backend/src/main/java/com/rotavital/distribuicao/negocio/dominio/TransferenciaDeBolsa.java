package com.rotavital.distribuicao.negocio.dominio;

import com.rotavital.acesso.negocio.dominio.Usuario;
import com.rotavital.compartilhado.geo.FonteDoTrajeto;
import com.rotavital.compartilhado.geo.Trajeto;
import com.rotavital.estoque.negocio.dominio.BancoDeSangue;
import com.rotavital.estoque.negocio.dominio.Bolsa;
import com.rotavital.estoque.negocio.dominio.MovimentacaoInvalidaException;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * PI3-236 — Uma bolsa saindo do hemocentro para um hospital, pela tela de Rede: registra de onde
 * ela veio, para onde foi, quem despachou, quem recebeu e quando. As regras de quais bolsas podem
 * sair e chegar ficam em Bolsa.
 */
public class TransferenciaDeBolsa
{
    private UUID id;

    private Bolsa bolsa;

    private BancoDeSangue origem;

    private Hospital destino;

    private StatusTransferencia status;

    private double distanciaKm;

    private int duracaoMinutos;

    private FonteDoTrajeto fonteDoTrajeto;

    private OffsetDateTime despachadaEm;

    private OffsetDateTime chegadaPrevistaEm;

    private OffsetDateTime recebidaEm;

    private Usuario despachadaPor;

    private Usuario recebidaPor;

    // Exigido pelo Hibernate para criar o objeto ao ler do banco; no código, use despachar.
    protected TransferenciaDeBolsa()
    {
    }

    private TransferenciaDeBolsa(Bolsa bolsa, Hospital destino, Trajeto trajeto, Usuario responsavel,
            OffsetDateTime agora)
    {
        this.bolsa = bolsa;
        this.origem = bolsa.getBancoOrigem();
        this.destino = destino;
        this.status = StatusTransferencia.EM_TRANSITO;
        this.distanciaKm = trajeto.distanciaKm();
        this.duracaoMinutos = trajeto.duracaoMinutos();
        this.fonteDoTrajeto = trajeto.fonte();
        this.despachadaEm = agora;
        this.chegadaPrevistaEm = agora.plusMinutes(trajeto.duracaoMinutos());
        this.despachadaPor = responsavel;
    }

    /** Tira a bolsa do estoque e registra a saída; bolsa que não pode sair lança MovimentacaoInvalidaException. */
    public static TransferenciaDeBolsa despachar(Bolsa bolsa, Hospital destino, Trajeto trajeto,
            Usuario responsavel, OffsetDateTime agora)
    {
        bolsa.despacharPara(destino.getId(), destino.getNome(), agora.toLocalDate());
        return new TransferenciaDeBolsa(bolsa, destino, trajeto, responsavel, agora);
    }

    /** Confirma a chegada: a partir daqui, a bolsa está no hospital de destino. */
    public void receber(Usuario responsavel, OffsetDateTime agora)
    {
        if (status != StatusTransferencia.EM_TRANSITO)
        {
            throw new MovimentacaoInvalidaException("A transferência da bolsa " + bolsa.getId() + " já foi encerrada ("
                    + status + ").");
        }

        bolsa.receberEm(destino.getId(), destino.getNome(), agora.toLocalDate());
        this.status = StatusTransferencia.RECEBIDA;
        this.recebidaEm = agora;
        this.recebidaPor = responsavel;
    }

    // A bolsa foi descartada no caminho: não há mais o que receber.
    public void cancelar()
    {
        this.status = StatusTransferencia.CANCELADA;
    }

    public UUID getId()
    {
        return id;
    }

    public Bolsa getBolsa()
    {
        return bolsa;
    }

    public BancoDeSangue getOrigem()
    {
        return origem;
    }

    public Hospital getDestino()
    {
        return destino;
    }

    public StatusTransferencia getStatus()
    {
        return status;
    }

    public double getDistanciaKm()
    {
        return distanciaKm;
    }

    public int getDuracaoMinutos()
    {
        return duracaoMinutos;
    }

    public FonteDoTrajeto getFonteDoTrajeto()
    {
        return fonteDoTrajeto;
    }

    public OffsetDateTime getDespachadaEm()
    {
        return despachadaEm;
    }

    public OffsetDateTime getChegadaPrevistaEm()
    {
        return chegadaPrevistaEm;
    }

    public OffsetDateTime getRecebidaEm()
    {
        return recebidaEm;
    }

    public Usuario getDespachadaPor()
    {
        return despachadaPor;
    }

    public Usuario getRecebidaPor()
    {
        return recebidaPor;
    }
}

package com.rotavital.distribuicao.negocio.dominio;

import com.rotavital.compartilhado.dominio.PontoDeRede;
import com.rotavital.compartilhado.dominio.PontoDeRedeBase;

// Aresta dirigida do grafo: ida e volta são duas linhas na tabela.
public class Conexao
{
    // Gerado pelo banco (identity).
    private Long id;

    // O campo continua do tipo da interface; targetEntity diz ao JPA qual entidade carregar.
    private PontoDeRede origem;

    private PontoDeRede destino;

    // No banco, as colunas abaixo são numeric; no Java continuam double.
    private double distanciaKm;

    private double tempoEstimadoMin;

    // Exigido pelo Hibernate para criar o objeto ao ler do banco; no código, use o construtor com parâmetros.
    protected Conexao()
    {
    }

    public Conexao(PontoDeRede origem, PontoDeRede destino, 
    double distanciaKm, double tempoEstimadoMin)
    {
        this.origem = origem;
        this.destino = destino;
        this.distanciaKm = distanciaKm;
        this.tempoEstimadoMin = tempoEstimadoMin;
    }

    public PontoDeRede getOrigem()
    {
        return origem;
    }

    public PontoDeRede getDestino()
    {
        return destino;
    }

    public double getDistanciaKm()
    {
        return distanciaKm;
    }

    public double getTempoEstimadoMin()
    {
        return tempoEstimadoMin;
    }

    @Override
    public String toString()
    {
        return origem.getNome() + " -> " + destino.getNome()
        + " (" + distanciaKm + "km, " + tempoEstimadoMin + "min)";
    }
}
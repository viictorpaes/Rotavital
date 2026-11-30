package com.rotavital.estoque.negocio.dominio;

import java.time.LocalDate;

/**
 * Entidade do agregado Bolsa (Parte 2 de SO, seção B.2): uma mudança de status, com o status anterior,
 * o novo, o dia e, quando houver, a requisição que motivou (ex.: R-001 na reserva da HU-11).
 *
 * <p>Tem identidade própria (a sequência dentro da bolsa) e só é criada pela raiz {@link Bolsa}: o
 * construtor é visível só no pacote do domínio. Depois de criada, não muda.
 */
public class Movimentacao
{
    private Long id;
    private int sequencia;
    private StatusBolsa statusAnterior;
    private StatusBolsa statusNovo;
    private LocalDate dia;
    private String requisicaoId;

    // Exigido pelo JPA (mapeamento em META-INF/jpa/estoque.orm.xml).
    protected Movimentacao()
    {
    }

    Movimentacao(int sequencia, StatusBolsa statusAnterior, StatusBolsa statusNovo, LocalDate dia, String requisicaoId)
    {
        this.sequencia = sequencia;
        this.statusAnterior = statusAnterior;
        this.statusNovo = statusNovo;
        this.dia = dia;
        this.requisicaoId = requisicaoId;
    }

    public int getSequencia()
    {
        return sequencia;
    }

    public StatusBolsa getStatusAnterior()
    {
        return statusAnterior;
    }

    public StatusBolsa getStatusNovo()
    {
        return statusNovo;
    }

    public LocalDate getDia()
    {
        return dia;
    }

    public String getRequisicaoId()
    {
        return requisicaoId;
    }

    @Override
    public String toString()
    {
        return "#" + sequencia + " " + statusAnterior + " → " + statusNovo + " em " + dia
                + (requisicaoId == null ? "" : " (" + requisicaoId + ")");
    }
}

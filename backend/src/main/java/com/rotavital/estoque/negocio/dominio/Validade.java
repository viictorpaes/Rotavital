package com.rotavital.estoque.negocio.dominio;

import com.rotavital.compartilhado.dominio.TipoComponente;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Objeto de valor: coleta e vencimento de uma bolsa (invariantes I2 e I4 da Parte 2). O vencimento é
 * depois da coleta e não passa do prazo máximo do componente (hemácias 42 dias, plaquetas 7, plasma 730,
 * crioprecipitado 365). Vencer hoje ainda vale: a bolsa só está vencida a partir do dia seguinte.
 */
public final class Validade
{
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final LocalDate coleta;
    private final LocalDate vencimento;

    public Validade(TipoComponente componente, LocalDate coleta, LocalDate vencimento)
    {
        List<String> problemas = problemas(componente, coleta, vencimento);
        if (!problemas.isEmpty())
        {
            throw new ValorInvalidoException(String.join(" ", problemas));
        }
        this.coleta = coleta;
        this.vencimento = vencimento;
    }

    /** Todas as regras quebradas, sem lançar exceção: o cadastro junta os problemas numa resposta só. */
    public static List<String> problemas(TipoComponente componente, LocalDate coleta, LocalDate vencimento)
    {
        List<String> problemas = new ArrayList<>();
        if (vencimento.isBefore(coleta))
        {
            problemas.add("A data de validade (" + DATA.format(vencimento)
                    + ") não pode ser anterior à data de coleta (" + DATA.format(coleta) + ").");
            return problemas;
        }

        long dias = ChronoUnit.DAYS.between(coleta, vencimento);
        if (dias == 0)
        {
            problemas.add("A data de validade (" + DATA.format(vencimento) + ") precisa ser depois da data de coleta.");
        }
        else if (dias > componente.getPrazoMaximoDias())
        {
            problemas.add("A validade de " + componente + " é de no máximo " + componente.getPrazoMaximoDias()
                    + " dias depois da coleta, e foram informados " + dias + " dias.");
        }
        return problemas;
    }

    public LocalDate coleta()
    {
        return coleta;
    }

    public LocalDate vencimento()
    {
        return vencimento;
    }

    public boolean venceuEm(LocalDate hoje)
    {
        return hoje.isAfter(vencimento);
    }

    public long diasAteVencer(LocalDate hoje)
    {
        return ChronoUnit.DAYS.between(hoje, vencimento);
    }

    @Override
    public boolean equals(Object outro)
    {
        return outro instanceof Validade v && v.coleta.equals(coleta) && v.vencimento.equals(vencimento);
    }

    @Override
    public int hashCode()
    {
        return Objects.hash(coleta, vencimento);
    }

    @Override
    public String toString()
    {
        return DATA.format(coleta) + " → " + DATA.format(vencimento);
    }
}

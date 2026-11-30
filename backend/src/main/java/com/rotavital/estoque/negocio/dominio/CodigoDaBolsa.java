package com.rotavital.estoque.negocio.dominio;

import com.rotavital.compartilhado.dominio.TipoComponente;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Objeto de valor: o código da bolsa (invariante I6). A sigla combina com o componente (CH só para
 * hemácias) e o número fica na faixa de mil do componente (hemácias de CH-1001 a CH-1999).
 */
public final class CodigoDaBolsa
{
    private static final Pattern FORMATO = Pattern.compile("([A-Z]{2})-(\\d{4})");

    private final TipoComponente componente;
    private final int numero;

    private CodigoDaBolsa(TipoComponente componente, int numero)
    {
        this.componente = componente;
        this.numero = numero;
    }

    public static CodigoDaBolsa de(TipoComponente componente, String valor)
    {
        Matcher partes = FORMATO.matcher(valor == null ? "" : valor);
        if (!partes.matches() || !partes.group(1).equals(componente.getSigla())
                || !naFaixa(componente, Integer.parseInt(partes.group(2))))
        {
            throw new ValorInvalidoException("O código " + valor + " não é de " + componente + ": o código de "
                    + componente + " vai de " + formatar(componente, primeiroNumero(componente)) + " a "
                    + formatar(componente, ultimoNumero(componente)) + ".");
        }
        return new CodigoDaBolsa(componente, Integer.parseInt(partes.group(2)));
    }

    public static CodigoDaBolsa primeiro(TipoComponente componente)
    {
        return new CodigoDaBolsa(componente, primeiroNumero(componente));
    }

    public CodigoDaBolsa proximo()
    {
        if (numero == ultimoNumero(componente))
        {
            throw new ValorInvalidoException("Os códigos de " + componente + " acabaram: o último é " + valor() + ".");
        }
        return new CodigoDaBolsa(componente, numero + 1);
    }

    public String valor()
    {
        return formatar(componente, numero);
    }

    public int numero()
    {
        return numero;
    }

    private static boolean naFaixa(TipoComponente componente, int numero)
    {
        return numero >= primeiroNumero(componente) && numero <= ultimoNumero(componente);
    }

    private static int primeiroNumero(TipoComponente componente)
    {
        return componente.getInicioDaFaixaDeIds() + 1;
    }

    private static int ultimoNumero(TipoComponente componente)
    {
        return componente.getInicioDaFaixaDeIds() + 999;
    }

    private static String formatar(TipoComponente componente, int numero)
    {
        return componente.getSigla() + "-" + numero;
    }

    @Override
    public boolean equals(Object outro)
    {
        return outro instanceof CodigoDaBolsa c && c.componente == componente && c.numero == numero;
    }

    @Override
    public int hashCode()
    {
        return Objects.hash(componente, numero);
    }

    @Override
    public String toString()
    {
        return valor();
    }
}

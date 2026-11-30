package com.rotavital.estoque.negocio.dominio;

import java.util.Objects;
import java.util.Optional;

/** Objeto de valor: volume da bolsa em mililitros, maior que zero e no máximo 700 ml (invariante I5). */
public final class Volume
{
    public static final double MAXIMO_ML = 700.0;

    private final double mililitros;

    public Volume(double mililitros)
    {
        problema(mililitros).ifPresent(mensagem -> {
            throw new ValorInvalidoException(mensagem);
        });
        this.mililitros = mililitros;
    }

    public static Optional<String> problema(double mililitros)
    {
        if (mililitros <= 0)
        {
            return Optional.of("O volume (" + mililitros + " ml) precisa ser maior que zero.");
        }
        if (mililitros > MAXIMO_ML)
        {
            return Optional.of("O volume (" + mililitros + " ml) passa do máximo de " + MAXIMO_ML + " ml por bolsa.");
        }
        return Optional.empty();
    }

    public double mililitros()
    {
        return mililitros;
    }

    @Override
    public boolean equals(Object outro)
    {
        return outro instanceof Volume v && Double.compare(v.mililitros, mililitros) == 0;
    }

    @Override
    public int hashCode()
    {
        return Objects.hash(mililitros);
    }

    @Override
    public String toString()
    {
        return mililitros + " ml";
    }
}

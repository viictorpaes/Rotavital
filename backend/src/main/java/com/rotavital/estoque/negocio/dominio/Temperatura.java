package com.rotavital.estoque.negocio.dominio;

import com.rotavital.compartilhado.dominio.TipoComponente;
import java.util.Objects;
import java.util.Optional;

/**
 * Objeto de valor: temperatura de uma bolsa em graus Celsius (invariante I5 da Parte 2).
 * Só aceita o que o sensor mede (−80 °C a 60 °C) e sabe se está na faixa de conservação do componente.
 * Imutável: uma leitura nova é uma Temperatura nova.
 */
public final class Temperatura
{
    public static final double MINIMA_DO_SENSOR = -80.0;
    public static final double MAXIMA_DO_SENSOR = 60.0;

    private final double celsius;

    public Temperatura(double celsius)
    {
        problema(celsius).ifPresent(mensagem -> {
            throw new ValorInvalidoException(mensagem);
        });
        this.celsius = celsius;
    }

    /** O motivo de recusa, sem lançar exceção: o cadastro junta todos os problemas numa resposta só. */
    public static Optional<String> problema(double celsius)
    {
        if (celsius < MINIMA_DO_SENSOR || celsius > MAXIMA_DO_SENSOR)
        {
            return Optional.of("A temperatura (" + celsius + " °C) está fora do que o sensor mede ("
                    + MINIMA_DO_SENSOR + " °C a " + MAXIMA_DO_SENSOR + " °C).");
        }
        return Optional.empty();
    }

    public boolean dentroDaFaixaDe(TipoComponente componente)
    {
        return celsius >= componente.getTemperaturaMinima() && celsius <= componente.getTemperaturaMaxima();
    }

    public double celsius()
    {
        return celsius;
    }

    @Override
    public boolean equals(Object outro)
    {
        return outro instanceof Temperatura t && Double.compare(t.celsius, celsius) == 0;
    }

    @Override
    public int hashCode()
    {
        return Objects.hash(celsius);
    }

    @Override
    public String toString()
    {
        return celsius + " °C";
    }
}

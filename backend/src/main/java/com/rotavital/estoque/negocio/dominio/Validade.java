package com.rotavital.estoque.negocio.dominio;

import com.rotavital.compartilhado.dominio.TipoComponente;
import java.time.LocalDate;
import java.util.List;

/** Esboço do TDD: os testes de ValidadeTest ainda falham. */
public final class Validade
{
    public Validade(TipoComponente componente, LocalDate coleta, LocalDate vencimento)
    {
    }

    public static List<String> problemas(TipoComponente componente, LocalDate coleta, LocalDate vencimento)
    {
        throw new UnsupportedOperationException("ainda não implementado");
    }

    public LocalDate coleta()
    {
        throw new UnsupportedOperationException("ainda não implementado");
    }

    public LocalDate vencimento()
    {
        throw new UnsupportedOperationException("ainda não implementado");
    }

    public boolean venceuEm(LocalDate hoje)
    {
        throw new UnsupportedOperationException("ainda não implementado");
    }

    public long diasAteVencer(LocalDate hoje)
    {
        throw new UnsupportedOperationException("ainda não implementado");
    }
}

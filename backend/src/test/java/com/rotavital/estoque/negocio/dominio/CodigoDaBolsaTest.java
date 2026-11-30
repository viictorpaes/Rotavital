package com.rotavital.estoque.negocio.dominio;

import com.rotavital.compartilhado.dominio.TipoComponente;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

// Objeto de valor CodigoDaBolsa (invariante I6): a sigla combina com o componente e o número fica na faixa dele.
public class CodigoDaBolsaTest
{
    @Test
    public void codigoDeHemaciasNaFaixaEAceito()
    {
        CodigoDaBolsa codigo = CodigoDaBolsa.de(TipoComponente.HEMACIAS, "CH-1042");

        Assertions.assertEquals("CH-1042", codigo.valor());
        Assertions.assertEquals(1042, codigo.numero());
        Assertions.assertEquals("CH-1042", codigo.toString());
    }

    @Test
    public void siglaDeOutroComponenteERecusada()
    {
        ValorInvalidoException erro = Assertions.assertThrows(ValorInvalidoException.class,
                () -> CodigoDaBolsa.de(TipoComponente.HEMACIAS, "PQ-1042"));

        Assertions.assertEquals("O código PQ-1042 não é de HEMACIAS: o código de HEMACIAS vai de CH-1001 a CH-1999.",
                erro.getMessage());
    }

    @Test
    public void numeroForaDaFaixaERecusado()
    {
        Assertions.assertThrows(ValorInvalidoException.class, () -> CodigoDaBolsa.de(TipoComponente.HEMACIAS, "CH-2042"));
        Assertions.assertThrows(ValorInvalidoException.class, () -> CodigoDaBolsa.de(TipoComponente.HEMACIAS, "CH-1000"));
        Assertions.assertThrows(ValorInvalidoException.class, () -> CodigoDaBolsa.de(TipoComponente.HEMACIAS, "CH42"));
    }

    @Test
    public void primeiroEProximoSeguemAFaixaDoComponente()
    {
        Assertions.assertEquals("PQ-3001", CodigoDaBolsa.primeiro(TipoComponente.PLAQUETAS).valor());
        Assertions.assertEquals("CH-1091", CodigoDaBolsa.de(TipoComponente.HEMACIAS, "CH-1090").proximo().valor());
    }

    @Test
    public void depoisDoUltimoDaFaixaNaoHaProximo()
    {
        ValorInvalidoException erro = Assertions.assertThrows(ValorInvalidoException.class,
                () -> CodigoDaBolsa.de(TipoComponente.HEMACIAS, "CH-1999").proximo());

        Assertions.assertEquals("Os códigos de HEMACIAS acabaram: o último é CH-1999.", erro.getMessage());
    }

    @Test
    public void doisCodigosIguaisSaoOMesmoValor()
    {
        Assertions.assertEquals(CodigoDaBolsa.de(TipoComponente.HEMACIAS, "CH-1042"),
                CodigoDaBolsa.de(TipoComponente.HEMACIAS, "CH-1042"));
    }
}

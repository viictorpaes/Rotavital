package com.rotavital.estoque.negocio.dominio;

import com.rotavital.compartilhado.dominio.TipoComponente;
import java.time.LocalDate;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

// Objeto de valor Validade (invariantes I2 e I4): coleta + vencimento, dentro do prazo máximo do componente.
public class ValidadeTest
{
    private static final LocalDate PRIMEIRO_DE_OUTUBRO = LocalDate.of(2026, 10, 1);

    @Test
    public void plaquetaComOitoDiasDeValidadeERecusada()
    {
        ValorInvalidoException erro = Assertions.assertThrows(ValorInvalidoException.class,
                () -> new Validade(TipoComponente.PLAQUETAS, PRIMEIRO_DE_OUTUBRO, LocalDate.of(2026, 10, 9)));

        Assertions.assertEquals("A validade de PLAQUETAS é de no máximo 7 dias depois da coleta, e foram informados 8 dias.",
                erro.getMessage());
    }

    @Test
    public void plaquetaComSeteDiasEstaNoPrazo()
    {
        Validade validade = new Validade(TipoComponente.PLAQUETAS, PRIMEIRO_DE_OUTUBRO, LocalDate.of(2026, 10, 8));

        Assertions.assertEquals(PRIMEIRO_DE_OUTUBRO, validade.coleta());
        Assertions.assertEquals(LocalDate.of(2026, 10, 8), validade.vencimento());
    }

    @Test
    public void vencimentoAntesDaColetaERecusado()
    {
        ValorInvalidoException erro = Assertions.assertThrows(ValorInvalidoException.class,
                () -> new Validade(TipoComponente.HEMACIAS, PRIMEIRO_DE_OUTUBRO, LocalDate.of(2026, 9, 30)));

        Assertions.assertEquals("A data de validade (30/09/2026) não pode ser anterior à data de coleta (01/10/2026).",
                erro.getMessage());
    }

    @Test
    public void vencimentoNoDiaDaColetaERecusado()
    {
        ValorInvalidoException erro = Assertions.assertThrows(ValorInvalidoException.class,
                () -> new Validade(TipoComponente.HEMACIAS, PRIMEIRO_DE_OUTUBRO, PRIMEIRO_DE_OUTUBRO));

        Assertions.assertEquals("A data de validade (01/10/2026) precisa ser depois da data de coleta.", erro.getMessage());
    }

    @Test
    public void venceHojeAindaNaoVenceu()
    {
        Validade validade = new Validade(TipoComponente.HEMACIAS, LocalDate.of(2026, 9, 20), PRIMEIRO_DE_OUTUBRO);

        Assertions.assertFalse(validade.venceuEm(PRIMEIRO_DE_OUTUBRO));
        Assertions.assertTrue(validade.venceuEm(PRIMEIRO_DE_OUTUBRO.plusDays(1)));
        Assertions.assertEquals(0, validade.diasAteVencer(PRIMEIRO_DE_OUTUBRO));
        Assertions.assertEquals(5, validade.diasAteVencer(LocalDate.of(2026, 9, 26)));
    }

    @Test
    public void problemasListaTodasAsRegrasQuebradasSemLancarExcecao()
    {
        Assertions.assertTrue(Validade.problemas(TipoComponente.HEMACIAS, LocalDate.of(2026, 9, 20), PRIMEIRO_DE_OUTUBRO).isEmpty());
        Assertions.assertEquals(1, Validade.problemas(TipoComponente.PLAQUETAS, PRIMEIRO_DE_OUTUBRO, LocalDate.of(2026, 10, 9)).size());
    }

    @Test
    public void duasValidadesComAsMesmasDatasSaoIguais()
    {
        Assertions.assertEquals(new Validade(TipoComponente.HEMACIAS, LocalDate.of(2026, 9, 20), PRIMEIRO_DE_OUTUBRO),
                new Validade(TipoComponente.HEMACIAS, LocalDate.of(2026, 9, 20), PRIMEIRO_DE_OUTUBRO));
    }
}

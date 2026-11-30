package com.rotavital.estoque.negocio.dominio;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

// Objeto de valor MotivoDeDescarte (invariante I7): categoria obrigatória, observação obrigatória em OUTRO.
public class MotivoDeDescarteTest
{
    @Test
    public void motivoComCategoriaEObservacao()
    {
        MotivoDeDescarte motivo = new MotivoDeDescarte(CategoriaDescarte.BOLSA_DANIFICADA, "  Bolsa rompida  ");

        Assertions.assertEquals(CategoriaDescarte.BOLSA_DANIFICADA, motivo.categoria());
        Assertions.assertEquals("Bolsa rompida", motivo.observacao());
    }

    @Test
    public void observacaoEmBrancoViraNula()
    {
        Assertions.assertNull(new MotivoDeDescarte(CategoriaDescarte.VALIDADE_EXPIRADA, "   ").observacao());
    }

    @Test
    public void semCategoriaERecusado()
    {
        ValorInvalidoException erro = Assertions.assertThrows(ValorInvalidoException.class,
                () -> new MotivoDeDescarte(null, "qualquer"));

        Assertions.assertEquals("Escolha o motivo do descarte (categoriaDescarte): "
                + "VALIDADE_EXPIRADA, TEMPERATURA_FORA_DO_PADRAO, BOLSA_DANIFICADA ou OUTRO.", erro.getMessage());
    }

    @Test
    public void outroSemObservacaoERecusado()
    {
        ValorInvalidoException erro = Assertions.assertThrows(ValorInvalidoException.class,
                () -> new MotivoDeDescarte(CategoriaDescarte.OUTRO, null));

        Assertions.assertEquals("Descreva o motivo do descarte quando ele for \"Outro\".", erro.getMessage());
    }

    @Test
    public void observacaoLongaDemaisERecusada()
    {
        ValorInvalidoException erro = Assertions.assertThrows(ValorInvalidoException.class,
                () -> new MotivoDeDescarte(CategoriaDescarte.OUTRO, "x".repeat(501)));

        Assertions.assertEquals("A observação do descarte deve ter no máximo 500 caracteres.", erro.getMessage());
    }
}

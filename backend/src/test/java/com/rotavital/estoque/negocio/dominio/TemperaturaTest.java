package com.rotavital.estoque.negocio.dominio;

import com.rotavital.compartilhado.dominio.TipoComponente;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

// Objeto de valor Temperatura (Parte 3 de SO, invariante I5): só aceita o que o sensor mede (−80 °C a 60 °C)
// e sabe se está na faixa de conservação do componente.
public class TemperaturaTest
{
    @Test
    public void quatroGrausEstaNaFaixaDasHemacias()
    {
        Assertions.assertTrue(new Temperatura(4.0).dentroDaFaixaDe(TipoComponente.HEMACIAS));
    }

    @Test
    public void noveEMeioGrausEstaForaDaFaixaDasHemacias()
    {
        Assertions.assertFalse(new Temperatura(9.5).dentroDaFaixaDe(TipoComponente.HEMACIAS));
    }

    @Test
    public void osLimitesDaFaixaAindaValem()
    {
        Assertions.assertTrue(new Temperatura(2.0).dentroDaFaixaDe(TipoComponente.HEMACIAS));
        Assertions.assertTrue(new Temperatura(6.0).dentroDaFaixaDe(TipoComponente.HEMACIAS));
        Assertions.assertTrue(new Temperatura(-18.0).dentroDaFaixaDe(TipoComponente.PLASMA));
    }

    @Test
    public void temperaturaQueOSensorNaoMedeERecusada()
    {
        ValorInvalidoException erro = Assertions.assertThrows(ValorInvalidoException.class, () -> new Temperatura(75.0));

        Assertions.assertEquals("A temperatura (75.0 °C) está fora do que o sensor mede (-80.0 °C a 60.0 °C).",
                erro.getMessage());
    }

    @Test
    public void problemaDizOMotivoSemLancarExcecao()
    {
        Assertions.assertTrue(Temperatura.problema(4.0).isEmpty());
        Assertions.assertEquals("A temperatura (-90.0 °C) está fora do que o sensor mede (-80.0 °C a 60.0 °C).",
                Temperatura.problema(-90.0).orElseThrow());
    }

    @Test
    public void duasTemperaturasComOMesmoValorSaoIguais()
    {
        Assertions.assertEquals(new Temperatura(4.0), new Temperatura(4.0));
        Assertions.assertEquals(new Temperatura(4.0).hashCode(), new Temperatura(4.0).hashCode());
        Assertions.assertEquals("4.0 °C", new Temperatura(4.0).toString());
    }
}

package com.rotavital.estoque.negocio.dominio;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

// Objeto de valor Volume (invariante I5): maior que zero e no máximo 700 ml por bolsa.
public class VolumeTest
{
    @Test
    public void volumeNormalEAceito()
    {
        Assertions.assertEquals(450.0, new Volume(450.0).mililitros());
        Assertions.assertEquals(700.0, new Volume(700.0).mililitros());
    }

    @Test
    public void volumeAcimaDoMaximoERecusado()
    {
        ValorInvalidoException erro = Assertions.assertThrows(ValorInvalidoException.class, () -> new Volume(800.0));

        Assertions.assertEquals("O volume (800.0 ml) passa do máximo de 700.0 ml por bolsa.", erro.getMessage());
    }

    @Test
    public void volumeZeroOuNegativoERecusado()
    {
        Assertions.assertThrows(ValorInvalidoException.class, () -> new Volume(0.0));
        ValorInvalidoException erro = Assertions.assertThrows(ValorInvalidoException.class, () -> new Volume(-5.0));

        Assertions.assertEquals("O volume (-5.0 ml) precisa ser maior que zero.", erro.getMessage());
    }

    @Test
    public void doisVolumesIguaisSaoOMesmoValor()
    {
        Assertions.assertEquals(new Volume(450.0), new Volume(450.0));
        Assertions.assertNotEquals(new Volume(450.0), new Volume(300.0));
    }
}

package com.rotavital.estoque.negocio.dominio;

import com.rotavital.compartilhado.dominio.TipoComponente;
import com.rotavital.compartilhado.dominio.TipoSanguineo;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

// AV2 (AED) — algoritmo 1: matriz 8 × 8 de compatibilidade ABO/Rh. Os mesmos casos de c/testes_av2.c.
public class MatrizDeCompatibilidadeTest
{
    @ParameterizedTest(name = "{0}: {1} → {2} é compatível")
    @CsvSource({
            "HEMACIAS, O_NEGATIVO, AB_POSITIVO",
            "HEMACIAS, O_NEGATIVO, O_NEGATIVO",
            "HEMACIAS, A_NEGATIVO, AB_NEGATIVO",
            "HEMACIAS, O_POSITIVO, B_POSITIVO",
            "PLAQUETAS, A_NEGATIVO, A_POSITIVO",
            "PLASMA, AB_POSITIVO, O_NEGATIVO",
            "PLASMA, A_POSITIVO, O_NEGATIVO",
            "PLASMA, AB_NEGATIVO, B_POSITIVO",
            "CRIOPRECIPITADO, B_POSITIVO, B_NEGATIVO"
    })
    public void compativeis(TipoComponente componente, TipoSanguineo doador, TipoSanguineo receptor)
    {
        Assertions.assertTrue(MatrizDeCompatibilidade.podeTransfundir(componente, doador, receptor));
    }

    @ParameterizedTest(name = "{0}: {1} → {2} é incompatível")
    @CsvSource({
            "HEMACIAS, A_POSITIVO, B_POSITIVO",
            "HEMACIAS, O_POSITIVO, O_NEGATIVO",
            "HEMACIAS, AB_NEGATIVO, A_NEGATIVO",
            "HEMACIAS, AB_POSITIVO, O_POSITIVO",
            "PLAQUETAS, O_POSITIVO, A_NEGATIVO",
            "PLASMA, O_NEGATIVO, A_POSITIVO",
            "PLASMA, A_POSITIVO, B_POSITIVO",
            "CRIOPRECIPITADO, B_NEGATIVO, AB_POSITIVO"
    })
    public void incompativeis(TipoComponente componente, TipoSanguineo doador, TipoSanguineo receptor)
    {
        Assertions.assertFalse(MatrizDeCompatibilidade.podeTransfundir(componente, doador, receptor));
    }

    // Cada célula da matriz conferida com a regra pelos antígenos: um "sim" a mais ou a menos derruba o teste.
    @ParameterizedTest(name = "matriz de {0} igual à regra dos antígenos")
    @EnumSource(TipoComponente.class)
    public void matrizBateComARegraDosAntigenos(TipoComponente componente)
    {
        for (TipoSanguineo doador : TipoSanguineo.values())
        {
            for (TipoSanguineo receptor : TipoSanguineo.values())
            {
                Assertions.assertEquals(pelaRegra(componente, doador, receptor),
                        MatrizDeCompatibilidade.podeTransfundir(componente, doador, receptor),
                        componente + ": " + doador + " → " + receptor);
            }
        }
    }

    @Test
    public void quantidadeDeCombinacoesDaTabelaTransfusional()
    {
        Assertions.assertEquals(27, contar(TipoComponente.HEMACIAS));
        Assertions.assertEquals(36, contar(TipoComponente.PLASMA));
    }

    private static int contar(TipoComponente componente)
    {
        int sim = 0;
        for (TipoSanguineo doador : TipoSanguineo.values())
        {
            for (TipoSanguineo receptor : TipoSanguineo.values())
            {
                sim += MatrizDeCompatibilidade.podeTransfundir(componente, doador, receptor) ? 1 : 0;
            }
        }
        return sim;
    }

    private static boolean pelaRegra(TipoComponente componente, TipoSanguineo doador, TipoSanguineo receptor)
    {
        return switch (componente)
        {
            case HEMACIAS, PLAQUETAS -> (!doador.temAntigenoA() || receptor.temAntigenoA())
                    && (!doador.temAntigenoB() || receptor.temAntigenoB())
                    && (!doador.isRhPositivo() || receptor.isRhPositivo());
            case PLASMA, CRIOPRECIPITADO -> (!receptor.temAntigenoA() || doador.temAntigenoA())
                    && (!receptor.temAntigenoB() || doador.temAntigenoB());
        };
    }
}

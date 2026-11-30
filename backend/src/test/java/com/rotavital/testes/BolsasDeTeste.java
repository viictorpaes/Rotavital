package com.rotavital.testes;

import java.lang.reflect.Field;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import com.rotavital.estoque.negocio.dominio.Bolsa;
import com.rotavital.estoque.negocio.dominio.CategoriaDescarte;
import com.rotavital.estoque.negocio.dominio.StatusBolsa;

/**
 * Monta bolsas reservadas ou descartadas pelo caminho que o agregado permite (Parte 3 de SO): os
 * antigos reservar() e descartar() sem conferência saíram da Bolsa. A reserva é feita no dia da coleta,
 * quando a bolsa ainda estava na validade, para os testes que precisam de uma bolsa reservada que já venceu.
 */
public final class BolsasDeTeste
{
    private BolsasDeTeste()
    {
    }

    public static Bolsa reservar(Bolsa bolsa)
    {
        bolsa.reservarPara("R-TESTE", bolsa.getDataColeta());
        return bolsa;
    }

    public static Bolsa descartar(Bolsa bolsa)
    {
        bolsa.descartar(CategoriaDescarte.BOLSA_DANIFICADA, null,
                bolsa.getDataColeta().atStartOfDay().atOffset(ZoneOffset.ofHours(-3)));
        return bolsa;
    }

    /**
     * Simula uma linha antiga do banco: bolsa DESCARTADA antes do PI3-243, sem categoria nem data de
     * descarte. Pelo agregado isso não acontece mais, então o teste escreve o status direto, como o JPA
     * faria ao ler a linha.
     */
    public static Bolsa descarteAntigoSemMotivo(Bolsa bolsa)
    {
        try
        {
            Field status = Bolsa.class.getDeclaredField("status");
            status.setAccessible(true);
            status.set(bolsa, StatusBolsa.DESCARTADA);
            return bolsa;
        }
        catch (ReflectiveOperationException e)
        {
            throw new IllegalStateException(e);
        }
    }

    public static OffsetDateTime agora()
    {
        return OffsetDateTime.of(2026, 10, 1, 12, 0, 0, 0, ZoneOffset.ofHours(-3));
    }
}

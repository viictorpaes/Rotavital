package com.rotavital.estoque.negocio.dominio;

import com.rotavital.testes.BolsasDeTeste;

import com.rotavital.compartilhado.dominio.Endereco;
import com.rotavital.compartilhado.dominio.TipoComponente;
import com.rotavital.compartilhado.dominio.TipoSanguineo;
import java.time.LocalDate;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

// Regras da bolsa que precisam continuar valendo depois do mapeamento JPA.
public class BolsaTest
{
    private final LocalDate hoje = LocalDate.of(2026, 10, 1);
    private final BancoDeSangue banco = new BancoDeSangue("BS-01", "Hemope Central",
            new Endereco("Av. Central, 100 - Recife/PE", -8.0578, -34.8829));

    private Bolsa novaBolsa(double temperaturaCelsius)
    {
        return new Bolsa("CH-1042", TipoComponente.HEMACIAS, TipoSanguineo.O_POSITIVO,
                hoje.minusDays(5), hoje.plusDays(30), "LOTE-SIM-0001", 450.0, temperaturaCelsius,
                "R1 · P1 · N1", banco);
    }

    @Test
    public void bolsaNasceDisponivel()
    {
        Bolsa bolsa = novaBolsa(4.0);

        Assertions.assertEquals(StatusBolsa.DISPONIVEL, bolsa.getStatus());
        Assertions.assertTrue(bolsa.estaDisponivel());
        Assertions.assertSame(banco, bolsa.getBancoOrigem());
    }

    @Test
    public void reservarEDescartarMudamOStatus()
    {
        Bolsa reservada = novaBolsa(4.0);
        BolsasDeTeste.reservar(reservada);
        Assertions.assertEquals(StatusBolsa.RESERVADA, reservada.getStatus());
        Assertions.assertFalse(reservada.estaDisponivel());

        Bolsa descartada = novaBolsa(4.0);
        BolsasDeTeste.descartar(descartada);
        Assertions.assertEquals(StatusBolsa.DESCARTADA, descartada.getStatus());
        Assertions.assertFalse(descartada.estaDisponivel());
    }

    @Test
    public void bolsaSoVenceDepoisDaDataDeValidade()
    {
        Bolsa bolsa = novaBolsa(4.0);

        Assertions.assertFalse(bolsa.estaVencida(hoje.plusDays(30)));
        Assertions.assertTrue(bolsa.estaVencida(hoje.plusDays(31)));
    }

    @Test
    public void temperaturaForaDaFaixaDoComponente()
    {
        // Hemácias: faixa de 2 °C a 6 °C.
        Assertions.assertFalse(novaBolsa(4.0).estaForaDaFaixa());
        Assertions.assertTrue(novaBolsa(8.0).estaForaDaFaixa());
    }

    // HU-04 · T4.3 — Só bolsa apta entra na sugestão de lote: disponível, na validade e na faixa.
    @Test
    public void bolsaDisponivelNaValidadeENaFaixaEstaApta()
    {
        Assertions.assertTrue(novaBolsa(4.0).estaAptaParaUso(hoje));
    }

    @Test
    public void bolsaQueVenceHojeAindaEstaApta()
    {
        // A validade é o último dia de uso (a bolsa vence em hoje + 30).
        Assertions.assertTrue(novaBolsa(4.0).estaAptaParaUso(hoje.plusDays(30)));
    }

    @Test
    public void bolsaVencidaNaoEstaApta()
    {
        Assertions.assertFalse(novaBolsa(4.0).estaAptaParaUso(hoje.plusDays(31)));
    }

    @Test
    public void bolsaForaDaFaixaDeTemperaturaNaoEstaApta()
    {
        Assertions.assertFalse(novaBolsa(8.0).estaAptaParaUso(hoje));
    }

    @Test
    public void bolsaReservadaNaoEstaApta()
    {
        Bolsa bolsa = novaBolsa(4.0);
        BolsasDeTeste.reservar(bolsa);

        Assertions.assertFalse(bolsa.estaAptaParaUso(hoje));
    }
}

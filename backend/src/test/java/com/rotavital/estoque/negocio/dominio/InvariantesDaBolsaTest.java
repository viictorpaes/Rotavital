package com.rotavital.estoque.negocio.dominio;

import java.time.LocalDate;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.rotavital.compartilhado.dominio.Endereco;
import com.rotavital.compartilhado.dominio.TipoComponente;
import com.rotavital.compartilhado.dominio.TipoSanguineo;

// Invariantes I4 a I6 na raiz do agregado: a Bolsa não nasce nem é corrigida com dado inválido.
public class InvariantesDaBolsaTest
{
    private static final LocalDate HOJE = LocalDate.of(2026, 10, 1);
    private final BancoDeSangue banco = new BancoDeSangue("BS-01", "Hemope Central", new Endereco("Recife/PE", -8.05, -34.88));

    @Test
    public void naoNasceComValidadeAcimaDoPrazoDoComponente()
    {
        Assertions.assertThrows(ValorInvalidoException.class, () -> new Bolsa("PQ-3012", TipoComponente.PLAQUETAS,
                TipoSanguineo.A_POSITIVO, HOJE, HOJE.plusDays(8), "LOTE-1", 60.0, 22.0, "R1", banco));
    }

    @Test
    public void naoNasceComVolumeOuTemperaturaImpossiveis()
    {
        Assertions.assertThrows(ValorInvalidoException.class, () -> new Bolsa("CH-1042", TipoComponente.HEMACIAS,
                TipoSanguineo.O_NEGATIVO, HOJE, HOJE.plusDays(30), "LOTE-1", 800.0, 4.0, "R1", banco));
        Assertions.assertThrows(ValorInvalidoException.class, () -> new Bolsa("CH-1042", TipoComponente.HEMACIAS,
                TipoSanguineo.O_NEGATIVO, HOJE, HOJE.plusDays(30), "LOTE-1", 450.0, 90.0, "R1", banco));
    }

    @Test
    public void registrarExigeCodigoDoComponenteEBolsaNaValidade()
    {
        Validade validade = new Validade(TipoComponente.HEMACIAS, HOJE.minusDays(5), HOJE.plusDays(30));
        Bolsa bolsa = Bolsa.registrar(CodigoDaBolsa.de(TipoComponente.HEMACIAS, "CH-1042"), TipoComponente.HEMACIAS,
                TipoSanguineo.O_NEGATIVO, validade, "LOTE-1", new Volume(450.0), new Temperatura(4.0), "R1", banco, HOJE);

        Assertions.assertEquals("CH-1042", bolsa.getId());
        Assertions.assertEquals(StatusBolsa.DISPONIVEL, bolsa.getStatus());
        Assertions.assertEquals(validade, bolsa.getValidade());
        Assertions.assertThrows(ValorInvalidoException.class, () -> Bolsa.registrar(
                CodigoDaBolsa.de(TipoComponente.PLAQUETAS, "PQ-3012"), TipoComponente.HEMACIAS, TipoSanguineo.O_NEGATIVO,
                validade, "LOTE-1", new Volume(450.0), new Temperatura(4.0), "R1", banco, HOJE));

        Validade vencida = new Validade(TipoComponente.HEMACIAS, HOJE.minusDays(40), HOJE.minusDays(1));
        ValorInvalidoException erro = Assertions.assertThrows(ValorInvalidoException.class, () -> Bolsa.registrar(
                CodigoDaBolsa.de(TipoComponente.HEMACIAS, "CH-1043"), TipoComponente.HEMACIAS, TipoSanguineo.O_NEGATIVO,
                vencida, "LOTE-2", new Volume(450.0), new Temperatura(4.0), "R1", banco, HOJE));
        Assertions.assertEquals("A bolsa venceu em 30/09/2026 e não pode entrar no estoque.", erro.getMessage());
    }

    @Test
    public void correcaoPassaPelosMesmosObjetosDeValor()
    {
        Bolsa bolsa = new Bolsa("CH-1042", TipoComponente.HEMACIAS, TipoSanguineo.O_NEGATIVO, HOJE.minusDays(5),
                HOJE.plusDays(30), "LOTE-1", 450.0, 4.0, "R1", banco);

        Assertions.assertThrows(ValorInvalidoException.class, () -> bolsa.corrigirCadastro(TipoSanguineo.O_NEGATIVO,
                HOJE.minusDays(5), HOJE.plusDays(30), "LOTE-1", 1000.0, 4.0, "R1"));
        Assertions.assertEquals(450.0, bolsa.getVolumeMl(), "Correção recusada não muda nada.");
    }
}

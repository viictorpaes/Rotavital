package com.rotavital.estoque.negocio.dominio;

import java.time.LocalDate;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rotavital.compartilhado.dominio.Endereco;
import com.rotavital.compartilhado.dominio.TipoComponente;
import com.rotavital.compartilhado.dominio.TipoSanguineo;

// HU-11 — Reserva só de bolsa apta (invariante I3), no próprio agregado: sem Spring e sem banco.
// Os critérios de aceite CA1 a CA5 de docs/arquitetura_SO/B-modelo-tatico.md, um teste para cada.
public class ReservaDaBolsaTest
{
    private static final LocalDate HOJE = LocalDate.of(2026, 10, 1);

    private BancoDeSangue banco;

    @BeforeEach
    public void criarBanco()
    {
        banco = new BancoDeSangue("BS-01", "Hemope Central", new Endereco("Recife/PE", -8.05, -34.88));
    }

    private Bolsa hemacias(String codigo, TipoSanguineo tipo, LocalDate validade, double temperatura)
    {
        return new Bolsa(codigo, TipoComponente.HEMACIAS, tipo, validade.minusDays(30), validade,
                "LOTE-" + codigo, 450.0, temperatura, "R1", banco);
    }

    @Test
    public void ca1BolsaAptaFicaReservadaEAMovimentacaoGuardaARequisicao()
    {
        Bolsa bolsa = hemacias("CH-1042", TipoSanguineo.O_NEGATIVO, LocalDate.of(2026, 10, 20), 4.0);

        bolsa.reservarPara("R-001", HOJE);

        Assertions.assertEquals(StatusBolsa.RESERVADA, bolsa.getStatus());
        Movimentacao movimentacao = bolsa.ultimaMovimentacao().orElseThrow();
        Assertions.assertEquals("R-001", movimentacao.getRequisicaoId());
        Assertions.assertEquals(StatusBolsa.DISPONIVEL, movimentacao.getStatusAnterior());
        Assertions.assertEquals(StatusBolsa.RESERVADA, movimentacao.getStatusNovo());
        Assertions.assertEquals(HOJE, movimentacao.getDia());
        Assertions.assertEquals(1, movimentacao.getSequencia());
    }

    @Test
    public void ca2BolsaQueVenceHojeAindaPodeSerReservada()
    {
        Bolsa bolsa = hemacias("CH-1050", TipoSanguineo.O_NEGATIVO, HOJE, 4.0);

        bolsa.reservarPara("R-001", HOJE);

        Assertions.assertEquals(StatusBolsa.RESERVADA, bolsa.getStatus());
    }

    @Test
    public void ca3BolsaVencidaERecusadaEContinuaDisponivel()
    {
        Bolsa bolsa = hemacias("CH-1090", TipoSanguineo.B_NEGATIVO, LocalDate.of(2026, 9, 30), 4.0);

        MovimentacaoInvalidaException erro = Assertions.assertThrows(MovimentacaoInvalidaException.class,
                () -> bolsa.reservarPara("R-001", HOJE));

        Assertions.assertEquals("A bolsa CH-1090 venceu em 30/09/2026 e só pode ser descartada.", erro.getMessage());
        Assertions.assertEquals(StatusBolsa.DISPONIVEL, bolsa.getStatus());
        Assertions.assertTrue(bolsa.getMovimentacoes().isEmpty());
    }

    @Test
    public void ca4BolsaForaDaFaixaDeTemperaturaERecusadaEContinuaDisponivel()
    {
        Bolsa bolsa = hemacias("CH-1077", TipoSanguineo.A_POSITIVO, LocalDate.of(2026, 10, 25), 9.5);

        MovimentacaoInvalidaException erro = Assertions.assertThrows(MovimentacaoInvalidaException.class,
                () -> bolsa.reservarPara("R-001", HOJE));

        Assertions.assertEquals("A bolsa CH-1077 está a 9.5 °C, fora da faixa de 2.0 °C a 6.0 °C do componente "
                + "HEMACIAS, e não pode ser reservada.", erro.getMessage());
        Assertions.assertEquals(StatusBolsa.DISPONIVEL, bolsa.getStatus());
    }

    @Test
    public void ca5BolsaQueNaoEstaDisponivelERecusadaPelaTransicao()
    {
        Bolsa bolsa = hemacias("CH-1043", TipoSanguineo.O_NEGATIVO, LocalDate.of(2026, 10, 21), 4.0);
        bolsa.reservarPara("R-000", HOJE);
        bolsa.alterarStatus(StatusBolsa.UTILIZADA, HOJE);

        MovimentacaoInvalidaException erro = Assertions.assertThrows(MovimentacaoInvalidaException.class,
                () -> bolsa.reservarPara("R-001", HOJE));

        Assertions.assertEquals("A bolsa CH-1043 está UTILIZADA e não pode passar para RESERVADA.", erro.getMessage());
        Assertions.assertEquals(StatusBolsa.UTILIZADA, bolsa.getStatus());
        Assertions.assertEquals(2, bolsa.getMovimentacoes().size());
    }

    @Test
    public void reservaPeloPatchDeStatusTambemConfereATemperatura()
    {
        // A porta antiga (PATCH de status, HU-08) não pode virar porta dos fundos da I3.
        Bolsa bolsa = hemacias("CH-1077", TipoSanguineo.A_POSITIVO, LocalDate.of(2026, 10, 25), 9.5);

        Assertions.assertThrows(MovimentacaoInvalidaException.class,
                () -> bolsa.alterarStatus(StatusBolsa.RESERVADA, HOJE));
        Assertions.assertEquals(StatusBolsa.DISPONIVEL, bolsa.getStatus());
    }

    @Test
    public void cadaMudancaDeStatusViraUmaMovimentacaoNaOrdem()
    {
        Bolsa bolsa = hemacias("CH-1042", TipoSanguineo.O_NEGATIVO, LocalDate.of(2026, 10, 20), 4.0);

        bolsa.reservarPara("R-001", HOJE);
        bolsa.alterarStatus(StatusBolsa.EM_TRANSITO, HOJE);
        bolsa.alterarStatus(StatusBolsa.ENTREGUE, HOJE.plusDays(1));

        Assertions.assertEquals(3, bolsa.getMovimentacoes().size());
        Assertions.assertEquals(StatusBolsa.ENTREGUE, bolsa.ultimaMovimentacao().orElseThrow().getStatusNovo());
        Assertions.assertEquals(3, bolsa.ultimaMovimentacao().orElseThrow().getSequencia());
        Assertions.assertThrows(UnsupportedOperationException.class, () -> bolsa.getMovimentacoes().clear(),
                "O histórico só muda pela raiz.");
    }
}

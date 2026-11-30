package com.rotavital.estoque.negocio.dominio;

import com.rotavital.testes.BolsasDeTeste;

import com.rotavital.compartilhado.dominio.Endereco;
import com.rotavital.compartilhado.dominio.TipoComponente;
import com.rotavital.compartilhado.dominio.TipoSanguineo;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

// AV2 (AED) — algoritmo 3: índice hash por (tipo sanguíneo, componente). Mesmos casos do teste 6 em C.
public class IndiceDeEstoqueTest
{
    private static final LocalDate HOJE = LocalDate.of(2026, 11, 29);

    private final BancoDeSangue banco = new BancoDeSangue("BS-01", "Hemope", new Endereco("Recife/PE", -8.05, -34.88));

    // Coleta dentro do prazo do componente (invariante I4): a Bolsa recusa validade longa demais.
    private static LocalDate coletaPara(TipoComponente componente, LocalDate validade)
    {
        return validade.minusDays(Math.min(componente.getPrazoMaximoDias(), 30));
    }

    private Bolsa bolsa(String id, TipoComponente componente, TipoSanguineo tipo, String validade)
    {
        // Temperatura no meio da faixa ideal de cada componente.
        double temperatura = switch (componente)
        {
            case HEMACIAS -> 4.0;
            case PLAQUETAS -> 22.0;
            case PLASMA, CRIOPRECIPITADO -> -25.0;
        };
        return new Bolsa(id, componente, tipo, coletaPara(componente, LocalDate.parse(validade)), LocalDate.parse(validade),
                "LOTE-" + id, 450.0, temperatura, "R1", banco);
    }

    private static List<String> ids(List<Bolsa> bolsas)
    {
        return bolsas.stream().map(Bolsa::getId).toList();
    }

    @Test
    public void indiceVazioNaoTemChaveNemBolsaCompativel()
    {
        IndiceDeEstoque indice = new IndiceDeEstoque();

        Assertions.assertEquals(IndiceDeEstoque.CAPACIDADE_PADRAO, indice.capacidade());
        Assertions.assertTrue(indice.buscar(TipoSanguineo.O_NEGATIVO, TipoComponente.HEMACIAS).isEmpty());
        Assertions.assertTrue(indice.melhorCompativel(TipoComponente.HEMACIAS, TipoSanguineo.A_POSITIVO, HOJE).isEmpty());
        Assertions.assertEquals(0.0, indice.fatorDeCarga());
    }

    @Test
    public void capacidadePadraoNaoTemColisaoEntreAs32Chaves()
    {
        long baldesUsados = java.util.Arrays.stream(TipoSanguineo.values())
                .flatMap(t -> java.util.Arrays.stream(TipoComponente.values())
                        .map(c -> IndiceDeEstoque.hash(t, c, IndiceDeEstoque.CAPACIDADE_PADRAO)))
                .distinct().count();
        Assertions.assertEquals(32, baldesUsados);
    }

    @Test
    public void insereBuscaEmFefoESeparaChavesQueColidem()
    {
        // Capacidade 5 de propósito: (O-, PLAQUETAS) e (A-, PLASMA) caem no balde 0.
        IndiceDeEstoque indice = new IndiceDeEstoque(5);
        Assertions.assertEquals(IndiceDeEstoque.hash(TipoSanguineo.O_NEGATIVO, TipoComponente.PLAQUETAS, 5),
                IndiceDeEstoque.hash(TipoSanguineo.A_NEGATIVO, TipoComponente.PLASMA, 5));

        indice.inserir(bolsa("CH-10", TipoComponente.HEMACIAS, TipoSanguineo.O_POSITIVO, "2026-12-15"));
        indice.inserir(bolsa("CH-11", TipoComponente.HEMACIAS, TipoSanguineo.O_POSITIVO, "2026-12-05"));
        indice.inserir(bolsa("PL-20", TipoComponente.PLASMA, TipoSanguineo.A_POSITIVO, "2027-05-01"));
        indice.inserir(bolsa("PQ-30", TipoComponente.PLAQUETAS, TipoSanguineo.O_NEGATIVO, "2026-12-02"));
        indice.inserir(bolsa("PL-21", TipoComponente.PLASMA, TipoSanguineo.A_NEGATIVO, "2027-03-01"));
        indice.inserir(bolsa("CH-12", TipoComponente.HEMACIAS, TipoSanguineo.B_POSITIVO, "2026-12-20"));

        Assertions.assertEquals(6, indice.totalDeBolsas());
        Assertions.assertEquals(5, indice.chaves());
        Assertions.assertEquals(1.0, indice.fatorDeCarga());
        Assertions.assertEquals(List.of("CH-11", "CH-10"), ids(indice.buscar(TipoSanguineo.O_POSITIVO, TipoComponente.HEMACIAS)));
        Assertions.assertEquals(List.of("PQ-30"), ids(indice.buscar(TipoSanguineo.O_NEGATIVO, TipoComponente.PLAQUETAS)));
        Assertions.assertEquals(List.of("PL-21"), ids(indice.buscar(TipoSanguineo.A_NEGATIVO, TipoComponente.PLASMA)));
        Assertions.assertEquals(1, indice.quantidade(TipoSanguineo.A_NEGATIVO, TipoComponente.PLASMA));
    }

    @Test
    public void melhorCompativelUsaAMatrizEAValidadeMaisProxima()
    {
        IndiceDeEstoque indice = new IndiceDeEstoque(5);
        indice.inserir(bolsa("CH-10", TipoComponente.HEMACIAS, TipoSanguineo.O_POSITIVO, "2026-12-15"));
        indice.inserir(bolsa("CH-11", TipoComponente.HEMACIAS, TipoSanguineo.O_POSITIVO, "2026-12-05"));
        indice.inserir(bolsa("CH-12", TipoComponente.HEMACIAS, TipoSanguineo.B_POSITIVO, "2026-12-20"));
        indice.inserir(bolsa("PL-20", TipoComponente.PLASMA, TipoSanguineo.A_POSITIVO, "2027-05-01"));
        indice.inserir(bolsa("PL-21", TipoComponente.PLASMA, TipoSanguineo.A_NEGATIVO, "2027-03-01"));

        // AB+ aceita O+ e B+: vence a de validade mais próxima.
        Assertions.assertEquals("CH-11",
                indice.melhorCompativel(TipoComponente.HEMACIAS, TipoSanguineo.AB_POSITIVO, HOJE).orElseThrow().getId());
        // A- não aceita O+ nem B+.
        Assertions.assertTrue(indice.melhorCompativel(TipoComponente.HEMACIAS, TipoSanguineo.A_NEGATIVO, HOJE).isEmpty());
        // Plasma para O-: A+ e A- servem (regra invertida); vence PL-21.
        Assertions.assertEquals("PL-21",
                indice.melhorCompativel(TipoComponente.PLASMA, TipoSanguineo.O_NEGATIVO, HOJE).orElseThrow().getId());
    }

    @Test
    public void empateDeValidadePrefereOMesmoTipoDoReceptor()
    {
        IndiceDeEstoque indice = new IndiceDeEstoque();
        indice.inserir(bolsa("CH-01", TipoComponente.HEMACIAS, TipoSanguineo.O_NEGATIVO, "2026-12-05"));
        indice.inserir(bolsa("CH-99", TipoComponente.HEMACIAS, TipoSanguineo.A_POSITIVO, "2026-12-05"));

        // Mesmo dia: poupa o O-, que serve a todos.
        Assertions.assertEquals("CH-99",
                indice.melhorCompativel(TipoComponente.HEMACIAS, TipoSanguineo.A_POSITIVO, HOJE).orElseThrow().getId());
    }

    @Test
    public void removeEPulaVencidaForaDaFaixaEReservada()
    {
        IndiceDeEstoque indice = new IndiceDeEstoque();
        Bolsa ch11 = bolsa("CH-11", TipoComponente.HEMACIAS, TipoSanguineo.O_POSITIVO, "2026-12-05");
        Bolsa ch10 = bolsa("CH-10", TipoComponente.HEMACIAS, TipoSanguineo.O_POSITIVO, "2026-12-15");
        Bolsa vencida = bolsa("CH-09", TipoComponente.HEMACIAS, TipoSanguineo.O_POSITIVO, "2026-11-20");
        Bolsa quente = new Bolsa("CH-08", TipoComponente.HEMACIAS, TipoSanguineo.O_POSITIVO,
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 1), "LOTE", 450.0, 9.5, "R1", banco);
        Bolsa reservada = bolsa("CH-07", TipoComponente.HEMACIAS, TipoSanguineo.O_POSITIVO, "2026-12-02");
        BolsasDeTeste.reservar(reservada);
        List.of(ch11, ch10, vencida, quente, reservada).forEach(indice::inserir);

        Assertions.assertSame(ch11, indice.melhorCompativel(TipoComponente.HEMACIAS, TipoSanguineo.O_POSITIVO, HOJE).orElseThrow());

        Assertions.assertTrue(indice.remover(ch11));
        Assertions.assertFalse(indice.remover(ch11));
        Assertions.assertSame(ch10, indice.melhorCompativel(TipoComponente.HEMACIAS, TipoSanguineo.O_POSITIVO, HOJE).orElseThrow());
        Assertions.assertEquals(4, indice.totalDeBolsas());
    }

    @Test
    public void montadoPeloEstoqueSoGuardaBolsasDisponiveis()
    {
        Bolsa disponivel = bolsa("CH-1", TipoComponente.HEMACIAS, TipoSanguineo.O_POSITIVO, "2026-12-05");
        Bolsa descartada = bolsa("CH-2", TipoComponente.HEMACIAS, TipoSanguineo.O_POSITIVO, "2026-12-01");
        BolsasDeTeste.descartar(descartada);

        IndiceDeEstoque indice = IndiceDeEstoque.das(List.of(disponivel, descartada));

        Assertions.assertEquals(List.of("CH-1"), ids(indice.buscar(TipoSanguineo.O_POSITIVO, TipoComponente.HEMACIAS)));
    }
}

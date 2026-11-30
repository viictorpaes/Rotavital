package com.rotavital.estoque.negocio.dominio;

import com.rotavital.compartilhado.dominio.Endereco;
import com.rotavital.compartilhado.dominio.TipoComponente;
import com.rotavital.compartilhado.dominio.TipoSanguineo;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

// AV2 (AED) — algoritmo 2: inserção ordenada por validade (FEFO). Mesmos casos do teste 5 em C.
public class ListaOrdenadaPorValidadeTest
{
    private final BancoDeSangue banco = new BancoDeSangue("BS-01", "Hemope", new Endereco("Recife/PE", -8.05, -34.88));

    private BolsaHemocomponente bolsa(String id, String validade)
    {
        return new BolsaHemocomponente(id, TipoComponente.HEMACIAS, TipoSanguineo.O_POSITIVO,
                LocalDate.of(2026, 11, 1), LocalDate.parse(validade), "LOTE-" + id, 450.0, 4.0, "R1", banco);
    }

    private static List<String> ids(ListaOrdenadaPorValidade lista)
    {
        return lista.listar().stream().map(BolsaHemocomponente::getId).toList();
    }

    @Test
    public void insereNoInicioNoMeioENoFimMantendoAOrdemFefo()
    {
        ListaOrdenadaPorValidade lista = new ListaOrdenadaPorValidade();
        lista.inserir(bolsa("CH-2", "2026-12-10"));
        lista.inserir(bolsa("CH-1", "2026-12-01")); // início
        lista.inserir(bolsa("CH-4", "2026-12-31")); // fim
        lista.inserir(bolsa("CH-3", "2026-12-20")); // meio

        Assertions.assertEquals(List.of("CH-1", "CH-2", "CH-3", "CH-4"), ids(lista));
        Assertions.assertEquals(4, lista.tamanho());
    }

    @Test
    public void mesmaValidadeDesempataPeloId()
    {
        ListaOrdenadaPorValidade lista = new ListaOrdenadaPorValidade();
        lista.inserir(bolsa("CH-2", "2026-12-10"));
        lista.inserir(bolsa("CH-0", "2026-12-10"));
        lista.inserir(bolsa("CH-1", "2026-12-01"));

        Assertions.assertEquals(List.of("CH-1", "CH-0", "CH-2"), ids(lista));
    }

    @Test
    public void removeAMesmaBolsaEPrimeiraRespeitaOFiltro()
    {
        ListaOrdenadaPorValidade lista = new ListaOrdenadaPorValidade();
        BolsaHemocomponente primeira = bolsa("CH-1", "2026-12-01");
        BolsaHemocomponente segunda = bolsa("CH-2", "2026-12-10");
        lista.inserir(segunda);
        lista.inserir(primeira);

        Assertions.assertSame(primeira, lista.primeira(b -> true).orElseThrow());
        primeira.reservar();
        Assertions.assertSame(segunda, lista.primeira(BolsaHemocomponente::estaDisponivel).orElseThrow());

        Assertions.assertTrue(lista.remover(primeira));
        Assertions.assertFalse(lista.remover(primeira));
        Assertions.assertEquals(List.of("CH-2"), ids(lista));
        Assertions.assertTrue(lista.remover(segunda));
        Assertions.assertTrue(lista.estaVazia());
        Assertions.assertTrue(lista.primeira(b -> true).isEmpty());
    }
}

package com.rotavital.estoque.negocio.dominio;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Algoritmo 2 da AV2 (AED): priorização FEFO por inserção ordenada.
 *
 * Lista simplesmente encadeada de bolsas que já recebe cada bolsa na posição certa, da que vence
 * primeiro para a que vence por último. Na mesma validade, o menor id vem antes. É a tradução de
 * {@code lista_estoque_inserir_fefo} ({@code c/lista_estoque.c}): os nós e o ponteiro
 * {@code proximo} são os mesmos, só que a memória é do coletor de lixo e não de malloc/free.
 */
public class ListaOrdenadaPorValidade
{
    /** Critério FEFO, igual a {@code lista_estoque_comparar_fefo} em C: validade e, no empate, id. */
    public static final Comparator<BolsaHemocomponente> ORDEM_FEFO = Comparator
            .comparing(BolsaHemocomponente::getDataValidade)
            .thenComparing(BolsaHemocomponente::getId);

    private static final class No
    {
        private final BolsaHemocomponente bolsa;
        private No proximo;

        private No(BolsaHemocomponente bolsa)
        {
            this.bolsa = bolsa;
        }
    }

    private No inicio;
    private int tamanho;

    /** Insere já na posição FEFO. O(n): no pior caso anda até o fim da lista. */
    public void inserir(BolsaHemocomponente bolsa)
    {
        No novo = new No(bolsa);

        // Anda até o primeiro nó que vence DEPOIS da bolsa nova; ela entra antes dele.
        No anterior = null;
        No atual = inicio;
        while (atual != null && ORDEM_FEFO.compare(atual.bolsa, bolsa) < 0)
        {
            anterior = atual;
            atual = atual.proximo;
        }

        novo.proximo = atual;
        if (anterior == null)
        {
            inicio = novo;          // Vence antes de todas: vira o início
        }
        else
        {
            anterior.proximo = novo; // Meio ou fim
        }
        tamanho++;
    }

    /** Tira a bolsa (a mesma instância) da lista. O(n). */
    public boolean remover(BolsaHemocomponente bolsa)
    {
        No anterior = null;
        No atual = inicio;
        while (atual != null && atual.bolsa != bolsa)
        {
            anterior = atual;
            atual = atual.proximo;
        }
        if (atual == null)
        {
            return false;
        }

        if (anterior == null)
        {
            inicio = atual.proximo;
        }
        else
        {
            anterior.proximo = atual.proximo;
        }
        tamanho--;
        return true;
    }

    /** A primeira bolsa que satisfaz o filtro, andando do início (a de validade mais próxima). */
    public Optional<BolsaHemocomponente> primeira(java.util.function.Predicate<BolsaHemocomponente> filtro)
    {
        for (No no = inicio; no != null; no = no.proximo)
        {
            if (filtro.test(no.bolsa))
            {
                return Optional.of(no.bolsa);
            }
        }
        return Optional.empty();
    }

    /** As bolsas na ordem FEFO. */
    public List<BolsaHemocomponente> listar()
    {
        List<BolsaHemocomponente> bolsas = new ArrayList<>(tamanho);
        for (No no = inicio; no != null; no = no.proximo)
        {
            bolsas.add(no.bolsa);
        }
        return bolsas;
    }

    public int tamanho()
    {
        return tamanho;
    }

    public boolean estaVazia()
    {
        return inicio == null;
    }
}

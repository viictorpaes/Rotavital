package com.rotavital.estoque.negocio.dominio;

import com.rotavital.compartilhado.dominio.TipoComponente;
import com.rotavital.compartilhado.dominio.TipoSanguineo;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Algoritmo 3 da AV2 (AED): índice do estoque por tabela hash.
 *
 * Indexa as bolsas disponíveis pela chave (tipo sanguíneo, componente). As colisões são tratadas
 * por encadeamento: cada balde é uma lista de {@link Entrada}, uma por chave, e cada entrada guarda
 * as bolsas da chave numa {@link ListaOrdenadaPorValidade} (FEFO). É a tradução de
 * {@code c/indice_hash.c}, com a mesma função de hash e a mesma capacidade padrão.
 *
 * A tabela foi escrita à mão, e não com {@code java.util.HashMap}, para a correspondência com o C
 * ficar linha a linha: baldes, cadeia de colisões e inserção ordenada são os mesmos.
 */
public class IndiceDeEstoque
{
    /** 8 tipos × 4 componentes = 32 chaves; 43 é o primeiro primo com fator de carga ≤ 32/43 ≈ 0,74. */
    public static final int CAPACIDADE_PADRAO = 43;

    private static final int NUM_COMPONENTES = TipoComponente.values().length;

    private static final class Entrada
    {
        private final TipoSanguineo tipoSanguineo;
        private final TipoComponente componente;
        private final ListaOrdenadaPorValidade bolsas = new ListaOrdenadaPorValidade();
        private Entrada proxima; // Próxima entrada do mesmo balde (colisão)

        private Entrada(TipoSanguineo tipoSanguineo, TipoComponente componente)
        {
            this.tipoSanguineo = tipoSanguineo;
            this.componente = componente;
        }
    }

    private final Entrada[] baldes;
    private int chaves;
    private int totalDeBolsas;

    public IndiceDeEstoque()
    {
        this(CAPACIDADE_PADRAO);
    }

    public IndiceDeEstoque(int capacidade)
    {
        if (capacidade < 1)
        {
            throw new IllegalArgumentException("A capacidade do índice deve ser de pelo menos 1 balde.");
        }
        this.baldes = new Entrada[capacidade];
    }

    /** Monta o índice com as bolsas DISPONÍVEIS da coleção (as outras não podem ser alocadas). */
    public static IndiceDeEstoque das(Iterable<BolsaHemocomponente> bolsas)
    {
        IndiceDeEstoque indice = new IndiceDeEstoque();
        for (BolsaHemocomponente bolsa : bolsas)
        {
            if (bolsa.estaDisponivel())
            {
                indice.inserir(bolsa);
            }
        }
        return indice;
    }

    /** (tipo × 4 + componente) mod capacidade: o produto dá um número único de 0 a 31 para o par. */
    public static int hash(TipoSanguineo tipo, TipoComponente componente, int capacidade)
    {
        int chave = tipo.ordinal() * NUM_COMPONENTES + componente.ordinal();
        return chave % capacidade;
    }

    private Entrada procurarEntrada(TipoSanguineo tipo, TipoComponente componente)
    {
        Entrada entrada = baldes[hash(tipo, componente, baldes.length)];
        while (entrada != null)
        {
            if (entrada.tipoSanguineo == tipo && entrada.componente == componente)
            {
                return entrada;
            }
            entrada = entrada.proxima;
        }
        return null;
    }

    /** Insere a bolsa na entrada da sua chave, já na posição FEFO. Média O(1 + α + k). */
    public void inserir(BolsaHemocomponente bolsa)
    {
        Entrada entrada = procurarEntrada(bolsa.getTipoSanguineo(), bolsa.getTipoComponente());
        if (entrada == null)
        {
            // Chave nova: cria a entrada na frente da cadeia do balde.
            int balde = hash(bolsa.getTipoSanguineo(), bolsa.getTipoComponente(), baldes.length);
            entrada = new Entrada(bolsa.getTipoSanguineo(), bolsa.getTipoComponente());
            entrada.proxima = baldes[balde];
            baldes[balde] = entrada;
            chaves++;
        }
        entrada.bolsas.inserir(bolsa);
        totalDeBolsas++;
    }

    /** Tira a bolsa do índice (quando sai do estoque ou é reservada). */
    public boolean remover(BolsaHemocomponente bolsa)
    {
        Entrada entrada = procurarEntrada(bolsa.getTipoSanguineo(), bolsa.getTipoComponente());
        if (entrada == null || !entrada.bolsas.remover(bolsa))
        {
            return false;
        }
        totalDeBolsas--;
        return true;
    }

    /** As bolsas da chave, em ordem FEFO (vazia se a chave não existir). */
    public List<BolsaHemocomponente> buscar(TipoSanguineo tipo, TipoComponente componente)
    {
        Entrada entrada = procurarEntrada(tipo, componente);
        return entrada == null ? List.of() : entrada.bolsas.listar();
    }

    public int quantidade(TipoSanguineo tipo, TipoComponente componente)
    {
        Entrada entrada = procurarEntrada(tipo, componente);
        return entrada == null ? 0 : entrada.bolsas.tamanho();
    }

    /**
     * Integração dos algoritmos 1 + 2 + 3: entre os doadores que a matriz aceita para o receptor,
     * a bolsa disponível de validade mais próxima, sem as vencidas em {@code hoje}. No empate de
     * validade, o mesmo tipo do receptor (poupa o O-) e depois o menor id. Igual a
     * {@code indice_melhor_compativel} em C.
     */
    public Optional<BolsaHemocomponente> melhorCompativel(TipoComponente componente, TipoSanguineo receptor,
            LocalDate hoje)
    {
        BolsaHemocomponente melhor = null;

        // No máximo 8 consultas ao índice, uma por tipo de doador aceito pela matriz.
        for (TipoSanguineo doador : TipoSanguineo.values())
        {
            if (!MatrizDeCompatibilidade.podeTransfundir(componente, doador, receptor))
            {
                continue;
            }

            Entrada entrada = procurarEntrada(doador, componente);
            if (entrada == null)
            {
                continue;
            }

            // A lista da entrada já está em FEFO: a primeira apta é a melhor deste tipo.
            Optional<BolsaHemocomponente> candidata = entrada.bolsas.primeira(b -> b.estaAptaParaUso(hoje));
            if (candidata.isPresent() && (melhor == null || ganhaDe(candidata.get(), melhor, receptor)))
            {
                melhor = candidata.get();
            }
        }

        return Optional.ofNullable(melhor);
    }

    private static boolean ganhaDe(BolsaHemocomponente candidata, BolsaHemocomponente melhor, TipoSanguineo receptor)
    {
        int porValidade = candidata.getDataValidade().compareTo(melhor.getDataValidade());
        if (porValidade != 0)
        {
            return porValidade < 0;
        }
        boolean candidataMesmoTipo = candidata.getTipoSanguineo() == receptor;
        boolean melhorMesmoTipo = melhor.getTipoSanguineo() == receptor;
        if (candidataMesmoTipo != melhorMesmoTipo)
        {
            return candidataMesmoTipo;
        }
        return candidata.getId().compareTo(melhor.getId()) < 0;
    }

    public double fatorDeCarga()
    {
        return (double) chaves / baldes.length;
    }

    public int capacidade()
    {
        return baldes.length;
    }

    public int chaves()
    {
        return chaves;
    }

    public int totalDeBolsas()
    {
        return totalDeBolsas;
    }
}

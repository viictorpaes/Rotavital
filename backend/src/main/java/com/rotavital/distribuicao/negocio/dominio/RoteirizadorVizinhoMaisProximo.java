package com.rotavital.distribuicao.negocio.dominio;

import com.rotavital.compartilhado.dominio.PontoDeRede;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

/**
 * Algoritmo 4 da AV2 (AED): rota de entrega pelo vizinho mais próximo.
 *
 * Parte do hemocentro e, a cada passo, vai para o destino ainda não visitado que está mais perto
 * PELA REDE. A rede vira uma matriz de adjacência n × n (km e minutos); como nem todo par de pontos
 * tem ligação direta, a distância de cada passo vem de uma busca de menor caminho (Dijkstra com
 * vetor) a partir do ponto atual. Destinos sem caminho ficam em {@code inalcancaveis}.
 *
 * É a tradução de {@code rota_vizinho_mais_proximo} ({@code c/rota_vizinho.c}): mesma matriz, mesmo
 * Dijkstra O(n²) e mesma escolha gulosa. O Java soma também o tempo estimado de cada trecho.
 */
public class RoteirizadorVizinhoMaisProximo
{
    private static final double INFINITO = Double.POSITIVE_INFINITY;

    private final List<String> ids = new ArrayList<>();
    private final double[][] distancias;
    private final double[][] tempos;

    /** Monta a matriz de adjacência com os pontos e as conexões da rede (já carregada do banco). */
    public RoteirizadorVizinhoMaisProximo(RedeDistribuicao rede)
    {
        for (PontoDeRede ponto : rede.getPontos())
        {
            ids.add(ponto.getId());
        }

        int n = ids.size();
        distancias = new double[n][n];
        tempos = new double[n][n];
        for (int i = 0; i < n; i++)
        {
            Arrays.fill(distancias[i], INFINITO);
            distancias[i][i] = 0.0;
        }

        for (Conexao conexao : rede.getConexoes())
        {
            int a = ids.indexOf(conexao.getOrigem().getId());
            int b = ids.indexOf(conexao.getDestino().getId());
            // Conexão para ponto que não está na rede é ignorada; entre duas, fica a mais curta.
            if (a >= 0 && b >= 0 && conexao.getDistanciaKm() < distancias[a][b])
            {
                distancias[a][b] = conexao.getDistanciaKm();
                tempos[a][b] = conexao.getTempoEstimadoMin();
            }
        }
    }

    /**
     * Calcula a rota saindo de {@code origemId} e cobrindo os destinos. Destinos repetidos contam uma vez.
     *
     * @throws IllegalArgumentException se a origem não for um ponto da rede
     */
    public RotaDeEntrega calcular(String origemId, Collection<String> destinos)
    {
        int atual = ids.indexOf(origemId);
        if (atual < 0)
        {
            throw new IllegalArgumentException("Ponto de rede não encontrado: " + origemId);
        }

        // Igual ao vetor "alvo" do C: o índice de cada destino na matriz, calculado uma vez só.
        // Destino repetido conta uma vez; destino que nem existe na rede já é inalcançável.
        List<String> semRepeticao = destinos.stream().distinct().toList();
        int k = semRepeticao.size();
        int[] alvo = new int[k];
        boolean[] visitado = new boolean[k];
        List<String> inalcancaveis = new ArrayList<>();
        for (int d = 0; d < k; d++)
        {
            alvo[d] = ids.indexOf(semRepeticao.get(d));
            if (alvo[d] < 0)
            {
                visitado[d] = true;
                inalcancaveis.add(semRepeticao.get(d));
            }
        }

        int n = ids.size();
        double[] distancia = new double[n];
        double[] tempo = new double[n];
        int[] anterior = new int[n];
        List<String> paradas = new ArrayList<>();
        List<String> caminho = new ArrayList<>(List.of(ids.get(atual)));
        double distanciaTotal = 0.0;
        double tempoTotal = 0.0;

        while (true)
        {
            // Busca do vizinho mais próximo: menores caminhos a partir do ponto atual
            // e, entre os destinos ainda não visitados, o de menor distância.
            menoresCaminhos(atual, distancia, tempo, anterior);

            int escolhido = -1;
            for (int d = 0; d < k; d++)
            {
                if (!visitado[d] && distancia[alvo[d]] < INFINITO
                        && (escolhido < 0 || distancia[alvo[d]] < distancia[alvo[escolhido]]))
                {
                    escolhido = d;
                }
            }
            if (escolhido < 0)
            {
                break; // Todos visitados, ou os que faltam não são alcançáveis daqui
            }

            int destino = alvo[escolhido];
            visitado[escolhido] = true;
            paradas.add(ids.get(destino));
            distanciaTotal += distancia[destino];
            tempoTotal += tempo[destino];

            // Reconstrói o trecho pelos "anterior" (do destino para trás) e o acrescenta ao caminho.
            List<String> trecho = new ArrayList<>();
            for (int p = destino; p != atual; p = anterior[p])
            {
                trecho.add(0, ids.get(p));
            }
            caminho.addAll(trecho);
            atual = destino;
        }

        // Sobrou destino não visitado: nenhum caminho chega até ele.
        for (int d = 0; d < k; d++)
        {
            if (!visitado[d])
            {
                inalcancaveis.add(semRepeticao.get(d));
            }
        }
        return new RotaDeEntrega(origemId, paradas, caminho, distanciaTotal, tempoTotal, inalcancaveis);
    }

    // Dijkstra com vetor (sem fila de prioridade), igual ao C: a cada rodada fecha, por busca
    // sequencial, o ponto aberto de menor distância e relaxa os vizinhos dele. O(n²).
    private void menoresCaminhos(int origem, double[] distancia, double[] tempo, int[] anterior)
    {
        int n = ids.size();
        boolean[] fechado = new boolean[n];
        Arrays.fill(distancia, INFINITO);
        Arrays.fill(tempo, 0.0);
        Arrays.fill(anterior, -1);
        distancia[origem] = 0.0;

        for (int rodada = 0; rodada < n; rodada++)
        {
            int u = -1;
            for (int i = 0; i < n; i++)
            {
                if (!fechado[i] && distancia[i] < INFINITO && (u < 0 || distancia[i] < distancia[u]))
                {
                    u = i;
                }
            }
            if (u < 0)
            {
                break; // O que sobrou não é alcançável
            }
            fechado[u] = true;

            for (int v = 0; v < n; v++)
            {
                double aresta = distancias[u][v];
                if (!fechado[v] && aresta < INFINITO && distancia[u] + aresta < distancia[v])
                {
                    distancia[v] = distancia[u] + aresta;
                    tempo[v] = tempo[u] + tempos[u][v];
                    anterior[v] = u;
                }
            }
        }
    }
}

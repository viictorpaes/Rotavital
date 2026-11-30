#ifndef ROTA_VIZINHO_H
#define ROTA_VIZINHO_H

#include <stdbool.h>
#include "rotavital_tipos.h"

/* -------------------------------------------------------------
 * ALGORITMO 4 (AV2): ROTA DE ENTREGA PELO VIZINHO MAIS PRÓXIMO
 *
 * A rede de distribuição é um grafo ponderado guardado como matriz de
 * adjacência n x n (distâncias em km; DISTANCIA_INFINITA = sem ligação direta).
 *
 * A heurística parte do hemocentro e, a cada passo, vai para o destino ainda
 * não visitado que está mais perto PELA REDE. Como nem todo par de pontos
 * tem ligação direta, a distância "pela rede" de cada passo é calculada com
 * uma busca de menor caminho (Dijkstra com vetor) a partir do ponto atual.
 * Destinos que nenhum caminho alcança ficam de fora e são devolvidos à parte.
 *
 * Equivalência no Java: com.rotavital.distribuicao.negocio.dominio.RoteirizadorVizinhoMaisProximo
 * ------------------------------------------------------------- */

#define DISTANCIA_INFINITA 1.0e18

typedef struct {
    int capacidade;
    int quantidade;
    char (*ids)[MAX_ID_LEN];   /* Vetor de 'capacidade' ids de ponto (malloc) */
    double* distancias;        /* Matriz capacidade x capacidade em linha (malloc) */
} RedeDistribuicao;

typedef struct {
    int quantidade_paradas;
    char (*paradas)[MAX_ID_LEN];        /* Destinos na ordem em que são visitados */
    int quantidade_caminho;
    char (*caminho)[MAX_ID_LEN];        /* Todos os pontos percorridos, com os intermediários */
    int quantidade_inalcancaveis;
    char (*inalcancaveis)[MAX_ID_LEN];  /* Destinos sem caminho a partir da rota */
    double distancia_total_km;
} RotaEntrega;

RedeDistribuicao* rede_criar(int capacidade);

/* Devolve o índice do ponto (novo ou já existente), ou -1 se a rede estiver cheia. */
int rede_adicionar_ponto(RedeDistribuicao* rede, const char* id);

/* Liga os dois pontos nos dois sentidos com a distância dada (cria os pontos se preciso). */
bool rede_adicionar_conexao(RedeDistribuicao* rede, const char* origem, const char* destino, double distancia_km);

/* Índice do ponto pelo id, ou -1. Busca sequencial: O(n). */
int rede_indice_do_ponto(const RedeDistribuicao* rede, const char* id);

void rede_destruir(RedeDistribuicao* rede);

/* Calcula a rota do vizinho mais próximo saindo de 'origem' e cobrindo os 'destinos'.
 * Devolve NULL se a origem não existir ou faltar memória. O chamador libera com rota_destruir. */
RotaEntrega* rota_vizinho_mais_proximo(const RedeDistribuicao* rede, const char* origem,
                                       const char* const* destinos, int quantidade_destinos);

void rota_destruir(RotaEntrega* rota);

#endif /* ROTA_VIZINHO_H */

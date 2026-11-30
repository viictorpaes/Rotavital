#include <stdlib.h>
#include <string.h>
#include "rota_vizinho.h"

#define DIST(rede, i, j) ((rede)->distancias[(size_t) (i) * (size_t) (rede)->capacidade + (size_t) (j)])

RedeDistribuicao* rede_criar(int capacidade) {
    if (capacidade <= 0) {
        return NULL;
    }

    RedeDistribuicao* rede = (RedeDistribuicao*) malloc(sizeof(RedeDistribuicao));
    if (rede == NULL) {
        return NULL;
    }
    rede->ids = malloc((size_t) capacidade * sizeof(*rede->ids));
    rede->distancias = (double*) malloc((size_t) capacidade * (size_t) capacidade * sizeof(double));
    if (rede->ids == NULL || rede->distancias == NULL) {
        free(rede->ids);
        free(rede->distancias);
        free(rede);
        return NULL;
    }

    rede->capacidade = capacidade;
    rede->quantidade = 0;
    for (int i = 0; i < capacidade; i++) {
        for (int j = 0; j < capacidade; j++) {
            DIST(rede, i, j) = (i == j) ? 0.0 : DISTANCIA_INFINITA;
        }
    }
    return rede;
}

int rede_indice_do_ponto(const RedeDistribuicao* rede, const char* id) {
    if (rede == NULL || id == NULL) {
        return -1;
    }
    for (int i = 0; i < rede->quantidade; i++) {
        if (strcmp(rede->ids[i], id) == 0) {
            return i;
        }
    }
    return -1;
}

int rede_adicionar_ponto(RedeDistribuicao* rede, const char* id) {
    int existente = rede_indice_do_ponto(rede, id);
    if (existente >= 0 || rede == NULL || id == NULL) {
        return existente;
    }
    if (rede->quantidade == rede->capacidade) {
        return -1;
    }
    strncpy(rede->ids[rede->quantidade], id, MAX_ID_LEN - 1);
    rede->ids[rede->quantidade][MAX_ID_LEN - 1] = '\0';
    return rede->quantidade++;
}

bool rede_adicionar_conexao(RedeDistribuicao* rede, const char* origem, const char* destino, double distancia_km) {
    int a = rede_adicionar_ponto(rede, origem);
    int b = rede_adicionar_ponto(rede, destino);
    if (a < 0 || b < 0 || distancia_km < 0) {
        return false;
    }
    DIST(rede, a, b) = distancia_km;
    DIST(rede, b, a) = distancia_km;
    return true;
}

void rede_destruir(RedeDistribuicao* rede) {
    if (rede == NULL) {
        return;
    }
    free(rede->ids);
    free(rede->distancias);
    free(rede);
}

/* Dijkstra com vetor (sem fila de prioridade): a cada rodada escolhe, por busca sequencial,
 * o ponto não fechado de menor distância. Para os n pequenos da rede, O(n^2) é simples e
 * suficiente. 'distancia' e 'anterior' são vetores de tamanho n preenchidos aqui. */
static void menores_caminhos(const RedeDistribuicao* rede, int origem, double* distancia, int* anterior, bool* fechado) {
    int n = rede->quantidade;
    for (int i = 0; i < n; i++) {
        distancia[i] = DISTANCIA_INFINITA;
        anterior[i] = -1;
        fechado[i] = false;
    }
    distancia[origem] = 0.0;

    for (int rodada = 0; rodada < n; rodada++) {
        int u = -1;
        for (int i = 0; i < n; i++) {
            if (!fechado[i] && distancia[i] < DISTANCIA_INFINITA && (u < 0 || distancia[i] < distancia[u])) {
                u = i;
            }
        }
        if (u < 0) {
            break; /* O que sobrou não é alcançável */
        }
        fechado[u] = true;

        for (int v = 0; v < n; v++) {
            double aresta = DIST(rede, u, v);
            if (!fechado[v] && aresta < DISTANCIA_INFINITA && distancia[u] + aresta < distancia[v]) {
                distancia[v] = distancia[u] + aresta;
                anterior[v] = u;
            }
        }
    }
}

void rota_destruir(RotaEntrega* rota) {
    if (rota == NULL) {
        return;
    }
    free(rota->paradas);
    free(rota->caminho);
    free(rota->inalcancaveis);
    free(rota);
}

static void copiar_id(char destino[MAX_ID_LEN], const char* origem) {
    strncpy(destino, origem, MAX_ID_LEN - 1);
    destino[MAX_ID_LEN - 1] = '\0';
}

RotaEntrega* rota_vizinho_mais_proximo(const RedeDistribuicao* rede, const char* origem,
                                       const char* const* destinos, int quantidade_destinos) {
    int atual = rede_indice_do_ponto(rede, origem);
    if (atual < 0 || quantidade_destinos < 0 || (quantidade_destinos > 0 && destinos == NULL)) {
        return NULL;
    }

    int n = rede->quantidade;
    int k = quantidade_destinos;
    RotaEntrega* rota = (RotaEntrega*) calloc(1, sizeof(RotaEntrega));
    double* distancia = (double*) malloc((size_t) n * sizeof(double));
    int* anterior = (int*) malloc((size_t) n * sizeof(int));
    bool* fechado = (bool*) malloc((size_t) n * sizeof(bool));
    int* alvo = (int*) malloc((size_t) (k > 0 ? k : 1) * sizeof(int));    /* Índice de cada destino */
    bool* visitado = (bool*) calloc((size_t) (k > 0 ? k : 1), sizeof(bool));
    int* trecho = (int*) malloc((size_t) n * sizeof(int));                  /* Caminho de um passo, ao contrário */

    if (rota != NULL) {
        size_t vagas = (size_t) (k > 0 ? k : 1);
        rota->paradas = malloc(vagas * sizeof(*rota->paradas));
        rota->inalcancaveis = malloc(vagas * sizeof(*rota->inalcancaveis));
        /* Cada passo acrescenta no máximo n - 1 pontos ao caminho, mais a origem. */
        rota->caminho = malloc(((size_t) k * (size_t) n + 1) * sizeof(*rota->caminho));
    }

    if (rota == NULL || distancia == NULL || anterior == NULL || fechado == NULL || alvo == NULL ||
        visitado == NULL || trecho == NULL || rota->paradas == NULL || rota->inalcancaveis == NULL ||
        rota->caminho == NULL) {
        free(distancia); free(anterior); free(fechado); free(alvo); free(visitado); free(trecho);
        rota_destruir(rota);
        return NULL;
    }

    /* Destino que nem existe na rede já começa como inalcançável. */
    for (int d = 0; d < k; d++) {
        alvo[d] = rede_indice_do_ponto(rede, destinos[d]);
        if (alvo[d] < 0) {
            visitado[d] = true;
            copiar_id(rota->inalcancaveis[rota->quantidade_inalcancaveis++], destinos[d]);
        }
    }

    copiar_id(rota->caminho[rota->quantidade_caminho++], rede->ids[atual]);

    for (;;) {
        /* Busca do vizinho mais próximo: menores distâncias a partir do ponto atual
         * e, entre os destinos ainda não visitados, o de menor distância. */
        menores_caminhos(rede, atual, distancia, anterior, fechado);

        int escolhido = -1;
        for (int d = 0; d < k; d++) {
            if (!visitado[d] && distancia[alvo[d]] < DISTANCIA_INFINITA &&
                (escolhido < 0 || distancia[alvo[d]] < distancia[alvo[escolhido]])) {
                escolhido = d;
            }
        }
        if (escolhido < 0) {
            break; /* Todos visitados, ou os que faltam não são alcançáveis daqui */
        }

        int destino = alvo[escolhido];
        visitado[escolhido] = true;
        rota->distancia_total_km += distancia[destino];
        copiar_id(rota->paradas[rota->quantidade_paradas++], rede->ids[destino]);

        /* Reconstrói o trecho pelos 'anterior' (do destino para trás) e o acrescenta ao caminho. */
        int tamanho = 0;
        for (int p = destino; p != atual; p = anterior[p]) {
            trecho[tamanho++] = p;
        }
        for (int t = tamanho - 1; t >= 0; t--) {
            copiar_id(rota->caminho[rota->quantidade_caminho++], rede->ids[trecho[t]]);
        }
        atual = destino;
    }

    /* Sobrou destino não visitado: nenhum caminho chega até ele. */
    for (int d = 0; d < k; d++) {
        if (!visitado[d]) {
            copiar_id(rota->inalcancaveis[rota->quantidade_inalcancaveis++], destinos[d]);
        }
    }

    free(distancia); free(anterior); free(fechado); free(alvo); free(visitado); free(trecho);
    return rota;
}

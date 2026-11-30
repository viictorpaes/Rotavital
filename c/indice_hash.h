#ifndef INDICE_HASH_H
#define INDICE_HASH_H

#include <stdbool.h>
#include <stddef.h>
#include "rotavital_tipos.h"

/* -------------------------------------------------------------
 * ALGORITMO 3 (AV2): ÍNDICE DO ESTOQUE POR TABELA HASH
 *
 * Indexa as bolsas DISPONÍVEIS pela chave (tipo sanguíneo, componente).
 * Colisões são tratadas por encadeamento: cada balde aponta para uma lista
 * de entradas (EntradaIndice), uma por chave. Cada entrada guarda as bolsas
 * daquela chave já em ordem FEFO (inserção ordenada), então a primeira bolsa
 * da entrada é sempre a que vence primeiro.
 *
 * O índice guarda PONTEIROS para as bolsas que moram nos nós da ListaEstoque:
 * ele não copia nem libera bolsas, só os próprios nós.
 *
 * Equivalência no Java: com.rotavital.estoque.negocio.dominio.IndiceDeEstoque
 * ------------------------------------------------------------- */

#define NUM_COMPONENTES 4

/* 8 tipos x 4 componentes = 32 chaves possíveis. 43 é o primeiro primo que deixa o
 * fator de carga em no máximo 32 / 43 = 0,74 mesmo com todas as chaves presentes. */
#define INDICE_CAPACIDADE_PADRAO 43

typedef struct NoIndice {
    BolsaHemocomponente* bolsa;      /* Aponta para a bolsa dentro do NoBolsa da lista */
    struct NoIndice* proximo;
} NoIndice;

typedef struct EntradaIndice {
    TipoSanguineo tipo_sanguineo;
    TipoComponente componente;
    NoIndice* bolsas;                /* Lista FEFO das bolsas desta chave */
    int quantidade;
    struct EntradaIndice* proxima;   /* Próxima entrada do mesmo balde (colisão) */
} EntradaIndice;

typedef struct {
    EntradaIndice** baldes;          /* Vetor de 'capacidade' ponteiros, alocado com calloc */
    size_t capacidade;
    size_t chaves;                   /* Entradas (chaves distintas) presentes */
    size_t total_bolsas;
} IndiceEstoque;

/* Função de hash: (tipo * 4 + componente) mod capacidade. O produto transforma o par
 * em um número único de 0 a 31; o resto pela capacidade espalha esses números pelos baldes. */
size_t indice_hash(TipoSanguineo tipo, TipoComponente componente, size_t capacidade);

/* Aloca o índice com 'capacidade' baldes vazios (0 usa INDICE_CAPACIDADE_PADRAO). */
IndiceEstoque* indice_criar(size_t capacidade);

/* Insere a bolsa na entrada da sua chave, já na posição FEFO. Média O(1 + alfa + k),
 * com k = bolsas da mesma chave. Falso se faltar memória ou a bolsa for nula. */
bool indice_inserir(IndiceEstoque* indice, BolsaHemocomponente* bolsa);

/* Tira a bolsa do índice (quando sai do estoque ou é reservada). Não libera a bolsa. */
bool indice_remover(IndiceEstoque* indice, const BolsaHemocomponente* bolsa);

/* Devolve a lista FEFO das bolsas da chave, ou NULL se a chave não existir. */
const NoIndice* indice_buscar(const IndiceEstoque* indice, TipoSanguineo tipo, TipoComponente componente);

/* Quantas bolsas há para a chave. */
int indice_quantidade(const IndiceEstoque* indice, TipoSanguineo tipo, TipoComponente componente);

/* Fator de carga = chaves presentes / capacidade. */
double indice_fator_de_carga(const IndiceEstoque* indice);

/* Integração dos algoritmos 1 + 2 + 3: entre os tipos de doador que a MATRIZ aceita para o
 * receptor, devolve a bolsa apta de validade mais próxima (FEFO): disponível, dentro da validade
 * em 'hoje' (AAAA-MM-DD) e dentro da faixa de temperatura do componente. No empate de validade,
 * prefere o mesmo tipo do receptor (poupa o O-) e depois o menor id. NULL se não houver bolsa
 * compatível. */
BolsaHemocomponente* indice_melhor_compativel(const IndiceEstoque* indice,
                                              TipoComponente componente,
                                              TipoSanguineo receptor,
                                              const char* hoje);

/* Libera os nós do índice, as entradas e o vetor de baldes (não as bolsas). */
void indice_destruir(IndiceEstoque* indice);

#endif /* INDICE_HASH_H */

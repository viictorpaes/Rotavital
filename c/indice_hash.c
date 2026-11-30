#include <stdlib.h>
#include <string.h>
#include "indice_hash.h"
#include "compatibilidade.h"
#include "lista_estoque.h"

size_t indice_hash(TipoSanguineo tipo, TipoComponente componente, size_t capacidade) {
    size_t chave = (size_t) tipo * NUM_COMPONENTES + (size_t) componente; /* 0..31, sem repetição */
    return chave % capacidade;
}

IndiceEstoque* indice_criar(size_t capacidade) {
    if (capacidade == 0) {
        capacidade = INDICE_CAPACIDADE_PADRAO;
    }

    IndiceEstoque* indice = (IndiceEstoque*) malloc(sizeof(IndiceEstoque));
    if (indice == NULL) {
        return NULL;
    }

    /* calloc zera o vetor: todo balde começa como NULL (vazio). */
    indice->baldes = (EntradaIndice**) calloc(capacidade, sizeof(EntradaIndice*));
    if (indice->baldes == NULL) {
        free(indice);
        return NULL;
    }
    indice->capacidade = capacidade;
    indice->chaves = 0;
    indice->total_bolsas = 0;
    return indice;
}

/* Procura a entrada da chave no balde; percorre só a cadeia de colisões daquele balde. */
static EntradaIndice* procurar_entrada(const IndiceEstoque* indice, TipoSanguineo tipo, TipoComponente componente) {
    EntradaIndice* entrada = indice->baldes[indice_hash(tipo, componente, indice->capacidade)];
    while (entrada != NULL) {
        if (entrada->tipo_sanguineo == tipo && entrada->componente == componente) {
            return entrada;
        }
        entrada = entrada->proxima;
    }
    return NULL;
}

bool indice_inserir(IndiceEstoque* indice, BolsaHemocomponente* bolsa) {
    if (indice == NULL || bolsa == NULL) {
        return false;
    }

    EntradaIndice* entrada = procurar_entrada(indice, bolsa->tipo_sanguineo, bolsa->tipo_componente);
    if (entrada == NULL) {
        /* Chave nova: cria a entrada e a coloca na frente da cadeia do balde. */
        entrada = (EntradaIndice*) malloc(sizeof(EntradaIndice));
        if (entrada == NULL) {
            return false;
        }
        size_t balde = indice_hash(bolsa->tipo_sanguineo, bolsa->tipo_componente, indice->capacidade);
        entrada->tipo_sanguineo = bolsa->tipo_sanguineo;
        entrada->componente = bolsa->tipo_componente;
        entrada->bolsas = NULL;
        entrada->quantidade = 0;
        entrada->proxima = indice->baldes[balde];
        indice->baldes[balde] = entrada;
        indice->chaves++;
    }

    NoIndice* novo = (NoIndice*) malloc(sizeof(NoIndice));
    if (novo == NULL) {
        return false;
    }
    novo->bolsa = bolsa;

    /* Mesma inserção ordenada da lista de estoque (FEFO), agora sobre ponteiros. */
    NoIndice* anterior = NULL;
    NoIndice* atual = entrada->bolsas;
    while (atual != NULL && lista_estoque_comparar_fefo(atual->bolsa, bolsa) < 0) {
        anterior = atual;
        atual = atual->proximo;
    }
    novo->proximo = atual;
    if (anterior == NULL) {
        entrada->bolsas = novo;
    } else {
        anterior->proximo = novo;
    }

    entrada->quantidade++;
    indice->total_bolsas++;
    return true;
}

bool indice_remover(IndiceEstoque* indice, const BolsaHemocomponente* bolsa) {
    if (indice == NULL || bolsa == NULL) {
        return false;
    }

    EntradaIndice* entrada = procurar_entrada(indice, bolsa->tipo_sanguineo, bolsa->tipo_componente);
    if (entrada == NULL) {
        return false;
    }

    NoIndice* anterior = NULL;
    NoIndice* atual = entrada->bolsas;
    while (atual != NULL && atual->bolsa != bolsa) {   /* Compara o endereço: é a mesma bolsa */
        anterior = atual;
        atual = atual->proximo;
    }
    if (atual == NULL) {
        return false;
    }

    if (anterior == NULL) {
        entrada->bolsas = atual->proximo;
    } else {
        anterior->proximo = atual->proximo;
    }
    free(atual);
    entrada->quantidade--;
    indice->total_bolsas--;
    /* A entrada vazia fica no balde: a chave volta a receber bolsas sem novo malloc. */
    return true;
}

const NoIndice* indice_buscar(const IndiceEstoque* indice, TipoSanguineo tipo, TipoComponente componente) {
    if (indice == NULL) {
        return NULL;
    }
    EntradaIndice* entrada = procurar_entrada(indice, tipo, componente);
    return entrada != NULL ? entrada->bolsas : NULL;
}

int indice_quantidade(const IndiceEstoque* indice, TipoSanguineo tipo, TipoComponente componente) {
    if (indice == NULL) {
        return 0;
    }
    EntradaIndice* entrada = procurar_entrada(indice, tipo, componente);
    return entrada != NULL ? entrada->quantidade : 0;
}

double indice_fator_de_carga(const IndiceEstoque* indice) {
    if (indice == NULL || indice->capacidade == 0) {
        return 0.0;
    }
    return (double) indice->chaves / (double) indice->capacidade;
}

/* Faixa de conservação de cada componente (°C), a mesma do enum TipoComponente do Java. */
static bool dentro_da_faixa(const BolsaHemocomponente* bolsa) {
    double minima = 0.0, maxima = 0.0;
    switch (bolsa->tipo_componente) {
        case COMPONENTE_HEMACIAS:        minima = 2.0;   maxima = 6.0;   break;
        case COMPONENTE_PLASMA:
        case COMPONENTE_CRIOPRECIPITADO: minima = -30.0; maxima = -18.0; break;
        case COMPONENTE_PLAQUETAS:       minima = 20.0;  maxima = 24.0;  break;
    }
    return bolsa->temperatura_celsius >= minima && bolsa->temperatura_celsius <= maxima;
}

/* Pode ir para um paciente: disponível, dentro da validade em 'hoje' e com a cadeia fria intacta
 * (igual a BolsaHemocomponente.estaAptaParaUso no Java). */
static bool apta_para_uso(const BolsaHemocomponente* bolsa, const char* hoje) {
    return bolsa->status == STATUS_BOLSA_DISPONIVEL &&
           strcmp(bolsa->data_validade, hoje) >= 0 &&
           dentro_da_faixa(bolsa);
}

/* Diz se 'candidata' deve ganhar de 'melhor': validade antes; no empate, o mesmo tipo do
 * receptor; depois o menor id. */
static bool ganha_de(const BolsaHemocomponente* candidata, const BolsaHemocomponente* melhor,
                     TipoSanguineo receptor) {
    int por_validade = strcmp(candidata->data_validade, melhor->data_validade);
    if (por_validade != 0) {
        return por_validade < 0;
    }
    bool candidata_mesmo_tipo = candidata->tipo_sanguineo == receptor;
    bool melhor_mesmo_tipo = melhor->tipo_sanguineo == receptor;
    if (candidata_mesmo_tipo != melhor_mesmo_tipo) {
        return candidata_mesmo_tipo;
    }
    return strcmp(candidata->id, melhor->id) < 0;
}

BolsaHemocomponente* indice_melhor_compativel(const IndiceEstoque* indice,
                                              TipoComponente componente,
                                              TipoSanguineo receptor,
                                              const char* hoje) {
    if (indice == NULL || hoje == NULL) {
        return NULL;
    }

    BolsaHemocomponente* melhor = NULL;

    /* No máximo 8 consultas ao índice, uma por tipo de doador que a matriz aceita. */
    for (int doador = 0; doador < NUM_TIPOS_SANGUINEOS; doador++) {
        if (!compatibilidade_pode_transfundir(componente, (TipoSanguineo) doador, receptor)) {
            continue;
        }

        /* A lista da entrada já está em FEFO: a primeira bolsa válida é a melhor deste tipo. */
        const NoIndice* no = indice_buscar(indice, (TipoSanguineo) doador, componente);
        while (no != NULL && !apta_para_uso(no->bolsa, hoje)) {
            no = no->proximo;  /* Pula vencidas, fora da faixa de temperatura ou não disponíveis */
        }

        if (no != NULL && (melhor == NULL || ganha_de(no->bolsa, melhor, receptor))) {
            melhor = no->bolsa;
        }
    }

    return melhor;
}

void indice_destruir(IndiceEstoque* indice) {
    if (indice == NULL) {
        return;
    }

    for (size_t i = 0; i < indice->capacidade; i++) {
        EntradaIndice* entrada = indice->baldes[i];
        while (entrada != NULL) {
            NoIndice* no = entrada->bolsas;
            while (no != NULL) {
                NoIndice* proximo_no = no->proximo;
                free(no);
                no = proximo_no;
            }
            EntradaIndice* proxima = entrada->proxima;
            free(entrada);
            entrada = proxima;
        }
    }

    free(indice->baldes);
    free(indice);
}

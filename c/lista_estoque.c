#include <stdlib.h>
#include <string.h>
#include "lista_estoque.h"

ListaEstoque* lista_estoque_criar(void) {
    ListaEstoque* lista = (ListaEstoque*) malloc(sizeof(ListaEstoque));
    if (lista != NULL) {
        lista->inicio = NULL;
        lista->tamanho = 0;
    }
    return lista;
}

bool lista_estoque_adicionar(ListaEstoque* lista, BolsaHemocomponente bolsa) {
    if (lista == NULL) {
        return false;
    }

    NoBolsa* novo = (NoBolsa*) malloc(sizeof(NoBolsa));
    if (novo == NULL) {
        return false; // Falha na alocação de memória (malloc)
    }

    novo->dado = bolsa;
    novo->proximo = lista->inicio; // Insere na cabeça da lista
    lista->inicio = novo;
    lista->tamanho++;

    return true;
}

int lista_estoque_comparar_fefo(const BolsaHemocomponente* a, const BolsaHemocomponente* b) {
    /* As datas estão no formato AAAA-MM-DD: a ordem alfabética é a ordem cronológica,
     * então strcmp compara as validades sem converter nada. */
    int por_validade = strcmp(a->data_validade, b->data_validade);
    if (por_validade != 0) {
        return por_validade;
    }
    return strcmp(a->id, b->id); /* Empate de validade: desempata pelo id */
}

BolsaHemocomponente* lista_estoque_inserir_fefo(ListaEstoque* lista, BolsaHemocomponente bolsa) {
    if (lista == NULL) {
        return NULL;
    }

    NoBolsa* novo = (NoBolsa*) malloc(sizeof(NoBolsa));
    if (novo == NULL) {
        return NULL; /* Falha no malloc */
    }
    novo->dado = bolsa;

    /* Anda até o primeiro nó que vence DEPOIS da bolsa nova; ela entra antes dele.
     * "anterior" guarda o nó de trás para religar os ponteiros. */
    NoBolsa* anterior = NULL;
    NoBolsa* atual = lista->inicio;
    while (atual != NULL && lista_estoque_comparar_fefo(&atual->dado, &novo->dado) < 0) {
        anterior = atual;
        atual = atual->proximo;
    }

    novo->proximo = atual;
    if (anterior == NULL) {
        lista->inicio = novo;        /* Vence antes de todas: vira o início */
    } else {
        anterior->proximo = novo;    /* Meio ou fim da lista */
    }
    lista->tamanho++;

    return &novo->dado;
}

BolsaHemocomponente* lista_estoque_buscar_por_id(const ListaEstoque* lista, const char* id) {
    if (lista == NULL || id == NULL) {
        return NULL;
    }

    NoBolsa* atual = lista->inicio;
    while (atual != NULL) {
        if (strcmp(atual->dado.id, id) == 0) {
            return &(atual->dado);
        }
        atual = atual->proximo;
    }

    return NULL;
}

bool lista_estoque_remover(ListaEstoque* lista, const char* id, BolsaHemocomponente* removida) {
    if (lista == NULL || lista->inicio == NULL || id == NULL) {
        return false;
    }

    NoBolsa* atual = lista->inicio;
    NoBolsa* anterior = NULL;

    while (atual != NULL && strcmp(atual->dado.id, id) != 0) {
        anterior = atual;
        atual = atual->proximo;
    }

    if (atual == NULL) {
        return false; // Elemento não encontrado
    }

    // Se for o primeiro nó
    if (anterior == NULL) {
        lista->inicio = atual->proximo;
    } else {
        anterior->proximo = atual->proximo;
    }

    if (removida != NULL) {
        *removida = atual->dado;
    }

    free(atual); // Liberação explícita da memória alocada
    lista->tamanho--;

    return true;
}

int lista_estoque_filtrar_disponiveis(const ListaEstoque* lista, 
                                     TipoComponente componente, 
                                     TipoSanguineo sangue, 
                                     BolsaHemocomponente* buffer_saida, 
                                     int capacidade_max) {
    if (lista == NULL || buffer_saida == NULL || capacidade_max <= 0) {
        return 0;
    }

    int encontrados = 0;
    NoBolsa* atual = lista->inicio;

    while (atual != NULL && encontrados < capacidade_max) {
        if (atual->dado.status == STATUS_BOLSA_DISPONIVEL &&
            atual->dado.tipo_componente == componente &&
            atual->dado.tipo_sanguineo == sangue) {
            buffer_saida[encontrados++] = atual->dado;
        }
        atual = atual->proximo;
    }

    return encontrados;
}

int lista_estoque_tamanho(const ListaEstoque* lista) {
    return (lista != NULL) ? lista->tamanho : 0;
}

bool lista_estoque_esta_vazia(const ListaEstoque* lista) {
    return (lista == NULL || lista->inicio == NULL);
}

void lista_estoque_destruir(ListaEstoque* lista) {
    if (lista == NULL) {
        return;
    }

    NoBolsa* atual = lista->inicio;
    while (atual != NULL) {
        NoBolsa* proximo = atual->proximo;
        free(atual); // Libera nó por nó
        atual = proximo;
    }

    free(lista); // Libera o descritor da lista
}


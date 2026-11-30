#ifndef ALOCACAO_H
#define ALOCACAO_H

#include "rotavital_tipos.h"
#include "lista_estoque.h"
#include "fila_requisicoes.h"
#include "pilha_operacoes.h"
#include "indice_hash.h"
#include "rota_vizinho.h"

/* -------------------------------------------------------------
 * FLUXO INTEGRADO (AV2): DO PEDIDO À ROTA
 *
 * Junta os quatro algoritmos com as estruturas da AV1:
 *  1. retira as requisições da FilaRequisicoes na ordem de chegada (FIFO);
 *  2. para cada bolsa pedida, consulta o ÍNDICE HASH só nos tipos que a MATRIZ
 *     ABO/Rh aceita e pega a de validade mais próxima (FEFO);
 *  3. reserva a bolsa, tira do índice e registra a operação na PilhaOperacoes;
 *  4. calcula a rota de entrega pelo VIZINHO MAIS PRÓXIMO, saindo do banco e
 *     passando pelos hospitais que receberam bolsas.
 *
 * Equivalência no Java: com.rotavital.requisicao.negocio.dominio.AlocadorDeBolsas
 * ------------------------------------------------------------- */

#define MAX_BOLSAS_POR_REQUISICAO 16

typedef struct {
    char requisicao_id[MAX_ID_LEN];
    char hospital_id[MAX_ID_LEN];
    int quantidade_pedida;
    int quantidade_alocada;
    char bolsas[MAX_BOLSAS_POR_REQUISICAO][MAX_ID_LEN];
    StatusRequisicao status;   /* ALOCADA se atendeu tudo; senão continua PENDENTE */
} ResultadoAlocacao;

/* Processa a fila inteira (ela termina vazia) e preenche até 'max_resultados' resultados.
 * 'historico' pode ser NULL. Em '*rota_saida' devolve a rota (liberar com rota_destruir),
 * ou NULL se nenhuma bolsa foi alocada. Devolve quantas requisições foram processadas. */
int alocacao_processar_fila(FilaRequisicoes* fila,
                            IndiceEstoque* indice,
                            const RedeDistribuicao* rede,
                            const char* banco_id,
                            const char* hoje,
                            PilhaOperacoes* historico,
                            ResultadoAlocacao* resultados,
                            int max_resultados,
                            RotaEntrega** rota_saida);

#endif /* ALOCACAO_H */

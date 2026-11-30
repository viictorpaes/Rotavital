#include <stdio.h>
#include <string.h>
#include "alocacao.h"

static void copiar(char destino[MAX_ID_LEN], const char* origem) {
    strncpy(destino, origem, MAX_ID_LEN - 1);
    destino[MAX_ID_LEN - 1] = '\0';
}

static void registrar(PilhaOperacoes* historico, int numero, const char* tipo, const char* detalhes, const char* hoje) {
    if (historico == NULL) {
        return;
    }
    OperacaoHistorico op;
    memset(&op, 0, sizeof(op));
    snprintf(op.id, sizeof(op.id), "OP-%03d", numero);
    snprintf(op.tipo_operacao, sizeof(op.tipo_operacao), "%s", tipo);
    snprintf(op.detalhes, sizeof(op.detalhes), "%s", detalhes);
    snprintf(op.timestamp, sizeof(op.timestamp), "%s", hoje);
    pilha_operacoes_empilhar(historico, op);
}

int alocacao_processar_fila(FilaRequisicoes* fila,
                            IndiceEstoque* indice,
                            const RedeDistribuicao* rede,
                            const char* banco_id,
                            const char* hoje,
                            PilhaOperacoes* historico,
                            ResultadoAlocacao* resultados,
                            int max_resultados,
                            RotaEntrega** rota_saida) {
    if (rota_saida != NULL) {
        *rota_saida = NULL;
    }
    if (fila == NULL || indice == NULL || resultados == NULL || max_resultados <= 0 || hoje == NULL) {
        return 0;
    }

    int processadas = 0;
    int operacoes = 0;
    const char* destinos[64];          /* Hospitais que receberam bolsas, sem repetir */
    int quantidade_destinos = 0;
    RequisicaoHospitalar req;

    /* 1. FIFO: a requisição que chegou primeiro é atendida primeiro. */
    while (processadas < max_resultados && fila_requisicoes_desenfileirar(fila, &req)) {
        ResultadoAlocacao* r = &resultados[processadas];
        memset(r, 0, sizeof(*r));
        copiar(r->requisicao_id, req.id);
        copiar(r->hospital_id, req.hospital_id);
        r->quantidade_pedida = req.quantidade;

        for (int i = 0; i < req.quantidade && i < MAX_BOLSAS_POR_REQUISICAO; i++) {
            /* 2. Índice hash + matriz ABO/Rh + FEFO numa consulta só. */
            BolsaHemocomponente* bolsa = indice_melhor_compativel(indice, req.tipo_componente,
                                                                  req.tipo_sanguineo, hoje);
            if (bolsa == NULL) {
                break; /* Acabaram as compatíveis: o resto do pedido fica pendente */
            }

            /* 3. Reserva e tira do índice: ele só guarda bolsas disponíveis. */
            bolsa->status = STATUS_BOLSA_RESERVADA;
            indice_remover(indice, bolsa);
            copiar(r->bolsas[r->quantidade_alocada++], bolsa->id);

            char detalhes[MAX_STR_LEN];
            snprintf(detalhes, sizeof(detalhes), "%.60s -> %.60s", bolsa->id, req.id);
            registrar(historico, ++operacoes, "RESERVAR_BOLSA", detalhes, hoje);
        }

        r->status = (r->quantidade_alocada == req.quantidade) ? STATUS_REQ_ALOCADA : STATUS_REQ_PENDENTE;

        if (r->quantidade_alocada > 0) {
            bool repetido = false;
            for (int d = 0; d < quantidade_destinos; d++) {
                if (strcmp(destinos[d], r->hospital_id) == 0) {
                    repetido = true;
                    break;
                }
            }
            if (!repetido && quantidade_destinos < (int) (sizeof(destinos) / sizeof(destinos[0]))) {
                destinos[quantidade_destinos++] = r->hospital_id;
            }
        }
        processadas++;
    }

    /* 4. Rota de entrega pelos hospitais atendidos. */
    if (rota_saida != NULL && rede != NULL && banco_id != NULL && quantidade_destinos > 0) {
        *rota_saida = rota_vizinho_mais_proximo(rede, banco_id, destinos, quantidade_destinos);
    }

    return processadas;
}

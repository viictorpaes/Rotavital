/* Testes da AV2: os quatro algoritmos e o fluxo integrado, com assert().
 * Se uma verificação falhar, o programa para na linha do erro. */
#include <assert.h>
#include <stdio.h>
#include <string.h>

#include "testes_av2.h"
#include "compatibilidade.h"
#include "lista_estoque.h"
#include "indice_hash.h"
#include "rota_vizinho.h"
#include "alocacao.h"

#define HOJE "2026-11-29"

static BolsaHemocomponente bolsa(const char* id, TipoComponente componente, TipoSanguineo tipo,
                                 const char* validade, StatusBolsa status) {
    BolsaHemocomponente b;
    memset(&b, 0, sizeof(b));
    snprintf(b.id, sizeof(b.id), "%s", id);
    b.tipo_componente = componente;
    b.tipo_sanguineo = tipo;
    snprintf(b.data_coleta, sizeof(b.data_coleta), "%s", "2026-11-01");
    snprintf(b.data_validade, sizeof(b.data_validade), "%s", validade);
    snprintf(b.lote, sizeof(b.lote), "%s", "LOTE-TESTE");
    b.volume_ml = 450.0;
    /* Temperatura no meio da faixa ideal de cada componente. */
    b.temperatura_celsius = (componente == COMPONENTE_HEMACIAS) ? 4.0
                          : (componente == COMPONENTE_PLAQUETAS) ? 22.0 : -25.0;
    snprintf(b.banco_origem_id, sizeof(b.banco_origem_id), "%s", "BS-01");
    b.status = status;
    return b;
}

static void cabecalho(const char* titulo) {
    printf("\n==================================================\n");
    printf("%s\n", titulo);
    printf("==================================================\n");
}

/* Rede do seed do Supabase: BS-01 em estrela até os 6 hospitais, mais 4 ligações entre hospitais. */
static RedeDistribuicao* rede_do_seed(void) {
    RedeDistribuicao* rede = rede_criar(16);
    assert(rede != NULL);
    assert(rede_adicionar_conexao(rede, "BS-01", "HOSP-01", 3.2));
    assert(rede_adicionar_conexao(rede, "BS-01", "hc-pe", 7.8));
    assert(rede_adicionar_conexao(rede, "BS-01", "real-portugues", 2.1));
    assert(rede_adicionar_conexao(rede, "BS-01", "barao-lucena", 1.9));
    assert(rede_adicionar_conexao(rede, "BS-01", "getulio-vargas", 7.1));
    assert(rede_adicionar_conexao(rede, "BS-01", "upa-norte", 8.4));
    assert(rede_adicionar_conexao(rede, "barao-lucena", "hc-pe", 2.4));
    assert(rede_adicionar_conexao(rede, "barao-lucena", "upa-norte", 4.9));
    assert(rede_adicionar_conexao(rede, "real-portugues", "barao-lucena", 4.9));
    assert(rede_adicionar_conexao(rede, "real-portugues", "getulio-vargas", 5.2));
    return rede;
}

static bool perto(double a, double b) {
    return (a - b) < 1e-9 && (b - a) < 1e-9;
}

/* ----------------------------------------------------------------- */
static void testar_matriz_abo(void) {
    cabecalho("[TESTE 4] Matriz de compatibilidade ABO/Rh");

    /* Hemácias: O- doa para todos, AB+ recebe de todos. */
    for (int t = 0; t < NUM_TIPOS_SANGUINEOS; t++) {
        assert(compatibilidade_pode_transfundir(COMPONENTE_HEMACIAS, SANGUE_O_NEGATIVO, (TipoSanguineo) t));
        assert(compatibilidade_pode_transfundir(COMPONENTE_HEMACIAS, (TipoSanguineo) t, SANGUE_AB_POSITIVO));
    }
    /* Incompatíveis clássicos */
    assert(!compatibilidade_pode_transfundir(COMPONENTE_HEMACIAS, SANGUE_A_POSITIVO, SANGUE_B_POSITIVO));
    assert(!compatibilidade_pode_transfundir(COMPONENTE_HEMACIAS, SANGUE_O_POSITIVO, SANGUE_O_NEGATIVO)); /* Rh+ para Rh- */
    assert(!compatibilidade_pode_transfundir(COMPONENTE_HEMACIAS, SANGUE_AB_NEGATIVO, SANGUE_A_NEGATIVO));
    /* Plaquetas seguem a regra das hemácias */
    assert(!compatibilidade_pode_transfundir(COMPONENTE_PLAQUETAS, SANGUE_O_POSITIVO, SANGUE_A_NEGATIVO));
    assert(compatibilidade_pode_transfundir(COMPONENTE_PLAQUETAS, SANGUE_A_NEGATIVO, SANGUE_A_POSITIVO));

    /* Plasma: a regra se inverte. AB doa para todos, O só para O, e o Rh não conta. */
    for (int t = 0; t < NUM_TIPOS_SANGUINEOS; t++) {
        assert(compatibilidade_pode_transfundir(COMPONENTE_PLASMA, SANGUE_AB_POSITIVO, (TipoSanguineo) t));
    }
    assert(!compatibilidade_pode_transfundir(COMPONENTE_PLASMA, SANGUE_O_NEGATIVO, SANGUE_A_POSITIVO));
    assert(compatibilidade_pode_transfundir(COMPONENTE_PLASMA, SANGUE_A_POSITIVO, SANGUE_O_NEGATIVO));
    assert(compatibilidade_pode_transfundir(COMPONENTE_CRIOPRECIPITADO, SANGUE_B_POSITIVO, SANGUE_B_NEGATIVO));
    assert(!compatibilidade_pode_transfundir(COMPONENTE_CRIOPRECIPITADO, SANGUE_B_NEGATIVO, SANGUE_AB_POSITIVO));

    /* Conferência das 64 células: cada matriz tem a quantidade de "sim" da tabela transfusional. */
    int sim_hemacias = 0, sim_plasma = 0;
    for (int d = 0; d < NUM_TIPOS_SANGUINEOS; d++) {
        for (int r = 0; r < NUM_TIPOS_SANGUINEOS; r++) {
            sim_hemacias += MATRIZ_HEMACIAS[d][r];
            sim_plasma += MATRIZ_PLASMA[d][r];
        }
    }
    assert(sim_hemacias == 27);
    assert(sim_plasma == 36);

    printf("-> O- doa hemácias para os 8 tipos; AB+ recebe de todos. [OK]\n");
    printf("-> A+ -> B+, O+ -> O- e AB- -> A- são recusados. [OK]\n");
    printf("-> Plasma invertido: AB doa para todos, O- não doa para A+. [OK]\n");
    printf("-> Matrizes conferidas: 27 combinações para hemácias, 36 para plasma. [OK]\n");
}

/* ----------------------------------------------------------------- */
static void testar_insercao_fefo(void) {
    cabecalho("[TESTE 5] Inserção ordenada por validade (FEFO)");

    ListaEstoque* estoque = lista_estoque_criar();
    assert(estoque != NULL);

    assert(lista_estoque_inserir_fefo(estoque, bolsa("CH-2", COMPONENTE_HEMACIAS, SANGUE_O_POSITIVO, "2026-12-10", STATUS_BOLSA_DISPONIVEL)));
    assert(lista_estoque_inserir_fefo(estoque, bolsa("CH-1", COMPONENTE_HEMACIAS, SANGUE_O_POSITIVO, "2026-12-01", STATUS_BOLSA_DISPONIVEL))); /* início */
    assert(lista_estoque_inserir_fefo(estoque, bolsa("CH-4", COMPONENTE_HEMACIAS, SANGUE_O_POSITIVO, "2026-12-31", STATUS_BOLSA_DISPONIVEL))); /* fim */
    assert(lista_estoque_inserir_fefo(estoque, bolsa("CH-3", COMPONENTE_HEMACIAS, SANGUE_O_POSITIVO, "2026-12-20", STATUS_BOLSA_DISPONIVEL))); /* meio */
    /* Empate de validade com CH-2: o menor id vem antes. */
    assert(lista_estoque_inserir_fefo(estoque, bolsa("CH-0", COMPONENTE_HEMACIAS, SANGUE_O_POSITIVO, "2026-12-10", STATUS_BOLSA_DISPONIVEL)));

    const char* esperado[] = { "CH-1", "CH-0", "CH-2", "CH-3", "CH-4" };
    int i = 0;
    printf("-> Ordem da lista:");
    for (NoBolsa* no = estoque->inicio; no != NULL; no = no->proximo, i++) {
        assert(strcmp(no->dado.id, esperado[i]) == 0);
        printf(" %s(%s)", no->dado.id, no->dado.data_validade);
    }
    printf("\n");
    assert(i == 5 && lista_estoque_tamanho(estoque) == 5);

    /* Remoção da AV1 continua funcionando sobre a lista ordenada. */
    assert(lista_estoque_remover(estoque, "CH-3", NULL));
    assert(strcmp(estoque->inicio->proximo->proximo->proximo->dado.id, "CH-4") == 0);

    lista_estoque_destruir(estoque);
    assert(lista_estoque_inserir_fefo(NULL, bolsa("X", COMPONENTE_PLASMA, SANGUE_A_POSITIVO, "2027-01-01", STATUS_BOLSA_DISPONIVEL)) == NULL);

    printf("-> Inserção no início, no meio e no fim mantém a ordem FEFO. [OK]\n");
    printf("-> Mesma validade: desempate pelo id (CH-0 antes de CH-2). [OK]\n");
}

/* ----------------------------------------------------------------- */
static void testar_indice_hash(void) {
    cabecalho("[TESTE 6] Índice do estoque com tabela hash");

    /* Índice vazio */
    IndiceEstoque* vazio = indice_criar(0);
    assert(vazio != NULL && vazio->capacidade == INDICE_CAPACIDADE_PADRAO);
    assert(indice_buscar(vazio, SANGUE_O_NEGATIVO, COMPONENTE_HEMACIAS) == NULL);
    assert(indice_melhor_compativel(vazio, COMPONENTE_HEMACIAS, SANGUE_A_POSITIVO, HOJE) == NULL);
    indice_destruir(vazio);
    printf("-> Estoque vazio: nenhuma chave e nenhuma bolsa compatível. [OK]\n");

    ListaEstoque* estoque = lista_estoque_criar();
    /* Capacidade 5 de propósito, para forçar colisões. */
    IndiceEstoque* indice = indice_criar(5);
    assert(estoque != NULL && indice != NULL);

    /* (O+,HEMACIAS): chave 6*4+0 = 24 -> balde 4 · (A+,PLASMA): chave 0*4+1 = 1 -> balde 1
     * (B+,HEMACIAS): chave 2*4+0 = 8 -> balde 3   · (O-,PLAQUETAS): 7*4+2 = 30 -> balde 0
     * (A-,PLASMA): chave 1*4+1 = 5 -> balde 0  <- colide com (O-,PLAQUETAS) */
    assert(indice_hash(SANGUE_O_NEGATIVO, COMPONENTE_PLAQUETAS, 5) == indice_hash(SANGUE_A_NEGATIVO, COMPONENTE_PLASMA, 5));

    BolsaHemocomponente dados[] = {
        bolsa("CH-10", COMPONENTE_HEMACIAS, SANGUE_O_POSITIVO, "2026-12-15", STATUS_BOLSA_DISPONIVEL),
        bolsa("CH-11", COMPONENTE_HEMACIAS, SANGUE_O_POSITIVO, "2026-12-05", STATUS_BOLSA_DISPONIVEL),
        bolsa("PL-20", COMPONENTE_PLASMA, SANGUE_A_POSITIVO, "2027-05-01", STATUS_BOLSA_DISPONIVEL),
        bolsa("PQ-30", COMPONENTE_PLAQUETAS, SANGUE_O_NEGATIVO, "2026-12-02", STATUS_BOLSA_DISPONIVEL),
        bolsa("PL-21", COMPONENTE_PLASMA, SANGUE_A_NEGATIVO, "2027-03-01", STATUS_BOLSA_DISPONIVEL),
        bolsa("CH-12", COMPONENTE_HEMACIAS, SANGUE_B_POSITIVO, "2026-12-20", STATUS_BOLSA_DISPONIVEL)
    };
    int n = (int) (sizeof(dados) / sizeof(dados[0]));
    for (int i = 0; i < n; i++) {
        BolsaHemocomponente* guardada = lista_estoque_inserir_fefo(estoque, dados[i]);
        assert(guardada != NULL);
        assert(indice_inserir(indice, guardada));   /* Toda bolsa que entra no estoque entra no índice */
    }

    assert(indice->total_bolsas == 6 && indice->chaves == 5);
    printf("-> 6 bolsas em 5 chaves; fator de carga = %.2f (capacidade 5). [OK]\n", indice_fator_de_carga(indice));

    /* Busca: a lista da chave já vem em FEFO. */
    const NoIndice* o_pos = indice_buscar(indice, SANGUE_O_POSITIVO, COMPONENTE_HEMACIAS);
    assert(o_pos != NULL && strcmp(o_pos->bolsa->id, "CH-11") == 0);
    assert(strcmp(o_pos->proximo->bolsa->id, "CH-10") == 0 && o_pos->proximo->proximo == NULL);
    printf("-> Busca (O+, HEMACIAS): CH-11 (05/12) antes de CH-10 (15/12). [OK]\n");

    /* Colisão: as duas chaves do balde 0 continuam separadas. */
    assert(strcmp(indice_buscar(indice, SANGUE_O_NEGATIVO, COMPONENTE_PLAQUETAS)->bolsa->id, "PQ-30") == 0);
    assert(strcmp(indice_buscar(indice, SANGUE_A_NEGATIVO, COMPONENTE_PLASMA)->bolsa->id, "PL-21") == 0);
    assert(indice_quantidade(indice, SANGUE_A_NEGATIVO, COMPONENTE_PLASMA) == 1);
    printf("-> Colisão no balde 0: (O-, PLAQUETAS) e (A-, PLASMA) achados sem misturar. [OK]\n");

    /* Melhor compatível: receptor AB+ de hemácias aceita O+ e B+; vence a validade mais próxima. */
    BolsaHemocomponente* melhor = indice_melhor_compativel(indice, COMPONENTE_HEMACIAS, SANGUE_AB_POSITIVO, HOJE);
    assert(melhor != NULL && strcmp(melhor->id, "CH-11") == 0);
    /* Receptor A- de hemácias: nenhuma bolsa (só há O+ e B+). */
    assert(indice_melhor_compativel(indice, COMPONENTE_HEMACIAS, SANGUE_A_NEGATIVO, HOJE) == NULL);
    /* Plasma para O-: A+ e A- servem (regra invertida); vence PL-21 (03/2027). */
    melhor = indice_melhor_compativel(indice, COMPONENTE_PLASMA, SANGUE_O_NEGATIVO, HOJE);
    assert(melhor != NULL && strcmp(melhor->id, "PL-21") == 0);
    printf("-> Melhor compatível: AB+ recebe CH-11; A- sem bolsa; plasma O- recebe PL-21. [OK]\n");

    /* Remoção: o índice acompanha a saída da bolsa do estoque. */
    BolsaHemocomponente* ch11 = lista_estoque_buscar_por_id(estoque, "CH-11");
    assert(indice_remover(indice, ch11));
    assert(!indice_remover(indice, ch11));                     /* Já não está lá */
    assert(lista_estoque_remover(estoque, "CH-11", NULL));
    assert(strcmp(indice_buscar(indice, SANGUE_O_POSITIVO, COMPONENTE_HEMACIAS)->bolsa->id, "CH-10") == 0);
    assert(indice->total_bolsas == 5);
    printf("-> Remoção de CH-11 do índice e da lista: CH-10 vira a primeira. [OK]\n");

    /* Vencida e reservada são ignoradas na escolha. */
    BolsaHemocomponente* vencida = lista_estoque_inserir_fefo(estoque,
        bolsa("CH-09", COMPONENTE_HEMACIAS, SANGUE_O_POSITIVO, "2026-11-20", STATUS_BOLSA_DISPONIVEL));
    assert(indice_inserir(indice, vencida));
    melhor = indice_melhor_compativel(indice, COMPONENTE_HEMACIAS, SANGUE_O_POSITIVO, HOJE);
    assert(melhor != NULL && strcmp(melhor->id, "CH-10") == 0);
    printf("-> Bolsa vencida (CH-09, 20/11) é pulada na escolha. [OK]\n");

    /* Fora da faixa de temperatura também é pulada, mesmo vencendo antes. */
    BolsaHemocomponente quente = bolsa("CH-08", COMPONENTE_HEMACIAS, SANGUE_O_POSITIVO, "2026-12-01", STATUS_BOLSA_DISPONIVEL);
    quente.temperatura_celsius = 9.5;
    assert(indice_inserir(indice, lista_estoque_inserir_fefo(estoque, quente)));
    melhor = indice_melhor_compativel(indice, COMPONENTE_HEMACIAS, SANGUE_O_POSITIVO, HOJE);
    assert(melhor != NULL && strcmp(melhor->id, "CH-10") == 0);
    printf("-> Bolsa a 9,5 °C (CH-08, fora de 2 a 6 °C) é pulada na escolha. [OK]\n");

    indice_destruir(indice);
    lista_estoque_destruir(estoque);
}

/* ----------------------------------------------------------------- */
static void testar_vizinho_mais_proximo(void) {
    cabecalho("[TESTE 7] Rota pelo vizinho mais próximo");

    RedeDistribuicao* rede = rede_do_seed();
    const char* hospitais[] = { "HOSP-01", "hc-pe", "real-portugues", "barao-lucena", "getulio-vargas", "upa-norte" };

    RotaEntrega* rota = rota_vizinho_mais_proximo(rede, "BS-01", hospitais, 6);
    assert(rota != NULL);
    const char* ordem[] = { "barao-lucena", "hc-pe", "real-portugues", "getulio-vargas", "HOSP-01", "upa-norte" };
    assert(rota->quantidade_paradas == 6 && rota->quantidade_inalcancaveis == 0);
    printf("-> Paradas:");
    for (int i = 0; i < 6; i++) {
        assert(strcmp(rota->paradas[i], ordem[i]) == 0);
        printf(" %s", rota->paradas[i]);
    }
    printf("\n-> Distância total: %.1f km\n", rota->distancia_total_km);
    /* 1,9 + 2,4 + 6,4 + 5,2 + 10,3 + 10,0 */
    assert(perto(rota->distancia_total_km, 36.2));
    /* De hc-pe para real-portugues o caminho passa por barao-lucena e BS-01. */
    assert(strcmp(rota->caminho[0], "BS-01") == 0);
    assert(strcmp(rota->caminho[3], "barao-lucena") == 0 && strcmp(rota->caminho[4], "BS-01") == 0);
    printf("-> Caminho com os pontos intermediários: %d pontos. [OK]\n", rota->quantidade_caminho);
    rota_destruir(rota);

    /* Ponto sem nenhuma ligação e id que não existe: ficam de fora, sem travar. */
    assert(rede_adicionar_ponto(rede, "ILHA") >= 0);
    const char* com_isolados[] = { "ILHA", "HOSP-01", "NAO-EXISTE" };
    rota = rota_vizinho_mais_proximo(rede, "BS-01", com_isolados, 3);
    assert(rota != NULL);
    assert(rota->quantidade_paradas == 1 && strcmp(rota->paradas[0], "HOSP-01") == 0);
    assert(rota->quantidade_inalcancaveis == 2);
    assert(perto(rota->distancia_total_km, 3.2));
    printf("-> ILHA (sem ligação) e NAO-EXISTE viram inalcançáveis; HOSP-01 é atendido. [OK]\n");
    rota_destruir(rota);

    /* Origem inexistente e lista de destinos vazia. */
    assert(rota_vizinho_mais_proximo(rede, "NAO-EXISTE", hospitais, 6) == NULL);
    rota = rota_vizinho_mais_proximo(rede, "BS-01", NULL, 0);
    assert(rota != NULL && rota->quantidade_paradas == 0 && rota->quantidade_caminho == 1);
    rota_destruir(rota);
    printf("-> Origem inexistente devolve NULL; sem destinos, a rota fica só no BS-01. [OK]\n");

    rede_destruir(rede);
}

/* ----------------------------------------------------------------- */
static RequisicaoHospitalar requisicao(const char* id, const char* hospital, TipoComponente componente,
                                       TipoSanguineo tipo, int quantidade) {
    RequisicaoHospitalar r;
    memset(&r, 0, sizeof(r));
    snprintf(r.id, sizeof(r.id), "%s", id);
    snprintf(r.hospital_id, sizeof(r.hospital_id), "%s", hospital);
    snprintf(r.hospital_nome, sizeof(r.hospital_nome), "%s", hospital);
    r.tipo_componente = componente;
    r.tipo_sanguineo = tipo;
    r.quantidade = quantidade;
    snprintf(r.data_solicitacao, sizeof(r.data_solicitacao), "%s", HOJE);
    r.status = STATUS_REQ_PENDENTE;
    return r;
}

static void testar_fluxo_integrado(void) {
    cabecalho("[TESTE 8] Do pedido à rota: fluxo integrado");

    ListaEstoque* estoque = lista_estoque_criar();
    IndiceEstoque* indice = indice_criar(0);
    FilaRequisicoes* fila = fila_requisicoes_criar();
    PilhaOperacoes* historico = pilha_operacoes_criar();
    RedeDistribuicao* rede = rede_do_seed();
    assert(estoque && indice && fila && historico && rede);

    BolsaHemocomponente dados[] = {
        bolsa("CH-1101", COMPONENTE_HEMACIAS, SANGUE_O_NEGATIVO, "2026-11-30", STATUS_BOLSA_DISPONIVEL),
        bolsa("CH-1102", COMPONENTE_HEMACIAS, SANGUE_O_NEGATIVO, "2026-12-02", STATUS_BOLSA_DISPONIVEL),
        bolsa("CH-1201", COMPONENTE_HEMACIAS, SANGUE_A_POSITIVO, "2026-12-20", STATUS_BOLSA_DISPONIVEL),
        bolsa("CH-1104", COMPONENTE_HEMACIAS, SANGUE_O_NEGATIVO, "2026-11-28", STATUS_BOLSA_DISPONIVEL), /* vencida */
        bolsa("PL-2001", COMPONENTE_PLASMA, SANGUE_AB_POSITIVO, "2027-06-01", STATUS_BOLSA_DISPONIVEL)
    };
    for (int i = 0; i < 5; i++) {
        assert(indice_inserir(indice, lista_estoque_inserir_fefo(estoque, dados[i])));
    }

    /* Ordem de chegada: A+ (2 bolsas) no real-portugues, plasma O+ no HOSP-01,
     * plaquetas B- (não há) na upa-norte. */
    assert(fila_requisicoes_enfileirar(fila, requisicao("REQ-1", "real-portugues", COMPONENTE_HEMACIAS, SANGUE_A_POSITIVO, 2)));
    assert(fila_requisicoes_enfileirar(fila, requisicao("REQ-2", "HOSP-01", COMPONENTE_PLASMA, SANGUE_O_POSITIVO, 1)));
    assert(fila_requisicoes_enfileirar(fila, requisicao("REQ-3", "upa-norte", COMPONENTE_PLAQUETAS, SANGUE_B_NEGATIVO, 1)));

    ResultadoAlocacao resultados[8];
    RotaEntrega* rota = NULL;
    int processadas = alocacao_processar_fila(fila, indice, rede, "BS-01", HOJE, historico, resultados, 8, &rota);
    assert(processadas == 3 && fila_requisicoes_esta_vazia(fila));

    /* REQ-1: A+ pode receber O- e A+. FEFO: CH-1101 (30/11) e depois CH-1102 (02/12);
     * a vencida CH-1104 é pulada e a A+ (20/12) fica para depois. */
    assert(resultados[0].status == STATUS_REQ_ALOCADA && resultados[0].quantidade_alocada == 2);
    assert(strcmp(resultados[0].bolsas[0], "CH-1101") == 0 && strcmp(resultados[0].bolsas[1], "CH-1102") == 0);
    printf("-> REQ-1 (A+, 2 bolsas): %s, %s (O-, vencem primeiro). [OK]\n", resultados[0].bolsas[0], resultados[0].bolsas[1]);

    /* REQ-2: plasma O+ aceita doador AB (regra invertida). */
    assert(resultados[1].status == STATUS_REQ_ALOCADA && strcmp(resultados[1].bolsas[0], "PL-2001") == 0);
    printf("-> REQ-2 (plasma O+): %s, de doador AB+. [OK]\n", resultados[1].bolsas[0]);

    /* REQ-3: sem plaquetas compatíveis, continua PENDENTE. */
    assert(resultados[2].status == STATUS_REQ_PENDENTE && resultados[2].quantidade_alocada == 0);
    printf("-> REQ-3 (plaquetas B-): sem bolsa compatível, segue PENDENTE. [OK]\n");

    /* Reservadas saem do índice e mudam de status na lista. */
    assert(lista_estoque_buscar_por_id(estoque, "CH-1101")->status == STATUS_BOLSA_RESERVADA);
    assert(indice_quantidade(indice, SANGUE_O_NEGATIVO, COMPONENTE_HEMACIAS) == 1); /* sobrou só a vencida */
    assert(pilha_operacoes_tamanho(historico) == 3);
    OperacaoHistorico ultima;
    assert(pilha_operacoes_consultar_topo(historico, &ultima) && strcmp(ultima.detalhes, "PL-2001 -> REQ-2") == 0);
    printf("-> 3 reservas na pilha; a última é '%s'. [OK]\n", ultima.detalhes);

    /* Rota: BS-01 -> real-portugues (2,1) -> HOSP-01 (2,1 + 3,2) = 7,4 km; a upa-norte não entra. */
    assert(rota != NULL && rota->quantidade_paradas == 2);
    assert(strcmp(rota->paradas[0], "real-portugues") == 0 && strcmp(rota->paradas[1], "HOSP-01") == 0);
    assert(perto(rota->distancia_total_km, 7.4));
    printf("-> Rota: BS-01 -> %s -> %s, %.1f km. [OK]\n", rota->paradas[0], rota->paradas[1], rota->distancia_total_km);

    rota_destruir(rota);
    rede_destruir(rede);
    pilha_operacoes_destruir(historico);
    fila_requisicoes_destruir(fila);
    indice_destruir(indice);
    lista_estoque_destruir(estoque);
    printf("-> Estoque, índice, fila, pilha, rede e rota liberados com free(). [OK]\n");
}

void executar_testes_av2(void) {
    testar_matriz_abo();
    testar_insercao_fefo();
    testar_indice_hash();
    testar_vizinho_mais_proximo();
    testar_fluxo_integrado();
}

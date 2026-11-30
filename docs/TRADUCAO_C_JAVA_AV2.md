# Rota Vital — Tradução Comentada C ↔ Java dos Algoritmos
## Projeto Integrador — Algoritmos e Estruturas de Dados · Unidade 2 (AV2)

Jira: [PI3-206](https://csprj-adsr-3p-e1.atlassian.net/browse/PI3-206) · Continuação de [`TRADUCAO_C_JAVA_AV1.md`](TRADUCAO_C_JAVA_AV1.md)

---

## Sumário

A AV2 acrescenta ao Rota Vital os quatro algoritmos que decidem **qual bolsa vai para qual pedido e por onde ela segue**:

| # | Algoritmo | Em C (`c/`) | Em Java (`backend/.../dominio/`) |
| :---: | :--- | :--- | :--- |
| 1 | Compatibilidade ABO/Rh por **matriz** | `compatibilidade.c` | `MatrizDeCompatibilidade` |
| 2 | Priorização **FEFO** por inserção ordenada | `lista_estoque_inserir_fefo` em `lista_estoque.c` | `ListaOrdenadaPorValidade` |
| 3 | Índice do estoque por **tabela hash** | `indice_hash.c` | `IndiceDeEstoque` |
| 4 | Rota pelo **vizinho mais próximo** | `rota_vizinho.c` | `RoteirizadorVizinhoMaisProximo` |
| — | **Fluxo integrado** (pedido → bolsa → rota) | `alocacao.c` | `AlocadorDeBolsas` + `POST /api/v1/alocacoes` |

Cada algoritmo foi escrito primeiro em C99, com memória manual (`malloc`/`calloc`/`free`) e ponteiros explícitos. Depois foi reimplementado em Java 21, dentro do domínio do backend Spring Boot.

O Java segue a **mesma lógica** do C:
- as mesmas matrizes, linha por linha;
- a mesma função de hash e a mesma capacidade;
- a mesma condição de parada na inserção ordenada;
- o mesmo Dijkstra com vetor e a mesma escolha gulosa.

Por isso os testes dos dois lados usam **os mesmos dados e chegam aos mesmos resultados**:

| Cenário | Resultado nos dois lados |
| :--- | :--- |
| Combinações compatíveis | 27 para hemácias e 36 para plasma |
| Rota pelos 6 hospitais do seed | 36,2 km |
| Fluxo integrado | aloca CH-1101 e CH-1102 para um pedido A+ e entrega por uma rota de 7,4 km |

---

## 1. Como os quatro algoritmos se encaixam

```mermaid
flowchart LR
    P["Pedidos dos hospitais<br/>(POST /api/v1/alocacoes)"] --> F["FilaRequisicoes<br/>FIFO · AV1"]
    F -->|"retira na ordem de chegada"| M["① Matriz ABO/Rh<br/>quais doadores servem?"]
    M -->|"até 8 tipos de doador"| H["③ Índice hash<br/>(tipo, componente) → bolsas"]
    H -->|"lista de cada chave já em FEFO"| O["② Primeira apta = vence primeiro"]
    O --> R["Reserva a bolsa<br/>tira do índice · PilhaOperacoes (AV1)"]
    R -->|"hospitais atendidos"| V["④ Vizinho mais próximo<br/>Dijkstra a cada passo"]
    V --> S["Resposta: alocações + rota"]
```

Os algoritmos não ficaram soltos, cada um usa o resultado do outro:
- A matriz (1) diz em quais chaves do índice (3) procurar.
- O índice devolve as bolsas de cada chave já em ordem de validade, por causa da inserção ordenada (2). A primeira bolsa apta é a escolhida.
- Os hospitais que receberam bolsa viram os destinos do vizinho mais próximo (4).
- A fila e a pilha da AV1 continuam em uso: a fila define a ordem de atendimento e a pilha registra as reservas.

---

## 2. Algoritmo 1 — Compatibilidade ABO/Rh por matriz

### Código em C (`c/compatibilidade.c`)
```c
/* Linhas = doador, colunas = receptor:  A+ A- B+ B- AB+ AB- O+ O- */
const bool MATRIZ_HEMACIAS[NUM_TIPOS_SANGUINEOS][NUM_TIPOS_SANGUINEOS] = {
    /* A+  */ { 1, 0, 0, 0, 1, 0, 0, 0 },
    /* A-  */ { 1, 1, 0, 0, 1, 1, 0, 0 },
    /* ... */
    /* O-  */ { 1, 1, 1, 1, 1, 1, 1, 1 }
};
const bool MATRIZ_PLASMA[NUM_TIPOS_SANGUINEOS][NUM_TIPOS_SANGUINEOS] = { /* regra invertida */ };

bool compatibilidade_pode_transfundir(TipoComponente componente,
                                      TipoSanguineo doador, TipoSanguineo receptor) {
    if ((int) doador < 0 || (int) doador >= NUM_TIPOS_SANGUINEOS || /* ... */) {
        return false;
    }
    switch (componente) {
        case COMPONENTE_HEMACIAS:
        case COMPONENTE_PLAQUETAS:       return MATRIZ_HEMACIAS[doador][receptor];
        case COMPONENTE_PLASMA:
        case COMPONENTE_CRIOPRECIPITADO: return MATRIZ_PLASMA[doador][receptor];
    }
    return false;
}
```

### Código em Java (`MatrizDeCompatibilidade.java`)
```java
private static final boolean[][] HEMACIAS = {
        /* A+  */ { S, N, N, N, S, N, N, N },
        /* A-  */ { S, S, N, N, S, S, N, N },
        /* ... */
        /* O-  */ { S, S, S, S, S, S, S, S }
};

public static boolean podeTransfundir(TipoComponente componente, TipoSanguineo doador, TipoSanguineo receptor)
{
    boolean[][] matriz = switch (componente)
    {
        case HEMACIAS, PLAQUETAS -> HEMACIAS;
        case PLASMA, CRIOPRECIPITADO -> PLASMA;
    };
    return matriz[doador.ordinal()][receptor.ordinal()];
}
```

### Por que o Java corresponde ao C

Nos dois lados a regra transfusional virou **dado**, e não cálculo: são duas matrizes 8 × 8, indexadas por `[doador][receptor]`. A consulta é uma única leitura de célula.

- **A posição da célula é a mesma.** O enum `TipoSanguineo` tem a mesma ordem em C e em Java (A+, A-, B+, B-, AB+, AB-, O+, O-). Assim, `matriz[doador.ordinal()][receptor.ordinal()]` no Java aponta para a mesma célula que `MATRIZ_HEMACIAS[doador][receptor]` no C.
- **A escolha da matriz é a mesma.** O `switch` agrupa os componentes do mesmo jeito: plaquetas usam a matriz das hemácias (têm hemácias residuais), e crioprecipitado usa a do plasma.
- **Diferença 1, a validação do índice.** No C, `doador` e `receptor` podem chegar com qualquer inteiro, porque o enum do C não é verificado, e por isso há o teste de faixa antes de ler a matriz. No Java, um `TipoSanguineo` só pode ser um dos 8 valores, então a verificação não é necessária.
- **Diferença 2, o que mudou na classe antiga.** A classe `CompatibilidadeSanguinea`, que antes calculava a regra pelos antígenos, agora só repassa a consulta para a matriz. Os chamadores antigos, como a sugestão de lote da HU-04, passaram a usar a matriz sem nenhuma mudança neles.
- **Como a matriz foi conferida.** O `MatrizDeCompatibilidadeTest` confere as 256 células (8 × 8 × 4 componentes) contra a regra dos antígenos. O `CompatibilidadeSanguineaTest`, que já existia, continua passando.

### Complexidade

| Operação | Tempo | Espaço | Justificativa no código |
| :--- | :---: | :---: | :--- |
| `pode_transfundir` / `podeTransfundir` | **O(1)** | O(1) | Um `switch` e uma leitura `matriz[d][r]`; não há laço. |
| As matrizes | — | O(T²) = 128 booleanos | 2 matrizes de T × T com T = 8 tipos: tamanho fixo, não cresce com o estoque. |

A versão antiga, pelos antígenos, também era O(1), com três comparações. O ganho da matriz não é assintótico. A vantagem é outra: a tabela transfusional fica **visível e auditável** no código, linha a linha, e fica idêntica nas duas linguagens.

---

## 3. Algoritmo 2 — Priorização FEFO por inserção ordenada

### Código em C (`c/lista_estoque.c`)
```c
int lista_estoque_comparar_fefo(const BolsaHemocomponente* a, const BolsaHemocomponente* b) {
    /* AAAA-MM-DD: a ordem alfabética é a ordem cronológica */
    int por_validade = strcmp(a->data_validade, b->data_validade);
    if (por_validade != 0) {
        return por_validade;
    }
    return strcmp(a->id, b->id); /* Empate de validade: desempata pelo id */
}

BolsaHemocomponente* lista_estoque_inserir_fefo(ListaEstoque* lista, BolsaHemocomponente bolsa) {
    NoBolsa* novo = (NoBolsa*) malloc(sizeof(NoBolsa));
    if (novo == NULL) return NULL;
    novo->dado = bolsa;

    NoBolsa* anterior = NULL;
    NoBolsa* atual = lista->inicio;
    while (atual != NULL && lista_estoque_comparar_fefo(&atual->dado, &novo->dado) < 0) {
        anterior = atual;
        atual = atual->proximo;
    }
    novo->proximo = atual;
    if (anterior == NULL) lista->inicio = novo;      /* vence antes de todas */
    else                  anterior->proximo = novo;  /* meio ou fim */
    lista->tamanho++;
    return &novo->dado;
}
```

### Código em Java (`ListaOrdenadaPorValidade.java`)
```java
public static final Comparator<BolsaHemocomponente> ORDEM_FEFO = Comparator
        .comparing(BolsaHemocomponente::getDataValidade)
        .thenComparing(BolsaHemocomponente::getId);

public void inserir(BolsaHemocomponente bolsa)
{
    No novo = new No(bolsa);
    No anterior = null;
    No atual = inicio;
    while (atual != null && ORDEM_FEFO.compare(atual.bolsa, bolsa) < 0)
    {
        anterior = atual;
        atual = atual.proximo;
    }
    novo.proximo = atual;
    if (anterior == null) inicio = novo;
    else                  anterior.proximo = novo;
    tamanho++;
}
```

### Por que o Java corresponde ao C

É o mesmo algoritmo de lista encadeada, com o mesmo par `anterior`/`atual`.

- **O laço é o mesmo.** Ele avança enquanto o nó atual vence **estritamente antes** da bolsa nova (`< 0`) e para no primeiro nó que vence depois ou empata. Então a bolsa nova entra antes desse nó, e os três casos (início, meio e fim) são tratados pelo mesmo `if (anterior == NULL)`.
- **O critério de comparação é o mesmo.** No C, `strcmp` sobre `AAAA-MM-DD` dá a ordem cronológica e o id desempata. No Java, `LocalDate.compareTo` seguido de `thenComparing(getId)` faz exatamente o mesmo.
- **Os resultados conferem.** O teste 5 em C e o `ListaOrdenadaPorValidadeTest` inserem as mesmas bolsas e esperam a mesma ordem: `CH-1, CH-0, CH-2, CH-3, CH-4`. Nessa ordem, CH-0 e CH-2 vencem no mesmo dia, e por isso o id desempata.
- **Diferença 1, valor ou referência.** O nó em C guarda uma **cópia** da bolsa (`novo->dado = bolsa`) e devolve o ponteiro para essa cópia. É esse ponteiro, estável até o `free`, que o índice hash guarda. O nó em Java guarda uma **referência** para a entidade JPA, e com isso a reserva feita pela alocação é a mesma mudança que o Hibernate grava no banco.
- **Diferença 2, liberação de memória.** O C libera cada nó com `free` na remoção e no `destruir`. No Java, o coletor de lixo cuida disso.
- **Onde a estrutura é usada.** No Java, cada chave do índice hash usa uma `ListaOrdenadaPorValidade` para manter as suas bolsas em FEFO, do mesmo jeito que cada `EntradaIndice` do C mantém a sua lista de `NoIndice`.

### Complexidade

| Operação | Melhor caso | Pior caso | Espaço | Justificativa no código |
| :--- | :---: | :---: | :---: | :--- |
| Inserir 1 bolsa | **O(1)** | **O(n)** | O(1) extra | O `while` para no 1º nó quando a bolsa vence antes de todas, e anda os n nós quando vence depois de todas. |
| Pegar a que vence primeiro | **O(1)** | O(1) | — | É o `inicio` da lista: não há busca. |
| Montar a lista com n bolsas | O(n) | **O(n²)** | O(n) | São n inserções, cada uma de custo O(i). É a **ordenação por inserção** feita aos poucos, bolsa a bolsa. |
| Remover por id / referência | O(1) | O(n) | — | O mesmo laço `anterior`/`atual`, comparando o id (C) ou a referência (Java). |

**Por que inserção ordenada, e não ordenar depois.** No estoque, uma bolsa entra uma de cada vez (a cada coleta), mas a consulta "qual vence primeiro?" é feita **toda vez** que chega um pedido.
- Com a inserção ordenada, cada entrada custa O(n) e cada consulta custa **O(1)**.
- Ordenando na hora da consulta, até com um algoritmo O(n log n) como merge sort, quick sort ou heap sort, cada pedido pagaria O(n log n).

Como chegam mais pedidos do que bolsas novas entre dois pedidos, a inserção ordenada é a escolha mais barata. A seção 7 compara com todos os algoritmos de ordenação vistos.

---

## 4. Algoritmo 3 — Índice do estoque por tabela hash

### Código em C (`c/indice_hash.c`)
```c
size_t indice_hash(TipoSanguineo tipo, TipoComponente componente, size_t capacidade) {
    size_t chave = (size_t) tipo * NUM_COMPONENTES + (size_t) componente; /* 0..31, sem repetição */
    return chave % capacidade;
}

static EntradaIndice* procurar_entrada(const IndiceEstoque* indice, TipoSanguineo tipo, TipoComponente componente) {
    EntradaIndice* entrada = indice->baldes[indice_hash(tipo, componente, indice->capacidade)];
    while (entrada != NULL) {                       /* cadeia de colisões do balde */
        if (entrada->tipo_sanguineo == tipo && entrada->componente == componente) return entrada;
        entrada = entrada->proxima;
    }
    return NULL;
}

bool indice_inserir(IndiceEstoque* indice, BolsaHemocomponente* bolsa) {
    EntradaIndice* entrada = procurar_entrada(indice, bolsa->tipo_sanguineo, bolsa->tipo_componente);
    if (entrada == NULL) {                          /* chave nova: entra na frente da cadeia */
        entrada = (EntradaIndice*) malloc(sizeof(EntradaIndice));
        size_t balde = indice_hash(bolsa->tipo_sanguineo, bolsa->tipo_componente, indice->capacidade);
        /* ... */
        entrada->proxima = indice->baldes[balde];
        indice->baldes[balde] = entrada;
        indice->chaves++;
    }
    /* inserção ordenada FEFO na lista de ponteiros da entrada (mesmo laço da seção 3) */
}

BolsaHemocomponente* indice_melhor_compativel(const IndiceEstoque* indice, TipoComponente componente,
                                              TipoSanguineo receptor, const char* hoje) {
    BolsaHemocomponente* melhor = NULL;
    for (int doador = 0; doador < NUM_TIPOS_SANGUINEOS; doador++) {
        if (!compatibilidade_pode_transfundir(componente, (TipoSanguineo) doador, receptor)) continue;
        const NoIndice* no = indice_buscar(indice, (TipoSanguineo) doador, componente);
        while (no != NULL && !apta_para_uso(no->bolsa, hoje)) no = no->proximo;
        if (no != NULL && (melhor == NULL || ganha_de(no->bolsa, melhor, receptor))) melhor = no->bolsa;
    }
    return melhor;
}
```

### Código em Java (`IndiceDeEstoque.java`)
```java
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
        if (entrada.tipoSanguineo == tipo && entrada.componente == componente) return entrada;
        entrada = entrada.proxima;
    }
    return null;
}

public Optional<BolsaHemocomponente> melhorCompativel(TipoComponente componente, TipoSanguineo receptor, LocalDate hoje)
{
    BolsaHemocomponente melhor = null;
    for (TipoSanguineo doador : TipoSanguineo.values())
    {
        if (!MatrizDeCompatibilidade.podeTransfundir(componente, doador, receptor)) continue;
        Entrada entrada = procurarEntrada(doador, componente);
        if (entrada == null) continue;
        Optional<BolsaHemocomponente> candidata = entrada.bolsas.primeira(b -> b.estaAptaParaUso(hoje));
        if (candidata.isPresent() && (melhor == null || ganhaDe(candidata.get(), melhor, receptor))) melhor = candidata.get();
    }
    return Optional.ofNullable(melhor);
}
```

### Por que o Java corresponde ao C

A tabela foi escrita **à mão também no Java**, e não com `java.util.HashMap`, justamente para a equivalência ficar visível:

| Parte | Em C | Em Java |
| :--- | :--- | :--- |
| Vetor de baldes | `calloc(capacidade, sizeof(EntradaIndice*))` | `new Entrada[capacidade]` |
| Uma chave | `EntradaIndice`, com o ponteiro `proxima` para a cadeia de colisões | `Entrada`, com o campo `proxima` |
| Bolsas da chave, em FEFO | lista de `NoIndice` | `ListaOrdenadaPorValidade` |

- **A função de hash é a mesma.** Ela é `(tipo × 4 + componente) mod capacidade` nos dois lados. Como os enums têm a mesma ordem, cada chave cai **no mesmo balde** em C e em Java.
- **As colisões testadas são as mesmas.** Com capacidade 5, (O-, PLAQUETAS) e (A-, PLASMA) caem os dois no balde 0, nos dois testes, e nenhum dos lados mistura essas chaves.
- **A escolha da melhor bolsa é a mesma.** Os dois percorrem os 8 doadores e só olham as chaves que a matriz aceita. Em cada chave pegam a primeira bolsa apta da lista FEFO, ou seja, disponível, na validade e dentro da faixa de temperatura. No empate de validade, os dois preferem o mesmo tipo do receptor, para poupar o O-, e depois o menor id.
- **Diferença 1, o que o índice guarda.** O C guarda ponteiros para as bolsas que moram nos `NoBolsa` da lista de estoque, e por isso o `indice_destruir` libera só os nós do índice. O Java guarda referências para as entidades JPA.
- **Diferença 2, como o índice nasce.** No Java, o `Estoque` monta o índice na primeira consulta, a partir das bolsas que o JPA carregou (`IndiceDeEstoque.das`). Ele refaz o índice se a lista mudar de tamanho por fora e acrescenta a bolsa nova em `adicionarBolsa`. O `buscarDisponiveis`, que antes percorria e filtrava a lista inteira, agora vai direto à chave no índice.

**Por que 43 baldes.** São 8 tipos × 4 componentes = 32 chaves possíveis. Com 43 baldes, que é primo, o fator de carga fica em no máximo 32 / 43 ≈ **0,74**, mesmo com todas as chaves presentes. Isso fica abaixo do limite usual de 0,75 para encadeamento.

Com essa função e essa capacidade, as 32 chaves ocupam **32 baldes diferentes**: o teste `capacidadePadraoNaoTemColisaoEntreAs32Chaves` confere isso. Mesmo assim, o encadeamento continua necessário: com uma capacidade menor (como os 5 baldes do teste) as colisões aparecem, e a tabela continua correta.

### Complexidade

Seja n o total de bolsas, M a capacidade, α = chaves / M o fator de carga e k o número de bolsas de uma chave.

| Operação | Caso médio | Pior caso | Justificativa no código |
| :--- | :---: | :---: | :--- |
| `hash` | O(1) | O(1) | Uma multiplicação, uma soma e um resto. |
| `procurar_entrada` | **O(1 + α)** | O(32) = O(1) | O `while` percorre só a cadeia do balde. No pior caso, todas as 32 chaves no mesmo balde (M = 1), o custo continua limitado por 32. |
| `inserir` | O(1 + α + k) | O(n) | Acha a entrada e depois faz a inserção ordenada na lista da chave (seção 3). O pior caso é o estoque inteiro numa mesma chave, com k = n. |
| `remover` | O(1 + α + k) | O(n) | Acha a entrada e depois anda a lista até a bolsa. |
| `buscar` | O(1 + α) | O(1) | Devolve o início da lista da chave. O Java ainda copia a lista: + O(k). |
| `melhor_compativel` | **O(8·(1 + α) + p)** | O(n) | São no máximo 8 consultas, uma por doador da matriz, mais as p bolsas puladas por estarem vencidas, quentes ou reservadas. O pior caso é todas as bolsas compatíveis estarem inaptas. |
| Espaço | O(M + n) | | M baldes, uma entrada por chave e um nó por bolsa. |

Antes do índice, `buscarDisponiveis` e o `lista_estoque_filtrar_disponiveis` da AV1 faziam **busca sequencial**: O(n) a cada consulta, olhando bolsas de todos os tipos. Com o índice, a consulta passou a olhar só as bolsas da chave pedida, com custo médio constante para achar a chave.

---

## 5. Algoritmo 4 — Rota pelo vizinho mais próximo

### Código em C (`c/rota_vizinho.c`)
```c
static void menores_caminhos(const RedeDistribuicao* rede, int origem, double* distancia, int* anterior, bool* fechado) {
    /* ... todos começam em DISTANCIA_INFINITA; distancia[origem] = 0 ... */
    for (int rodada = 0; rodada < n; rodada++) {
        int u = -1;
        for (int i = 0; i < n; i++)                       /* busca sequencial do menor aberto */
            if (!fechado[i] && distancia[i] < DISTANCIA_INFINITA && (u < 0 || distancia[i] < distancia[u])) u = i;
        if (u < 0) break;                                 /* o resto é inalcançável */
        fechado[u] = true;
        for (int v = 0; v < n; v++) {                     /* relaxa os vizinhos de u */
            double aresta = DIST(rede, u, v);
            if (!fechado[v] && aresta < DISTANCIA_INFINITA && distancia[u] + aresta < distancia[v]) {
                distancia[v] = distancia[u] + aresta;
                anterior[v] = u;
            }
        }
    }
}

/* em rota_vizinho_mais_proximo: */
for (;;) {
    menores_caminhos(rede, atual, distancia, anterior, fechado);
    int escolhido = -1;
    for (int d = 0; d < k; d++)                           /* o destino pendente mais perto */
        if (!visitado[d] && distancia[alvo[d]] < DISTANCIA_INFINITA &&
            (escolhido < 0 || distancia[alvo[d]] < distancia[alvo[escolhido]])) escolhido = d;
    if (escolhido < 0) break;
    /* soma a distância, guarda a parada e reconstrói o trecho pelos 'anterior' */
    atual = alvo[escolhido];
}
```

### Código em Java (`RoteirizadorVizinhoMaisProximo.java`)
```java
while (true)
{
    menoresCaminhos(atual, distancia, tempo, anterior);
    int escolhido = -1;
    for (int d = 0; d < k; d++)
    {
        if (!visitado[d] && distancia[alvo[d]] < INFINITO
                && (escolhido < 0 || distancia[alvo[d]] < distancia[alvo[escolhido]])) escolhido = d;
    }
    if (escolhido < 0) break;
    int destino = alvo[escolhido];
    visitado[escolhido] = true;
    paradas.add(ids.get(destino));
    distanciaTotal += distancia[destino];
    tempoTotal += tempo[destino];
    /* reconstrói o trecho pelos "anterior" e acrescenta ao caminho */
    atual = destino;
}
```

### Por que o Java corresponde ao C

Os dois montam a rede como **matriz de adjacência n × n**. No C ela fica num `double*` alocado com `malloc`; no Java é um `double[][]`. Em ambos, `INFINITO` marca a falta de ligação direta.

- **A heurística é a mesma.** Os dois rodam, a cada passo, o **mesmo Dijkstra com vetor**: escolhem o ponto aberto mais próximo por busca sequencial e relaxam os vizinhos. Depois pegam, entre os destinos ainda não visitados (`alvo[]` e `visitado[]`, nos dois lados), o de menor distância.
- **A reconstrução do caminho é a mesma.** O trecho volta pelo vetor `anterior`, do destino até o ponto atual.
- **O tratamento de destinos sem caminho é o mesmo.** O destino que não existe na rede começa como inalcançável. O que nenhum caminho alcança sobra no fim e entra na mesma lista.
- **Os resultados conferem.** O teste 7 em C e o `RoteirizadorVizinhoMaisProximoTest` usam a rede do `supabase/seed.sql` (BS-01 e os 6 hospitais) e chegam à mesma sequência, barao-lucena → hc-pe → real-portugues → getulio-vargas → HOSP-01 → upa-norte, com **36,2 km**.
- **Diferença 1, o tempo.** O Java soma também o **tempo estimado** de cada trecho, com a coluna `tempo_estimado_min` da tabela `conexao`, porque a API precisa devolver o tempo à tela.
- **Diferença 2, de onde vem a rede.** O Java monta a matriz com a rede carregada do banco pelo `RedeDistribuicaoService`.

**Por que Dijkstra a cada passo, e não só as arestas diretas.** A rede é esparsa, porque nem todo hospital liga direto com os outros. Por exemplo, de hc-pe para real-portugues não existe aresta: o caminho é hc-pe → barao-lucena → BS-01 → real-portugues, com 6,4 km. Se o algoritmo olhasse só as arestas diretas, ele ficaria preso ou escolheria mal.

### Complexidade

Seja n o número de pontos da rede, m o de conexões e k o de destinos da entrega.

| Etapa | Tempo | Espaço | Justificativa no código |
| :--- | :---: | :---: | :--- |
| Montar a matriz | O(n² + m·n) | **O(n²)** | Preencher a n × n custa O(n²), e cada conexão procura os seus 2 pontos por busca sequencial (`rede_indice_do_ponto` / `ids.indexOf`). |
| Um Dijkstra com vetor | **O(n²)** | O(n) | n rodadas × (busca do menor, O(n), + relaxamento, O(n)). |
| Escolher o destino de um passo | O(k) | — | Laço sobre `alvo[]`. |
| Reconstruir um trecho | O(n) | O(n) | Volta pelos `anterior`. |
| **Rota completa** | **O(k · n²)** | O(n² + k·n) | São k passos, cada um com um Dijkstra O(n²) mais O(k + n). Em geral k ≤ n, então o termo k·n² domina. |

Para a rede do seed (n = 7, k = 6), isso dá cerca de 6 × 49 operações por passo. Quando o número de pontos cresce, dá para trocar por:
- **Dijkstra com heap** (a `PriorityQueue` do `RedeDistribuicao.calcularRotaMinima`), com O((n + m) log n) por passo;
- **Floyd–Warshall uma única vez**, com O(n³), e depois a gulosa sobre as distâncias prontas, com O(k²).

O vizinho mais próximo é uma **heurística**: dá uma boa rota rapidamente, mas não garante a menor rota que passa por todos. Garantir a ótima é o problema do caixeiro-viajante, NP-difícil, com O(k!) por força bruta. Para poucas paradas por entrega, como no Rota Vital, a gulosa é a troca certa entre qualidade e custo.

---

## 6. Fluxo integrado — do pedido à rota

### Em C (`c/alocacao.c`) e em Java (`AlocadorDeBolsas.java`)

| Passo | C (`alocacao_processar_fila`) | Java (`AlocadorDeBolsas.processar`) |
| :--- | :--- | :--- |
| 1. Ordem de atendimento | `while (fila_requisicoes_desenfileirar(fila, &req))` | `while ((proxima = fila.retirarProxima()).isPresent())` |
| 2. Escolha da bolsa | `indice_melhor_compativel(indice, comp, tipo, hoje)` | `indice.melhorCompativel(comp, tipo, hoje)` |
| 3. Reserva | `bolsa->status = STATUS_BOLSA_RESERVADA; indice_remover(...)` | `bolsa.reservar(); indice.remover(bolsa)` |
| 3. Histórico | `pilha_operacoes_empilhar(historico, op)` | `historico.registrar("RESERVAR_BOLSA ...")` |
| Status | `ALOCADA` se atendeu tudo, senão `PENDENTE` | `requisicao.marcarComoAlocada()` só se atendeu tudo |
| 4. Rota | `rota_vizinho_mais_proximo(rede, banco_id, destinos, n)` | `roteirizador.calcular(bancoId, destinos)` |

O mesmo cenário roda nos dois testes, o teste 8 em C e o `AlocadorDeBolsasTest`, com os mesmos resultados:

1. **Pedido A+ de 2 bolsas no real-portugues.** Recebe **CH-1101** e **CH-1102**, que são O- e vencem em 30/11 e 02/12. A bolsa O- vencida (CH-1104) é pulada, e a A+ (20/12) fica para depois.
2. **Pedido de plasma O+ no HOSP-01.** Recebe a **PL-2001**, que é AB+, pela regra invertida do plasma.
3. **Pedido de plaquetas B- na upa-norte.** Não há bolsa compatível, e o pedido continua `PENDENTE`.
4. **Rota.** BS-01 → real-portugues → HOSP-01, com **7,4 km**. A upa-norte fica fora da rota porque não recebeu bolsa.

### Na API (`POST /api/v1/alocacoes`)

O `AlocacaoController` recebe `{ bancoId, pedidos[] }`, e o `AlocacaoService` prepara o domínio em uma transação:
- carrega o banco, os hospitais e a rede do banco de dados;
- monta a fila;
- chama o `AlocadorDeBolsas`.

O que a API responde:
- **201:** as alocações e a rota. As bolsas reservadas são gravadas no commit pelo JPA.
- **422:** nenhuma bolsa serviu. A transação é desfeita e nada é reservado.
- **404 e 400:** banco ou hospital inexistente (404) e pedido mal preenchido (400), pelo `TratadorDeErros`.

### Complexidade do fluxo

Para R requisições, Q bolsas pedidas no total e H ≤ R hospitais atendidos:

**O(Q · (8·(1 + α) + p + k)) + O(H · n²)**

- O primeiro termo é a escolha e a reserva de cada bolsa pelo índice (seção 4).
- O segundo é a rota (seção 5).

No serviço Java, ainda entram duas montagens feitas uma vez por chamada: o índice, O(n·k) com a inserção ordenada, e a matriz da rede, O(n² + m·n). Sem o índice, cada uma das Q escolhas seria uma busca sequencial O(n) no estoque inteiro, seguida de uma ordenação por validade.

---

## 7. Comparação com as técnicas de busca e ordenação do semestre

### Busca: onde cada técnica entraria no Rota Vital

| Técnica | Custo para achar as candidatas de um pedido | Custo para manter com bolsas entrando e saindo | No Rota Vital |
| :--- | :---: | :---: | :--- |
| **Busca sequencial** (AV1: `lista_estoque_filtrar_disponiveis`, `Estoque.buscarDisponiveis` antigo) | O(n) por consulta, olhando todos os tipos | O(1) para inserir no início | Simples, mas cada pedido varre o estoque inteiro, mesmo as bolsas que a matriz já descarta. |
| **Busca binária** (vetor ordenado por chave e validade) | O(log n) para achar o início da chave | **O(n)** por inserção ou remoção, porque desloca o vetor | Boa para um estoque que não muda. O estoque recebe e libera bolsas o tempo todo, e cada mudança custaria O(n). |
| **Tabela hash com encadeamento** (adotada) | **O(1 + α)** para achar a chave, mais as p bolsas puladas | O(1 + α + k) com a inserção ordenada | Vai direto às bolsas do tipo e do componente pedidos. Com a matriz, são no máximo 8 chaves por pedido. |

### Ordenação: por que a inserção ordenada, e não ordenar na consulta

| Algoritmo | Custo para ordenar as n bolsas | Estável? | Se fosse usado a cada pedido |
| :--- | :---: | :---: | :--- |
| Bubble sort | O(n²) | sim | O(n²) por pedido: inviável com o estoque crescendo. |
| Selection sort | O(n²) | não | O(n²) por pedido, e ainda pode trocar a ordem de bolsas com a mesma validade. |
| Insertion sort | O(n²); O(n) quase ordenado | sim | É a mesma ideia que adotamos, mas aplicada **uma bolsa por vez, na entrada**, e não no vetor inteiro a cada pedido. |
| Merge sort | O(n log n) | sim | O(n log n) por pedido, mais O(n) de memória auxiliar. |
| Quick sort | O(n log n) médio; O(n²) pior | não | O(n log n) médio por pedido; o pior caso aparece justamente com dados já ordenados. |
| Heap sort | O(n log n) | não | O(n log n) por pedido, ou um heap mantido com O(log n) por entrada. Só que o heap não dá a lista toda em ordem, só a primeira. |
| **Inserção ordenada na entrada** (adotada) | O(k) por bolsa nova, dentro da chave | sim, pelo desempate por id | A consulta custa **O(1)**: a bolsa que vence primeiro é o início da lista da chave. |

A inserção ordenada é o **insertion sort espalhado no tempo**. Em vez de pagar a ordenação a cada pedido, o sistema paga um pouco a cada bolsa que entra, e só dentro da chave dela (k ≤ n), porque o índice já separa por tipo e componente.

O desempate por id deixa a ordem **determinística**: as mesmas bolsas sempre geram a mesma lista, em C e em Java. Por isso os testes dos dois lados podem esperar exatamente a mesma resposta.

---

## 8. Testes

| Onde | O que cobre | Resultado |
| :--- | :--- | :--- |
| `c/testes_av2.c` (chamado pelo `main.c`) | **Teste 4:** matriz, com 27 e 36 combinações, casos compatíveis, incompatíveis e plasma.<br>**Teste 5:** FEFO no início, no meio e no fim, e o empate de validade.<br>**Teste 6:** hash com estoque vazio, colisão forçada, busca, remoção e bolsas vencidas ou quentes.<br>**Teste 7:** vizinho mais próximo no seed, ponto isolado, id inexistente e origem inválida.<br>**Teste 8:** fluxo integrado. | `make` com `-Wall -Wextra -std=c99 -pedantic` **sem avisos**. Todos os `assert` passam.<br>`make valgrind`: **0 vazamentos**, "All heap blocks were freed".<br>Também passa sem erros com `-fsanitize=address,undefined`. |
| `MatrizDeCompatibilidadeTest` | Compatíveis, incompatíveis, as 256 células contra a regra dos antígenos e as contagens 27 e 36. | JUnit 5 |
| `ListaOrdenadaPorValidadeTest` | Início, meio e fim, desempate por id, remoção e `primeira` com filtro. | JUnit 5 |
| `IndiceDeEstoqueTest` | Índice vazio, 32 chaves sem colisão em 43 baldes, colisão forçada, FEFO por chave, melhor compatível, empate (poupa o O-), remoção e bolsas vencidas, quentes ou reservadas. | JUnit 5 |
| `RoteirizadorVizinhoMaisProximoTest` | Rede do seed (36,2 km, 96 min), ponto isolado, id inexistente, origem inválida, sem destinos e destino repetido. | JUnit 5 |
| `AlocadorDeBolsasTest` | O cenário do teste 8 em C, a falta de bolsa compatível e o pedido parcial. | JUnit 5 |
| `AlocacaoApiTest` | `POST /api/v1/alocacoes`: 201 com rota, 422 sem bolsa (nada reservado), 404 e 400. | JUnit 5 + MockMvc |
| Suíte que já existia | `CompatibilidadeSanguineaTest`, `EstoqueTest`, `TesteFluxoTest` e `SugestaoDeLoteTest`, agora passando pela matriz e pelo índice. | `mvn test`: **473 testes, 0 falhas** |

---

## 9. Como executar

```bash
# C: compila, roda os testes e confere a memória
cd c
make run
make valgrind        # Linux: valgrind --leak-check=full

# Java: testes unitários (inclui os da AV2)
cd backend
mvn test

# API: com o backend no ar
curl -X POST http://localhost:8080/api/v1/alocacoes -H "Content-Type: application/json" -d '{
  "bancoId": "BS-01",
  "pedidos": [
    {"hospitalId": "real-portugues", "tipoComponente": "HEMACIAS", "tipoSanguineo": "A_POSITIVO", "quantidade": 2},
    {"hospitalId": "HOSP-01", "tipoComponente": "PLASMA", "tipoSanguineo": "O_POSITIVO", "quantidade": 1}
  ]}'
```

---

## 10. Decisões e limites

- **As requisições não são gravadas no banco.** A tabela `alocacao` do Supabase exige que a bolsa tenha **o mesmo tipo sanguíneo** do pedido (`fk_alocacao_bolsa_compativel`), e isso impede justamente a alocação por compatibilidade, como O- para um paciente A+. Para não alterar o banco compartilhado, o endpoint monta a fila só durante a chamada e grava apenas a reserva das bolsas. Persistir as requisições e as alocações exige uma migração que relaxe essa FK.
- **A rota é uma heurística.** O vizinho mais próximo não garante a rota ótima entre vários hospitais (seção 5). Para um único destino, ele coincide com o menor caminho, que o `GET /api/v1/rotas` (Dijkstra com heap) já calculava.
- **Mesmo resultado, não mesmo código.** O Java usa `Optional`, `List` e `record` onde o C usa `NULL`, vetores e `struct`. A lógica, as estruturas (baldes, cadeias e listas encadeadas) e os resultados dos testes são os mesmos.

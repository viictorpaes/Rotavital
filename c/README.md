<h1 align="center"> Rotavital — Estruturas de Dados em C 🧬🩸<br>
<img src="https://img.shields.io/badge/-C99-020617?style=flat-square&logo=c&logoColor=A8B9CC" height="19"/>
<img src="https://img.shields.io/badge/-GCC_·_Clang-020617?style=flat-square&logo=gnu&logoColor=A8B9CC" height="19"/>
<img src="https://img.shields.io/badge/-Makefile-020617?style=flat-square&logo=gnu&logoColor=A8B9CC" height="19"/>
<img src="https://img.shields.io/badge/-malloc_·_free-020617?style=flat-square&logo=c&logoColor=E0234E" height="19"/>

<img src="https://img.shields.io/badge/AV1-Unidade_1-purple" height="20"/>
<img src="https://img.shields.io/badge/AV2-Unidade_2-purple" height="20"/>
<img src="https://img.shields.io/badge/Testes-8%2F8_passando-22C55E" height="20"/>
<img src="https://img.shields.io/badge/Memory_leaks-0-22C55E" height="20"/>
</h1>

<p align="center">
Implementação original em <b>C99</b> do Projeto Integrador. Na <b>AV1</b>: as três estruturas do domínio
<b>Rota Vital</b> (estoque, fila de requisições e histórico de operações). Na <b>AV2</b>: os quatro algoritmos de
alocação e roteirização (matriz ABO/Rh, FEFO por inserção ordenada, índice hash e vizinho mais próximo) e o fluxo
que os junta. Toda a memória é alocada à mão com <code>malloc</code> e devolvida com <code>free</code>.
</p>

<p align="center">
<a href="../README.md">⬅️ Voltar ao README principal</a> ·
<a href="../docs/TRADUCAO_C_JAVA_AV1.md">🔁 Tradução C ↔ Java (AV1)</a> ·
<a href="../docs/TRADUCAO_C_JAVA_AV2.md">🔁 Tradução C ↔ Java (AV2)</a>
</p>

<h2 align="center" id="estruturas">🧱 Estruturas Implementadas <br>
<img src="https://img.shields.io/badge/Estruturas-111827?style=flat&logo=c&logoColor=A8B9CC" height="22"/>
</h2>

| Estrutura | Papel no domínio | Arquivos | Equivalente em Java |
| :--- | :--- | :--- | :--- |
| 📦 **Lista encadeada simples** | Estoque de bolsas de hemocomponentes | `lista_estoque.h` · `lista_estoque.c` | [`Estoque`](../backend/src/main/java/com/rotavital/estoque/negocio/dominio/Estoque.java) |
| 🏥 **Fila dinâmica (FIFO)** | Requisições hospitalares, atendidas na ordem de chegada | `fila_requisicoes.h` · `fila_requisicoes.c` | [`FilaRequisicoesHospitalares`](../backend/src/main/java/com/rotavital/requisicao/negocio/dominio/FilaRequisicoesHospitalares.java) |
| 🗂️ **Pilha dinâmica (LIFO)** | Histórico de operações, da mais recente para a mais antiga | `pilha_operacoes.h` · `pilha_operacoes.c` | [`PilhaOperacoes<T>`](../backend/src/main/java/com/rotavital/requisicao/negocio/dominio/PilhaOperacoes.java) |

<details>
<summary>▶️📦 <b>Lista encadeada de estoque</b> — <code>NoBolsa</code> · <code>ListaEstoque</code></summary>

<br>

Cada nó (`NoBolsa`) guarda uma `BolsaHemocomponente` e um ponteiro para o próximo. O descritor
(`ListaEstoque`) guarda o ponteiro `inicio` e o `tamanho`.

| Função | O que faz | Custo |
| :--- | :--- | :---: |
| `lista_estoque_criar` | Aloca o descritor da lista vazia (`malloc`) | O(1) |
| `lista_estoque_adicionar` | Insere a bolsa **no início** da lista | O(1) |
| `lista_estoque_buscar_por_id` | Percorre os ponteiros `proximo` até achar o id; `NULL` se não existir | O(n) |
| `lista_estoque_remover` | Religa o nó anterior ao seguinte e libera o nó removido (`free`) | O(n) |
| `lista_estoque_filtrar_disponiveis` | Copia para um buffer as bolsas `DISPONIVEL` do componente e tipo sanguíneo pedidos | O(n) |
| `lista_estoque_tamanho` · `lista_estoque_esta_vazia` | Consultas sobre o descritor | O(1) |
| `lista_estoque_destruir` | Libera nó por nó e depois o descritor | O(n) |

</details>

<details>
<summary>▶️🏥 <b>Fila FIFO de requisições</b> — <code>NoRequisicao</code> · <code>FilaRequisicoes</code></summary>

<br>

O descritor guarda dois ponteiros, `inicio` e `fim`. Por isso tanto enfileirar quanto desenfileirar são O(1).

| Função | O que faz | Custo |
| :--- | :--- | :---: |
| `fila_requisicoes_criar` | Aloca a fila vazia (`malloc`) | O(1) |
| `fila_requisicoes_enfileirar` | Insere no `fim` (enqueue) | O(1) |
| `fila_requisicoes_desenfileirar` | Retira do `inicio` e libera o nó (dequeue); `false` se a fila estiver vazia | O(1) |
| `fila_requisicoes_consultar_proxima` | Lê o `inicio` sem retirar (peek) | O(1) |
| `fila_requisicoes_tamanho` · `fila_requisicoes_esta_vazia` | Consultas sobre o descritor | O(1) |
| `fila_requisicoes_destruir` | Libera todos os nós e a fila | O(n) |

</details>

<details>
<summary>▶️🗂️ <b>Pilha LIFO de operações</b> — <code>NoOperacao</code> · <code>PilhaOperacoes</code></summary>

<br>

O descritor guarda só o ponteiro `topo`: a última operação registrada é a primeira a sair.

| Função | O que faz | Custo |
| :--- | :--- | :---: |
| `pilha_operacoes_criar` | Aloca a pilha vazia (`malloc`) | O(1) |
| `pilha_operacoes_empilhar` | Insere no `topo` (push) | O(1) |
| `pilha_operacoes_desempilhar` | Retira do `topo` e libera o nó (pop); `false` se a pilha estiver vazia | O(1) |
| `pilha_operacoes_consultar_topo` | Lê o `topo` sem retirar (peek) | O(1) |
| `pilha_operacoes_tamanho` · `pilha_operacoes_esta_vazia` | Consultas sobre o descritor | O(1) |
| `pilha_operacoes_destruir` | Libera todos os nós e a pilha | O(n) |

</details>

<h2 align="center" id="algoritmos">🧠 Algoritmos da AV2 <br>
<img src="https://img.shields.io/badge/AV2-Unidade_2-111827?style=flat&logo=c&logoColor=A8B9CC" height="22"/>
</h2>

| Algoritmo | Papel no domínio | Arquivos | Complexidade | Equivalente em Java |
| :--- | :--- | :--- | :---: | :--- |
| 🩸 **Matriz de compatibilidade ABO/Rh** | Quem pode receber de quem, por componente (plasma com a regra invertida) | `compatibilidade.h` · `compatibilidade.c` | O(1) por consulta | [`MatrizDeCompatibilidade`](../backend/src/main/java/com/rotavital/estoque/negocio/dominio/MatrizDeCompatibilidade.java) |
| 📅 **FEFO por inserção ordenada** | Cada bolsa entra já na posição da sua validade (empate: id) | `lista_estoque_inserir_fefo` em `lista_estoque.c` | O(n) inserir · O(1) pegar a 1ª | [`ListaOrdenadaPorValidade`](../backend/src/main/java/com/rotavital/estoque/negocio/dominio/ListaOrdenadaPorValidade.java) |
| #️⃣ **Índice hash do estoque** | (tipo sanguíneo, componente) → bolsas em FEFO; colisões por encadeamento; 43 baldes | `indice_hash.h` · `indice_hash.c` | O(1 + α) achar a chave | [`IndiceDeEstoque`](../backend/src/main/java/com/rotavital/estoque/negocio/dominio/IndiceDeEstoque.java) |
| 🗺️ **Vizinho mais próximo** | Rota de entrega pelos hospitais, com Dijkstra a cada passo sobre a matriz da rede | `rota_vizinho.h` · `rota_vizinho.c` | O(k · n²) | [`RoteirizadorVizinhoMaisProximo`](../backend/src/main/java/com/rotavital/distribuicao/negocio/dominio/RoteirizadorVizinhoMaisProximo.java) |
| 🔗 **Fluxo integrado** | Fila (FIFO) → índice + matriz + FEFO → reserva + pilha → rota | `alocacao.h` · `alocacao.c` | ver o documento | [`AlocadorDeBolsas`](../backend/src/main/java/com/rotavital/requisicao/negocio/dominio/AlocadorDeBolsas.java) · `POST /api/v1/alocacoes` |

A justificativa de cada complexidade, ligada aos laços do código, e a comparação com busca sequencial, busca binária
e os algoritmos de ordenação estão em [`docs/TRADUCAO_C_JAVA_AV2.md`](../docs/TRADUCAO_C_JAVA_AV2.md).

<h2 align="center" id="ponteiros">🧠 Ponteiros na Prática <br>
<img src="https://img.shields.io/badge/-malloc_·_free-111827?style=flat&logo=c&logoColor=E0234E" height="22"/>
</h2>

<p align="center">
Estado das três estruturas no meio do <code>main.c</code>, logo depois das inserções.
Como a lista insere no início, a última bolsa adicionada (<code>CH-1043</code>) fica na frente.
</p>

```mermaid
flowchart LR
    subgraph L["📦 ListaEstoque"]
        LI(["inicio"]) --> B3["CH-1043<br/>RESERVADA"] --> B2["PL-2030<br/>DISPONIVEL"] --> B1["CH-1042<br/>DISPONIVEL"] --> LN(["NULL"])
    end
    subgraph F["🏥 FilaRequisicoes"]
        FI(["inicio"]) --> R1["REQ-001"] --> R2["REQ-002"] --> FN(["NULL"])
        FF(["fim"]) --> R2
    end
    subgraph P["🗂️ PilhaOperacoes"]
        PT(["topo"]) --> O2["OP-102<br/>RESERVAR_BOLSA"] --> O1["OP-101<br/>CRIAR_REQUISICAO"] --> PN(["NULL"])
    end
```

<h2 align="center" id="tipos">🔤 Tipos do Domínio <br>
<img src="https://img.shields.io/badge/-rotavital__tipos.h-111827?style=flat&logo=c&logoColor=A8B9CC" height="22"/>
</h2>

| Tipo | Valores / campos |
| :--- | :--- |
| `TipoComponente` | `HEMACIAS` · `PLASMA` · `PLAQUETAS` · `CRIOPRECIPITADO` |
| `TipoSanguineo` | `A_POSITIVO` · `A_NEGATIVO` · `B_POSITIVO` · `B_NEGATIVO` · `AB_POSITIVO` · `AB_NEGATIVO` · `O_POSITIVO` · `O_NEGATIVO` |
| `StatusBolsa` | `DISPONIVEL` · `RESERVADA` · `EM_TRANSITO` · `DESCARTADA` |
| `StatusRequisicao` | `PENDENTE` · `ALOCADA` · `ATENDIDA` · `CANCELADA` |
| `BolsaHemocomponente` | id, componente, tipo sanguíneo, datas de coleta e validade, lote, volume, temperatura, banco de origem, status |
| `RequisicaoHospitalar` | id, hospital (id e nome), componente, tipo sanguíneo, quantidade, data da solicitação, status |
| `OperacaoHistorico` | id, tipo da operação (ex.: `RESERVAR_BOLSA`), detalhes, data e hora |

> [!NOTE]
> Os nomes dos enums em C levam um prefixo (`COMPONENTE_`, `SANGUE_`, `STATUS_BOLSA_`, `STATUS_REQ_`), já que em C
> todos os valores de enum dividem o mesmo escopo. Os status são uma versão reduzida dos enums Java:
> `StatusBolsa` não tem `ENTREGUE` nem `UTILIZADA`, e `StatusRequisicao` usa `ATENDIDA` no lugar de
> `EM_TRANSITO`/`ENTREGUE`. As datas são texto no formato `AAAA-MM-DD`. Para mostrar os enums na tela,
> `rotavital_tipos.c` converte cada valor em texto (ex.: `SANGUE_O_POSITIVO` → `O+`).

<h2 align="center" id="arquitetura">🏰 Arquitetura dos Arquivos <br>
<img src="https://img.shields.io/badge/Architecture-111827?style=flat-square&logo=instructure&logoColor=white" height="22"/>
</h2>
<pre>
c <img src="https://img.shields.io/badge/-C99-111827?style=flat&logo=c&logoColor=A8B9CC" height="18"/> <img src="https://img.shields.io/badge/-Estruturas_de_Dados_(AV1)-111827?style=flat-square&logo=c&logoColor=A8B9CC" height="18"/>/
├── Makefile <img src="https://img.shields.io/badge/-make_·_make_run_·_make_clean-111827?style=flat&logo=gnu&logoColor=A8B9CC" height="18"/>
├── README.md <img src="https://img.shields.io/badge/-Este_arquivo-111827?style=flat&logo=markdown&logoColor=white" height="18"/>
├── rotavital_tipos.h <img src="https://img.shields.io/badge/-Enums_·_structs_do_domínio-111827?style=flat&logo=c&logoColor=A8B9CC" height="18"/>
├── rotavital_tipos.c <img src="https://img.shields.io/badge/-Enum_→_texto-111827?style=flat&logo=c&logoColor=A8B9CC" height="18"/>
├── lista_estoque.h <img src="https://img.shields.io/badge/-NoBolsa_·_ListaEstoque-111827?style=flat&logo=c&logoColor=A8B9CC" height="18"/>
├── lista_estoque.c <img src="https://img.shields.io/badge/-Lista_encadeada_·_estoque-111827?style=flat&logo=c&logoColor=A8B9CC" height="18"/>
├── fila_requisicoes.h <img src="https://img.shields.io/badge/-NoRequisicao_·_FilaRequisicoes-111827?style=flat&logo=c&logoColor=A8B9CC" height="18"/>
├── fila_requisicoes.c <img src="https://img.shields.io/badge/-Fila_FIFO_·_requisições-111827?style=flat&logo=c&logoColor=A8B9CC" height="18"/>
├── pilha_operacoes.h <img src="https://img.shields.io/badge/-NoOperacao_·_PilhaOperacoes-111827?style=flat&logo=c&logoColor=A8B9CC" height="18"/>
├── pilha_operacoes.c <img src="https://img.shields.io/badge/-Pilha_LIFO_·_histórico-111827?style=flat&logo=c&logoColor=A8B9CC" height="18"/>
├── compatibilidade.h · .c <img src="https://img.shields.io/badge/-AV2_·_Matriz_ABO/Rh-111827?style=flat&logo=c&logoColor=A8B9CC" height="18"/>
├── indice_hash.h · .c <img src="https://img.shields.io/badge/-AV2_·_Tabela_hash-111827?style=flat&logo=c&logoColor=A8B9CC" height="18"/>
├── rota_vizinho.h · .c <img src="https://img.shields.io/badge/-AV2_·_Vizinho_mais_próximo-111827?style=flat&logo=c&logoColor=A8B9CC" height="18"/>
├── alocacao.h · .c <img src="https://img.shields.io/badge/-AV2_·_Fluxo_integrado-111827?style=flat&logo=c&logoColor=A8B9CC" height="18"/>
├── testes_av2.h · .c <img src="https://img.shields.io/badge/-AV2_·_Testes_4_a_8-111827?style=flat&logo=c&logoColor=25A162" height="18"/>
└── main.c <img src="https://img.shields.io/badge/-Testes_com_assert()-111827?style=flat&logo=c&logoColor=25A162" height="18"/>
</pre>

<h2 align="center" id="testes">🧪 Testes <br>
<img src="https://img.shields.io/badge/-main.c_·_assert()-111827?style=flat&logo=c&logoColor=25A162" height="22"/>
</h2>

<p align="center">
O <code>main.c</code> exercita cada estrutura com <code>assert()</code>: se uma verificação falhar, o programa
para na linha do erro. Os ids de exemplo seguem o padrão do backend (<code>CH-1042</code>, <code>BS-01</code>, <code>HOSP-01</code>).
</p>

| Teste | O que valida |
| :--- | :--- |
| 1️⃣ **Lista de estoque** | Insere 3 bolsas; busca `CH-1042` por id; o filtro de `HEMACIAS / O+` devolve só a bolsa disponível e ignora a `RESERVADA`; remove `PL-2030`, que deixa de ser encontrada; libera a lista |
| 2️⃣ **Fila de requisições** | Enfileira 2 requisições; o peek mostra a primeira; desenfileira na ordem de chegada (`REQ-001` → `REQ-002`); desenfileirar com a fila vazia devolve `false` |
| 3️⃣ **Pilha de operações** | Empilha 2 operações; o peek mostra a mais recente; desempilha na ordem inversa (`OP-102` → `OP-101`); desempilhar com a pilha vazia devolve `false` |
| 4️⃣ **Matriz ABO/Rh** (AV2) | O- doa hemácias a todos; A+→B+, O+→O- e AB-→A- recusados; plasma invertido (AB doa a todos, O- não doa a A+); 27 combinações para hemácias e 36 para plasma |
| 5️⃣ **Inserção FEFO** (AV2) | Inserção no início, no meio e no fim; empate de validade desempatado pelo id; remoção da AV1 sobre a lista ordenada |
| 6️⃣ **Índice hash** (AV2) | Índice vazio; colisão forçada com 5 baldes; busca em FEFO; melhor compatível pela matriz; remoção; vencida e fora da faixa puladas |
| 7️⃣ **Vizinho mais próximo** (AV2) | Rede do seed: barao-lucena → hc-pe → real-portugues → getulio-vargas → HOSP-01 → upa-norte, 36,2 km; ponto isolado e id inexistente viram inalcançáveis |
| 8️⃣ **Fluxo integrado** (AV2) | 3 pedidos na fila: A+ recebe CH-1101 e CH-1102 (O-, FEFO), plasma O+ recebe AB+, plaquetas B- fica PENDENTE; rota de 7,4 km |
| 🧠 **Memória** | No fim de cada teste, as estruturas são destruídas com `free`. `make valgrind` (Linux) relata **"All heap blocks were freed -- no leaks are possible"**; o `leaks --atExit` (macOS) relata **0 leaks** |

<details>
<summary>▶️🖥️ <b>Saída do programa</b> (<code>make run</code>)</summary>

```text
##################################################
   ROTA VITAL - ESTRUTURAS DE DADOS EM C (AV1)
   Projeto Integrador - Unidade 1
##################################################

==================================================
[TESTE 1] Lista Encadeada de Estoque (Bolsas)
==================================================
-> 3 bolsas inseridas com sucesso. Tamanho = 3
-> Consulta por ID 'CH-1042': Encontrada (CH-1042, HEMACIAS, O+)
-> Filtragem por disponíveis (HEMACIAS / O+): 1 encontrada(s)
-> Remoção de 'PL-2030': Sucesso. Novo tamanho = 2
-> Memória da lista de estoque completamente liberada via free(). [OK]

==================================================
[TESTE 2] Fila FIFO de Requisições Hospitalares
==================================================
-> 2 requisições enfileiradas. Tamanho = 2
-> Consultar próxima (Peek): REQ-001 (Hospital da Restauracao, HEMACIAS)
-> Desenfileirada 1a (FIFO): REQ-001. Restantes: 1
-> Desenfileirada 2a (FIFO): REQ-002. Restantes: 0
-> Memória da fila de requisições liberada com sucesso via free(). [OK]

==================================================
[TESTE 3] Pilha LIFO de Histórico de Operações
==================================================
-> 2 operações empilhadas. Tamanho = 2
-> Operação mais recente no topo (Peek): OP-102 - RESERVAR_BOLSA
-> Desempilhada 1a (LIFO): OP-102 (RESERVAR_BOLSA). Restantes: 1
-> Desempilhada 2a (LIFO): OP-101 (CRIAR_REQUISICAO). Restantes: 0
-> Memória da pilha de operações liberada com sucesso via free(). [OK]

>>> TODOS OS TESTES EM C EXECUTADOS COM SUCESSO! <<<
```

</details>

<details>
<summary>▶️🖥️ <b>Saída dos testes da AV2</b> (continuação do <code>make run</code>)</summary>

```text
[TESTE 4] Matriz de compatibilidade ABO/Rh
==================================================
-> O- doa hemácias para os 8 tipos; AB+ recebe de todos. [OK]
-> A+ -> B+, O+ -> O- e AB- -> A- são recusados. [OK]
-> Plasma invertido: AB doa para todos, O- não doa para A+. [OK]
-> Matrizes conferidas: 27 combinações para hemácias, 36 para plasma. [OK]

==================================================
[TESTE 5] Inserção ordenada por validade (FEFO)
==================================================
-> Ordem da lista: CH-1(2026-12-01) CH-0(2026-12-10) CH-2(2026-12-10) CH-3(2026-12-20) CH-4(2026-12-31)
-> Inserção no início, no meio e no fim mantém a ordem FEFO. [OK]
-> Mesma validade: desempate pelo id (CH-0 antes de CH-2). [OK]

==================================================
[TESTE 6] Índice do estoque com tabela hash
==================================================
-> Estoque vazio: nenhuma chave e nenhuma bolsa compatível. [OK]
-> 6 bolsas em 5 chaves; fator de carga = 1.00 (capacidade 5). [OK]
-> Busca (O+, HEMACIAS): CH-11 (05/12) antes de CH-10 (15/12). [OK]
-> Colisão no balde 0: (O-, PLAQUETAS) e (A-, PLASMA) achados sem misturar. [OK]
-> Melhor compatível: AB+ recebe CH-11; A- sem bolsa; plasma O- recebe PL-21. [OK]
-> Remoção de CH-11 do índice e da lista: CH-10 vira a primeira. [OK]
-> Bolsa vencida (CH-09, 20/11) é pulada na escolha. [OK]
-> Bolsa a 9,5 °C (CH-08, fora de 2 a 6 °C) é pulada na escolha. [OK]

==================================================
[TESTE 7] Rota pelo vizinho mais próximo
==================================================
-> Paradas: barao-lucena hc-pe real-portugues getulio-vargas HOSP-01 upa-norte
-> Distância total: 36.2 km
-> Caminho com os pontos intermediários: 12 pontos. [OK]
-> ILHA (sem ligação) e NAO-EXISTE viram inalcançáveis; HOSP-01 é atendido. [OK]
-> Origem inexistente devolve NULL; sem destinos, a rota fica só no BS-01. [OK]

==================================================
[TESTE 8] Do pedido à rota: fluxo integrado
==================================================
-> REQ-1 (A+, 2 bolsas): CH-1101, CH-1102 (O-, vencem primeiro). [OK]
-> REQ-2 (plasma O+): PL-2001, de doador AB+. [OK]
-> REQ-3 (plaquetas B-): sem bolsa compatível, segue PENDENTE. [OK]
-> 3 reservas na pilha; a última é 'PL-2001 -> REQ-2'. [OK]
-> Rota: BS-01 -> real-portugues -> HOSP-01, 7.4 km. [OK]
-> Estoque, índice, fila, pilha, rede e rota liberados com free(). [OK]

>>> TODOS OS TESTES EM C EXECUTADOS COM SUCESSO! <<<
```

</details>

<h2 align="center" id="como-executar">🚀 Como Compilar e Executar <br>
<img src="https://img.shields.io/badge/Terminal-111827?style=flat&logo=gnubash&logoColor=white" height="22"/>
</h2>

**Pré-requisitos:** um compilador C (GCC ou Clang) e, de preferência, `make`.

```bash
cd c
make        # compila com -Wall -Wextra -std=c99 -pedantic -g
make run    # compila (se preciso) e roda os testes da AV1 e da AV2
make valgrind  # Linux: roda os testes no valgrind e falha se houver vazamento
make clean  # apaga os .o e o executável rotavital_ed
```

<details>
<summary>🐧🍎 <b>Sem make (Linux / macOS)</b></summary>

```bash
cd c
gcc -Wall -Wextra -std=c99 -pedantic *.c -o rotavital_ed
./rotavital_ed
```

</details>

<details>
<summary>🪟 <b>Windows (PowerShell + MinGW)</b></summary>

```powershell
cd c
gcc -Wall -Wextra -std=c99 -pedantic main.c rotavital_tipos.c lista_estoque.c fila_requisicoes.c pilha_operacoes.c compatibilidade.c indice_hash.c rota_vizinho.c alocacao.c testes_av2.c -o rotavital_ed.exe
.\rotavital_ed.exe
```

</details>

<details>
<summary>🧠 <b>Conferir vazamento de memória</b></summary>

```bash
# macOS
leaks --atExit -- ./rotavital_ed     # esperado: "0 leaks for 0 total leaked bytes."

# Linux
valgrind --leak-check=full ./rotavital_ed
```

</details>

<h2 align="center" id="traducao">🔁 Tradução C ↔ Java <br>
<img src="https://img.shields.io/badge/-C99-111827?style=flat&logo=c&logoColor=A8B9CC" height="22"/>
<img src="https://img.shields.io/badge/-Java_21-111827?style=flat&logo=openjdk&logoColor=orange" height="22"/>
</h2>

<p align="center">
O backend reimplementa as mesmas estruturas em Java orientado a objetos. A comparação linha a linha está em
<a href="../docs/TRADUCAO_C_JAVA_AV1.md"><code>docs/TRADUCAO_C_JAVA_AV1.md</code></a>.
</p>

| Em C | Em Java |
| :--- | :--- |
| `ListaEstoque` + `NoBolsa`, ponteiros manuais | `Estoque`, sobre a lista de bolsas do `BancoDeSangue` |
| `lista_estoque_filtrar_disponiveis(...)` | `Estoque.buscarDisponiveis(...)` |
| `FilaRequisicoes` (`inicio` + `fim`) | `FilaRequisicoesHospitalares` (`ArrayDeque`): `adicionar` · `consultarProxima` · `retirarProxima` |
| `PilhaOperacoes` (`topo`) | `PilhaOperacoes<T>` (`ArrayDeque`): `registrar` · `consultarMaisRecente` · `removerMaisRecente` |
| Retorno `bool` + parâmetro de saída | `Optional<T>` (vazio quando a fila ou a pilha está vazia) |
| `malloc` / `free` | Coletor de lixo da JVM |
| `assert()` no `main.c` | JUnit 5: [`EstoqueTest`](../backend/src/test/java/com/rotavital/estoque/negocio/dominio/EstoqueTest.java) · [`FilaRequisicoesHospitalaresTest`](../backend/src/test/java/com/rotavital/requisicao/negocio/dominio/FilaRequisicoesHospitalaresTest.java) · [`PilhaOperacoesTest`](../backend/src/test/java/com/rotavital/requisicao/negocio/dominio/PilhaOperacoesTest.java) |

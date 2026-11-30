# Roteiro da apresentação — Parte 3 (01/12/2026)

Até 10 minutos de demonstração ao vivo + 5 de perguntas. Qualquer integrante pode ser chamado para explicar qualquer
parte, então todos devem ler a seção [Arquitetura do README](../../README.md#arquitetura) antes.

**Antes de começar:** IDE aberta no repositório, um terminal em `backend/`, o navegador com a aba *Actions* do GitHub
e o site de produção, e o Docker Desktop ligado (os testes de integração sobem um Postgres no Testcontainers).

## 1. Estrutura do código (2 min)

1. Abrir `backend/src/main/java/com/rotavital/` e mostrar um pacote por contexto: `estoque`, `requisicao`,
   `distribuicao`, `captacao`, `atendimento`, `acesso` (+ `compartilhado` e `operacao`).
2. Abrir `estoque/` e mostrar as camadas: `apresentacao` → `negocio/aplicacao` → `negocio/dominio`, e `dados`.
3. Abrir `estoque/negocio/dominio/Bolsa.java`: "esta é a raiz do agregado; não tem nenhuma anotação de JPA".
   Mostrar `reservarPara` e os objetos de valor `Validade`, `Volume`, `Temperatura`, `CodigoDaBolsa`.
4. Abrir `src/main/resources/META-INF/jpa/estoque.orm.xml`: "o mapeamento fica na camada de dados" (ADR 0004).
5. Frase para fechar: "nenhum contexto usa o repositório de outro; quem garante é o `RegrasDeArquiteturaTest`".

## 2. Testes rodando (2 min)

```bash
mvn test -Dtest='ValidadeTest,TemperaturaTest,ReservaDaBolsaTest,RegrasDeArquiteturaTest'
mvn verify -Dtest=ReservaDaBolsaTest -Dsurefire.failIfNoSpecifiedTests=false -Dit.test=AceitacaoIT -Dcucumber.filter.tags=@HU-11
```

- O primeiro roda os testes do domínio sem banco nem Spring (segundos).
- O segundo roda o cenário Gherkin da HU-11 (`src/test/resources/features/hu11_reserva_de_bolsa_apta.feature`) contra a
  API e um Postgres real: 5 cenários verdes.
- Mostrar o ciclo TDD no histórico: `git log --oneline f9f2826~1..ed2a3c1` (vermelho → verde → refatoração).

## 3. Fluxo de ponta a ponta pelo agregado e pelo evento (3 min)

Pelo `curl` (ou Insomnia/Postman), com o header `X-Usuario-Id` de um usuário ADMIN (id da tabela `usuario`):

```bash
API=https://rotavital-api.onrender.com     # ou http://localhost:8080 com npm run docker:local
ADMIN=<id de um usuário ADMIN>
curl -s -X POST "$API/api/v1/hemocomponentes/CH-1042/reserva" -H "Content-Type: application/json" \
     -H "X-Usuario-Id: $ADMIN" -d '{"requisicaoId":"R-001"}'
```

1. `POST /api/v1/hemocomponentes/{id}/reserva` com `{"requisicaoId": "R-001"}` numa bolsa apta → **200**, status
   `RESERVADA`. Mostrar a linha nova em `movimentacao_bolsa` (Supabase → Table Editor).
2. A mesma chamada numa bolsa vencida ou fora da faixa → **422** com a mensagem da invariante. A bolsa continua
   `DISPONIVEL`: quem recusou foi a raiz `Bolsa`, não o controller.
3. Evento entre contextos: descartar uma bolsa em transferência (`PATCH /api/v1/hemocomponentes/{id}` com
   `{"status":"DESCARTADA","categoriaDescarte":"TEMPERATURA_FORA_DO_PADRAO"}`) → a transferência fica `CANCELADA`.
   Explicar: o Estoque publica `BolsaDescartada` e a Distribuição (`CancelamentoDeTransferencia`) escuta.

> Usar só bolsas de teste: a reserva e o descarte gravam no banco de produção.

## 4. Esteira, deploy e teste de fumaça (3 min)

1. Na aba *Actions*, abrir a execução do merge na `main`: **Backend · testes** (unitários, arquitetura, integração e
   Cucumber) → **Imagens Docker** → **Deploy**.
2. Mostrar no resumo do job de deploy o teste de fumaça: versão nova em `/actuator/info`, banco `UP` em
   `/actuator/health` e `site → API → banco` em `/api/v1/pontos`.
3. Abrir o site de produção e a URL da API (estão no README).
4. Se perguntarem do SDD: a spec da HU-11 (`docs/specs/HU-11-reserva-de-bolsa-apta/`) e o `.feature` foram
   escritos na Parte 2, antes do código; os critérios CA1 a CA5 viraram um teste cada em `ReservaDaBolsaTest`.

## Perguntas prováveis

| Pergunta | Resposta curta |
| :--- | :--- |
| Por que o domínio não tem `@Entity`? | Regra 5 da Parte 2: o domínio não depende de framework. O JPA lê o mapeamento do `orm.xml` (ADR 0004). |
| Onde está a regra da HU-11? | Em `Bolsa.reservarPara`. O caso de uso `ReservarBolsa` só confere o papel, carrega e grava. |
| Como um contexto fala com outro? | Pela interface pública em `negocio.aplicacao` (ex.: `ConsultaDeHospitais`) ou por evento (`BolsaDescartada`). |
| O que impede alguém de quebrar as camadas? | O `RegrasDeArquiteturaTest` roda em todo push; teste vermelho não chega ao deploy. |
| O que ainda está acoplado? | O `AlocadorDeBolsas` usa classes do domínio do Estoque e da Distribuição, e algumas relações JPA atravessam contextos. Está no README, como próximo passo. |
| Por que a requisição não é gravada? | A FK `fk_alocacao_bolsa_compativel` exige o mesmo tipo sanguíneo e impediria a alocação por compatibilidade. |

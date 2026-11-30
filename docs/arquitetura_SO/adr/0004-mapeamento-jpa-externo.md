# ADR 0004: Mapeamento JPA em XML na camada de dados, no lugar de `*Entity` + mapeador

Status: aceito · 30/11/2026 · ajusta a forma de cumprir o [ADR 0002](0002-dominio-puro-clean-architecture.md)

## Contexto

O ADR 0002 decidiu que o domínio é Java puro e previa, para isso, uma classe `BolsaEntity` e um `BolsaMapper` por
agregado. Na Parte 3, ao começar pelo Estoque, apareceu o custo real: a `Bolsa` está ligada por JPA ao `BancoDeSangue`
(o estoque do banco é a lista de bolsas dele, `@OneToMany`) e à `TransferenciaDeBolsa` da Distribuição
(`@ManyToOne`). Separar só a `Bolsa` em `BolsaEntity` obrigaria a reescrever o carregamento do estoque, o da
transferência e os 30 testes que montam bolsas, ou deixaria o mapeador convertendo grafos de objetos inteiros. E as
outras dez classes com `@Entity` continuariam presas ao Hibernate.

## Decisão

O JPA continua mapeando as classes do domínio, mas **sem nenhuma anotação nelas**: o mapeamento de cada contexto fica
num arquivo XML da camada de dados, `backend/src/main/resources/META-INF/jpa/<contexto>.orm.xml`, listado em
`spring.jpa.mapping-resources`. O formato é o `orm.xml` do Jakarta Persistence, com a extensão do Hibernate só para o
`jdbc-type-code` (colunas `numeric` e `char(2)` lidas como `double` e `String`).

A porta `BolsaRepository` (em `estoque.negocio.aplicacao`) e o adaptador `BolsaRepositoryJpa` (em `estoque.dados`)
ficam como o ADR 0002 previa; o `adicionar()` do adaptador faz `persist` (INSERT), no lugar do `Persistable` que saiu da
`Bolsa`.

## Consequências

- **Melhora:** as 11 classes de domínio que tinham anotação ficaram puras de uma vez, não só a `Bolsa`. O
  `RegrasDeArquiteturaTest` confere isso em todos os contextos. Nenhuma tabela mudou e os testes de integração
  (schema validado pelo Hibernate no Postgres) continuaram verdes.
- **Piora:** o mapeamento fica longe da classe; renomear um campo exige mexer no XML, e o erro só aparece ao subir o
  contexto (os `*IT` da esteira pegam). O construtor vazio `protected` continua existindo, porque o JPA precisa dele.
- **Alternativa descartada:** `BolsaEntity` + `BolsaMapper` só para o Estoque. Fica para quando um contexto virar
  serviço separado (seção D), que é quando o modelo de persistência precisa mesmo divergir do domínio.

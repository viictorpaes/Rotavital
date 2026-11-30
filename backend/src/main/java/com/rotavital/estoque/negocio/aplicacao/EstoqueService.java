package com.rotavital.estoque.negocio.aplicacao;

import com.rotavital.compartilhado.aplicacao.DadosInvalidosException;
import com.rotavital.compartilhado.aplicacao.RecursoNaoEncontradoException;
import com.rotavital.compartilhado.aplicacao.RegraDeNegocioException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.rotavital.estoque.apresentacao.dto.NovaBolsaHemocomponenteRequest;
import com.rotavital.estoque.negocio.dominio.BancoDeSangue;
import com.rotavital.estoque.negocio.dominio.Bolsa;
import com.rotavital.estoque.negocio.dominio.Estoque;
import com.rotavital.estoque.negocio.dominio.StatusBolsa;
import com.rotavital.estoque.negocio.dominio.CodigoDaBolsa;
import com.rotavital.estoque.negocio.dominio.Temperatura;
import com.rotavital.estoque.negocio.dominio.Validade;
import com.rotavital.estoque.negocio.dominio.ValorInvalidoException;
import com.rotavital.estoque.negocio.dominio.Volume;
import com.rotavital.compartilhado.dominio.TipoComponente;
import com.rotavital.compartilhado.dominio.TipoSanguineo;
import com.rotavital.estoque.dados.BancoDeSangueRepository;
import com.rotavital.operacao.observabilidade.MetricasDeNegocio;

@Service
public class EstoqueService
{
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final int TAMANHO_MAXIMO_PAGINA = 100;

    private final BancoDeSangueRepository bancos;
    private final BolsaRepository bolsas;
    private final Clock relogio;

    @Autowired
    public EstoqueService(BancoDeSangueRepository bancos, BolsaRepository bolsas)
    {
        this(bancos, bolsas, Clock.system(ZoneId.of("America/Recife")));
    }

    // Os testes passam um relógio parado, para o "hoje" do cadastro não mudar com a data em que rodam.
    public EstoqueService(BancoDeSangueRepository bancos, BolsaRepository bolsas, Clock relogio)
    {
        this.bancos = bancos;
        this.bolsas = bolsas;
        this.relogio = relogio;
    }

    /**
     * Bolsas do estoque de um banco de sangue, ordenadas por validade.
     * Vazio quando o banco não existe.
     *
     * A lista de bolsas é carregada do banco de dados só quando é acessada, e o projeto usa
     * open-in-view=false: por isso a leitura acontece aqui, dentro da transação.
     */
    @Transactional(readOnly = true)
    public Optional<List<Bolsa>> buscarBolsas(String bancoId, TipoSanguineo tipoSanguineo)
    {
        return bancos.findById(bancoId).map(banco ->
        {
            Estoque estoque = banco.getEstoque();

            if (tipoSanguineo == null)
            {
                return new ArrayList<>(estoque.getBolsas());
            }

            return estoque.buscarPorTipoSanguineo(tipoSanguineo);
        });
    }

    /**
     * Uma bolsa pelo id. Bolsa inexistente lança RecursoNaoEncontradoException (404 na API),
     * para a consulta, a edição e o descarte responderem a mesma mensagem.
     */
    @Transactional(readOnly = true)
    public Bolsa buscarBolsa(String id)
    {
        return bolsas.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Nenhuma bolsa encontrada com id " + id + "."));
    }

    /**
     * Bolsas de todos os bancos, com filtros opcionais e combináveis, da que vence primeiro para a
     * que vence por último (FEFO). Filtro nulo (ou bancoId em branco) não restringe; nada batendo
     * devolve lista vazia. Página negativa, tamanho fora de 1 a 100 ou página tão alta que
     * page × size passa de Integer.MAX_VALUE lança DadosInvalidosException (400).
     */
    @Transactional(readOnly = true)
    public List<Bolsa> listarBolsas(String bancoId, TipoComponente tipoComponente,
            TipoSanguineo tipoSanguineo, StatusBolsa status, int pagina, int tamanho)
    {
        return listarBolsas(bancoId, tipoComponente, tipoSanguineo, status, false, pagina, tamanho);
    }

    /**
     * Com apenasAtivas (PI3-243) e sem status escolhido, deixa de fora as bolsas que já saíram do
     * estoque (DESCARTADA e UTILIZADA). Com um status escolhido, vale o status.
     */
    @Transactional(readOnly = true)
    public List<Bolsa> listarBolsas(String bancoId, TipoComponente tipoComponente,
            TipoSanguineo tipoSanguineo, StatusBolsa status, boolean apenasAtivas, int pagina, int tamanho)
    {
        List<String> problemas = new ArrayList<>();

        if (pagina < 0)
        {
            problemas.add("O parâmetro 'page' deve ser maior ou igual a 0.");
        }
        if (tamanho < 1 || tamanho > TAMANHO_MAXIMO_PAGINA)
        {
            problemas.add("O parâmetro 'size' deve estar entre 1 e " + TAMANHO_MAXIMO_PAGINA + ".");
        }
        // O deslocamento (page × size) vai para a consulta como int: acima de Integer.MAX_VALUE o
        // Spring Data recusa a consulta, e a API responderia 500 em vez de 400.
        if (problemas.isEmpty() && (long) pagina * tamanho > Integer.MAX_VALUE)
        {
            problemas.add("O parâmetro 'page' é alto demais: page × size deve ser no máximo " + Integer.MAX_VALUE + ".");
        }

        if (!problemas.isEmpty())
        {
            throw new DadosInvalidosException(String.join(" ", problemas));
        }

        String banco = bancoId == null || bancoId.isBlank() ? null : bancoId;

        if (apenasAtivas && status == null)
        {
            return bolsas.buscarAtivasComFiltros(banco, tipoComponente, tipoSanguineo, PageRequest.of(pagina, tamanho));
        }
        return bolsas.buscarComFiltros(banco, tipoComponente, tipoSanguineo, status, PageRequest.of(pagina, tamanho));
    }

    /**
     * Confere os dados de uma bolsa nova antes do cadastro. Campo ausente ou mal preenchido lança
     * DadosInvalidosException (400); dados que quebram uma regra do estoque lançam
     * RegraDeNegocioException (422). A mensagem traz todos os problemas de uma vez, para a tela
     * mostrar tudo o que precisa ser corrigido.
     */
    public void validarNovaBolsa(NovaBolsaHemocomponenteRequest dados, LocalDate hoje)
    {
        List<String> problemas = new ArrayList<>();

        if (dados.tipoComponente() == null)
        {
            problemas.add("O campo 'tipoComponente' é obrigatório.");
        }
        if (dados.tipoSanguineo() == null)
        {
            problemas.add("O campo 'tipoSanguineo' é obrigatório.");
        }
        if (dados.dataColeta() == null)
        {
            problemas.add("O campo 'dataColeta' é obrigatório.");
        }
        if (dados.dataValidade() == null)
        {
            problemas.add("O campo 'dataValidade' é obrigatório.");
        }
        if (dados.loteSintetico() == null || dados.loteSintetico().isBlank())
        {
            problemas.add("O campo 'loteSintetico' é obrigatório.");
        }
        // volumeMl é double: quando o campo não vem no JSON, chega como 0.
        if (dados.volumeMl() <= 0)
        {
            problemas.add("O campo 'volumeMl' é obrigatório e deve ser maior que zero.");
        }
        if (dados.temperaturaCelsius() == null)
        {
            problemas.add("O campo 'temperaturaCelsius' é obrigatório.");
        }
        if (dados.bancoOrigemId() == null || dados.bancoOrigemId().isBlank())
        {
            problemas.add("O campo 'bancoOrigemId' é obrigatório.");
        }

        if (!problemas.isEmpty())
        {
            throw new DadosInvalidosException(String.join(" ", problemas));
        }

        // Daqui em diante todos os campos estão preenchidos; faltam as regras do estoque.
        conferirRegras(problemas, dados.tipoComponente(), dados.dataColeta(), dados.dataValidade(), dados.volumeMl(),
                dados.temperaturaCelsius(), dados.loteSintetico().strip(), null, true, hoje);

        if (bancos.findById(dados.bancoOrigemId()).isEmpty())
        {
            problemas.add("Nenhum banco de sangue encontrado com id " + dados.bancoOrigemId() + ".");
        }

        if (!problemas.isEmpty())
        {
            throw new RegraDeNegocioException(String.join(" ", problemas));
        }
    }

    /**
     * Confere os dados de uma bolsa já cadastrada depois de uma correção, com as mesmas regras do cadastro:
     * prazo de validade do componente, volume, faixa do sensor e lote único. O vencimento só é conferido
     * quando a validade foi corrigida: corrigir a localização de uma bolsa já vencida não esbarra nele.
     * Quebra de regra lança RegraDeNegocioException (422) com todos os problemas de uma vez.
     */
    public void validarCorrecao(Bolsa bolsa, LocalDate dataColeta, LocalDate dataValidade,
            String loteSintetico, double volumeMl, double temperaturaCelsius, LocalDate hoje)
    {
        List<String> problemas = new ArrayList<>();
        boolean validadeCorrigida = !dataValidade.equals(bolsa.getDataValidade());

        conferirRegras(problemas, bolsa.getTipoComponente(), dataColeta, dataValidade, volumeMl, temperaturaCelsius,
                loteSintetico, bolsa.getId(), validadeCorrigida, hoje);

        if (!problemas.isEmpty())
        {
            throw new RegraDeNegocioException(String.join(" ", problemas));
        }
    }

    /**
     * Regras do estoque comuns ao cadastro e à correção. Cada regra quebrada vira uma frase em problemas.
     * idDaPropriaBolsa: na correção, a própria bolsa não conta como lote repetido (no cadastro, null).
     */
    private void conferirRegras(List<String> problemas, TipoComponente componente, LocalDate dataColeta,
            LocalDate dataValidade, double volumeMl, double temperaturaCelsius, String loteSintetico,
            String idDaPropriaBolsa, boolean conferirVencimento, LocalDate hoje)
    {
        if (dataColeta.isAfter(hoje))
        {
            problemas.add("A data de coleta (" + DATA.format(dataColeta)
                    + ") não pode ser depois de hoje (" + DATA.format(hoje) + ").");
        }

        // As regras da própria bolsa ficam nos objetos de valor do domínio (invariantes I4 e I5).
        List<String> problemasDaValidade = Validade.problemas(componente, dataColeta, dataValidade);
        problemas.addAll(problemasDaValidade);
        if (problemasDaValidade.isEmpty() && conferirVencimento
                && new Validade(componente, dataColeta, dataValidade).venceuEm(hoje))
        {
            problemas.add(idDaPropriaBolsa == null
                    ? "A bolsa venceu em " + DATA.format(dataValidade) + " e não pode entrar no estoque."
                    : "A nova validade (" + DATA.format(dataValidade) + ") já passou.");
        }
        Volume.problema(volumeMl).ifPresent(problemas::add);
        Temperatura.problema(temperaturaCelsius).ifPresent(problemas::add);

        boolean loteRepetido = idDaPropriaBolsa == null
                ? bolsas.existsByLoteSinteticoAndTipoComponente(loteSintetico, componente)
                : bolsas.existsByLoteSinteticoAndTipoComponenteAndIdNot(loteSintetico, componente, idDaPropriaBolsa);

        if (loteRepetido)
        {
            problemas.add("Já existe uma bolsa de " + componente + " do lote " + loteSintetico
                    + ": cada doação gera no máximo uma bolsa de cada componente.");
        }
    }

    /**
     * Registra uma bolsa nova no estoque (PI3-179), com status DISPONIVEL. Os dados passam antes por
     * validarNovaBolsa, então os erros são os mesmos 400 e 422 da validação. O id é gerado aqui, a partir
     * da sigla do componente (ex.: a próxima de hemácias depois de CH-1090 é CH-1091).
     */
    @Transactional
    public Bolsa cadastrarBolsa(NovaBolsaHemocomponenteRequest dados)
    {
        validarNovaBolsa(dados, LocalDate.now(relogio));

        // A validação já confirmou que o banco existe; na mesma transação, esta busca não vai de novo ao banco.
        BancoDeSangue banco = bancos.findById(dados.bancoOrigemId())
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Nenhum banco de sangue encontrado com id " + dados.bancoOrigemId() + "."));
        String localizacao = dados.localizacao() == null || dados.localizacao().isBlank()
                ? null
                : dados.localizacao().strip();

        // A raiz do agregado confere de novo as invariantes pelos objetos de valor (I4 a I6).
        TipoComponente componente = dados.tipoComponente();
        Bolsa bolsa = Bolsa.registrar(
                CodigoDaBolsa.de(componente, proximoId(componente)),
                componente,
                dados.tipoSanguineo(),
                new Validade(componente, dados.dataColeta(), dados.dataValidade()),
                dados.loteSintetico().strip(),
                new Volume(dados.volumeMl()),
                new Temperatura(dados.temperaturaCelsius()),
                localizacao,
                banco,
                LocalDate.now(relogio));

        Bolsa salva = bolsas.adicionar(bolsa);
        MetricasDeNegocio.bolsaCadastrada(dados.tipoComponente());
        return salva;
    }

    /**
     * Próximo código livre do componente: o maior já usado dentro da faixa dele, mais um.
     * Códigos fora da faixa (como a bolsa de teste CH-9999) não entram na conta.
     */
    private String proximoId(TipoComponente componente)
    {
        Optional<CodigoDaBolsa> maiorUsado = Optional.empty();
        for (String id : bolsas.buscarIdsComSigla(componente.getSigla()))
        {
            try
            {
                CodigoDaBolsa codigo = CodigoDaBolsa.de(componente, id);
                if (maiorUsado.isEmpty() || codigo.numero() > maiorUsado.get().numero())
                {
                    maiorUsado = Optional.of(codigo);
                }
            }
            catch (ValorInvalidoException foraDaFaixa)
            {
                // Não é um código do componente: ignora.
            }
        }

        try
        {
            return maiorUsado.map(CodigoDaBolsa::proximo).orElseGet(() -> CodigoDaBolsa.primeiro(componente)).valor();
        }
        catch (ValorInvalidoException faixaEsgotada)
        {
            // Limite da faixa de códigos, não erro do servidor: 422 com a explicação (PI3-308).
            throw new RegraDeNegocioException("Os códigos de " + componente + " acabaram (" + componente.getSigla() + "-"
                    + componente.getInicioDaFaixaDeIds() + " a " + maiorUsado.orElseThrow().valor()
                    + "): não é possível cadastrar mais bolsas desse componente.");
        }
    }
}

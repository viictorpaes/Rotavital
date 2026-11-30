package com.rotavital.estoque.negocio.dominio;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import com.rotavital.compartilhado.dominio.TipoComponente;
import com.rotavital.compartilhado.dominio.TipoSanguineo;

/**
 * Raiz do agregado Bolsa (Parte 2 de SO, seção B.2): a única porta de entrada para mudar uma bolsa.
 *
 * <p>Toda mudança de status passa por aqui e confere as invariantes da seção B.3 antes de mudar qualquer
 * coisa: I1 (só transições permitidas), I2 (bolsa vencida só pode ser descartada), I3 (só bolsa apta é
 * reservada ou enviada), I4 e I5 (validade, volume e temperatura válidos, pelos objetos de valor), I6
 * (código combina com o componente, no {@link #registrar}), I7 (descarte com motivo) e I8 (correção só
 * enquanto DISPONIVEL). Cada mudança de status fica registrada numa {@link Movimentacao}.
 *
 * <p>Java puro: o mapeamento para a tabela bolsa_hemocomponente fica em META-INF/jpa/estoque.orm.xml.
 * Outros agregados (banco de sangue, hospital, requisição) entram só pelo id, menos o banco de origem,
 * que é do próprio Estoque.
 */
public class Bolsa
{
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private String id;
    private TipoComponente tipoComponente;
    private TipoSanguineo tipoSanguineo;
    private LocalDate dataColeta;
    private LocalDate dataValidade;
    private String loteSintetico;
    private double volumeMl;
    private double temperaturaCelsius;
    private String localizacao;
    private StatusBolsa status;

    // PI3-243: motivo padronizado, observação e momento do descarte. Nulos enquanto a bolsa não foi descartada.
    private String motivoDescarte;
    private CategoriaDescarte categoriaDescarte;
    private OffsetDateTime dataDescarte;

    private BancoDeSangue bancoOrigem;

    // Hospital onde a bolsa está (PI3-236), só pelo id: o Hospital é da Distribuição. Nulo enquanto a bolsa
    // está no hemocentro de origem ou em trânsito.
    private String hospitalAtualId;

    // Histórico de mudanças de status, na ordem em que aconteceram (só a raiz acrescenta).
    private List<Movimentacao> movimentacoes = new ArrayList<>();

    // Exigido pelo JPA para criar o objeto ao ler do banco; no código, use registrar ou o construtor.
    protected Bolsa()
    {
    }

    /**
     * Cria uma bolsa DISPONIVEL. A validade, o volume e a temperatura passam pelos objetos de valor
     * (invariantes I4 e I5): dado inválido lança ValorInvalidoException e a bolsa não é criada.
     */
    public Bolsa(String id, TipoComponente tipoComponente, TipoSanguineo tipoSanguineo, LocalDate dataColeta,
            LocalDate dataValidade, String loteSintetico, double volumeMl, double temperaturaCelsius,
            String localizacao, BancoDeSangue bancoOrigem)
    {
        Validade validade = new Validade(tipoComponente, dataColeta, dataValidade);
        Volume volume = new Volume(volumeMl);
        Temperatura temperatura = new Temperatura(temperaturaCelsius);

        this.id = id;
        this.tipoComponente = tipoComponente;
        this.tipoSanguineo = tipoSanguineo;
        this.dataColeta = validade.coleta();
        this.dataValidade = validade.vencimento();
        this.loteSintetico = loteSintetico;
        this.volumeMl = volume.mililitros();
        this.temperaturaCelsius = temperatura.celsius();
        this.localizacao = localizacao;
        this.bancoOrigem = bancoOrigem;
        this.status = StatusBolsa.DISPONIVEL;
    }

    /**
     * Registra uma bolsa nova no estoque (PI3-179): além de I4 e I5, o código precisa combinar com o
     * componente (I6, ex.: CH só para hemácias) e a bolsa não pode entrar já vencida.
     */
    public static Bolsa registrar(CodigoDaBolsa codigo, TipoComponente tipoComponente, TipoSanguineo tipoSanguineo,
            Validade validade, String loteSintetico, Volume volume, Temperatura temperatura, String localizacao,
            BancoDeSangue bancoOrigem, LocalDate hoje)
    {
        CodigoDaBolsa.de(tipoComponente, codigo.valor());
        if (validade.venceuEm(hoje))
        {
            throw new ValorInvalidoException("A bolsa venceu em " + DATA.format(validade.vencimento())
                    + " e não pode entrar no estoque.");
        }
        return new Bolsa(codigo.valor(), tipoComponente, tipoSanguineo, validade.coleta(), validade.vencimento(),
                loteSintetico, volume.mililitros(), temperatura.celsius(), localizacao, bancoOrigem);
    }

    // ----------------------------------------------------------------- consultas

    public boolean estaVencida(LocalDate dataReferencia)
    {
        return dataReferencia.isAfter(dataValidade);
    }

    public boolean estaForaDaFaixa()
    {
        return !getTemperatura().dentroDaFaixaDe(tipoComponente);
    }

    public boolean estaDisponivel()
    {
        return status == StatusBolsa.DISPONIVEL;
    }

    /** Bolsa apta (glossário): disponível, dentro da validade (vencer hoje ainda vale) e na faixa de temperatura. */
    public boolean estaAptaParaUso(LocalDate hoje)
    {
        return estaDisponivel() && !estaVencida(hoje) && !estaForaDaFaixa();
    }

    // ----------------------------------------------------------------- comportamentos

    /**
     * HU-11: reserva a bolsa para uma requisição. Só bolsa apta pode ser reservada (invariante I3); a
     * transição (I1) e a validade (I2) são conferidas antes. Se a bolsa recusar, lança
     * MovimentacaoInvalidaException e continua como estava. A movimentação guarda a requisição.
     */
    public void reservarPara(String requisicaoId, LocalDate hoje)
    {
        mudarStatus(StatusBolsa.RESERVADA, hoje, requisicaoId);
    }

    /**
     * Movimenta a bolsa para um novo status (HU-08: reservar, enviar, receber, usar ou descartar).
     * Transição não permitida lança MovimentacaoInvalidaException e mantém o status atual.
     */
    public void alterarStatus(StatusBolsa novoStatus, LocalDate hoje)
    {
        mudarStatus(novoStatus, hoje, null);
    }

    private void mudarStatus(StatusBolsa novoStatus, LocalDate hoje, String requisicaoId)
    {
        conferirTransicao(novoStatus);
        if (novoStatus != StatusBolsa.DESCARTADA && estaVencida(hoje))
        {
            throw new MovimentacaoInvalidaException("A bolsa " + id + " venceu em " + DATA.format(dataValidade)
                    + " e só pode ser descartada.");
        }
        if (novoStatus == StatusBolsa.RESERVADA && estaForaDaFaixa())
        {
            throw new MovimentacaoInvalidaException("A bolsa " + id + " está a " + temperaturaCelsius
                    + " °C, fora da faixa de " + tipoComponente.getTemperaturaMinima() + " °C a "
                    + tipoComponente.getTemperaturaMaxima() + " °C do componente " + tipoComponente
                    + ", e não pode ser reservada.");
        }
        registrarMovimentacao(novoStatus, hoje, requisicaoId);
    }

    private void conferirTransicao(StatusBolsa novoStatus)
    {
        if (!status.podePassarPara(novoStatus))
        {
            throw new MovimentacaoInvalidaException("A bolsa " + id + " está " + status
                    + " e não pode passar para " + novoStatus + ".");
        }
    }

    private void registrarMovimentacao(StatusBolsa novoStatus, LocalDate dia, String requisicaoId)
    {
        movimentacoes.add(new Movimentacao(movimentacoes.size() + 1, status, novoStatus, dia, requisicaoId));
        this.status = novoStatus;
    }

    /**
     * Descarta a bolsa (PI3-243) com o motivo padronizado. A bolsa continua no banco para auditoria e
     * nunca mais sai do status DESCARTADA. "Validade expirada" só vale para bolsa que de fato venceu (I7).
     */
    public void descartar(MotivoDeDescarte motivo, OffsetDateTime quando)
    {
        conferirTransicao(StatusBolsa.DESCARTADA);
        if (motivo.categoria() == CategoriaDescarte.VALIDADE_EXPIRADA && !estaVencida(quando.toLocalDate()))
        {
            throw new MovimentacaoInvalidaException("A bolsa " + id + " vence em " + DATA.format(dataValidade)
                    + ": o motivo \"Validade expirada\" só vale para bolsa vencida.");
        }

        registrarMovimentacao(StatusBolsa.DESCARTADA, quando.toLocalDate(), null);
        this.categoriaDescarte = motivo.categoria();
        this.motivoDescarte = motivo.observacao();
        this.dataDescarte = quando;
    }

    /** O mesmo descarte, com a categoria e a observação soltas (monta o MotivoDeDescarte). */
    public void descartar(CategoriaDescarte categoria, String observacao, OffsetDateTime quando)
    {
        descartar(new MotivoDeDescarte(categoria, observacao), quando);
    }

    /**
     * Confere se os dados de cadastro ainda podem ser corrigidos (I8): só enquanto a bolsa está DISPONIVEL.
     * Depois de reservada, enviada, usada ou descartada, alguém já decidiu com base nesses dados.
     */
    public void conferirSePodeSerCorrigida()
    {
        if (!estaDisponivel())
        {
            throw new EdicaoNaoPermitidaException("A bolsa " + id + " está " + status
                    + " e não pode mais ter os dados corrigidos: só bolsas disponíveis podem ser editadas.");
        }
    }

    /**
     * Corrige dados digitados errado no cadastro. Componente, banco de origem e código não mudam: o
     * código nasce do componente (PQ-3012 é plaqueta). Validade, volume e temperatura passam de novo
     * pelos objetos de valor; o lote único fica no caso de uso, porque envolve outras bolsas.
     */
    public void corrigirCadastro(TipoSanguineo tipoSanguineo, LocalDate dataColeta, LocalDate dataValidade,
            String loteSintetico, double volumeMl, double temperaturaCelsius, String localizacao)
    {
        conferirSePodeSerCorrigida();
        Validade validade = new Validade(tipoComponente, dataColeta, dataValidade);
        Volume volume = new Volume(volumeMl);
        Temperatura temperatura = new Temperatura(temperaturaCelsius);

        this.tipoSanguineo = tipoSanguineo;
        this.dataColeta = validade.coleta();
        this.dataValidade = validade.vencimento();
        this.loteSintetico = loteSintetico;
        this.volumeMl = volume.mililitros();
        this.temperaturaCelsius = temperatura.celsius();
        this.localizacao = localizacao;
    }

    /**
     * Confere se a bolsa pode sair para um hospital (I3): disponível, na validade e com a cadeia fria
     * intacta. Se não puder, lança MovimentacaoInvalidaException dizendo o motivo.
     */
    public void conferirEnvio(LocalDate hoje)
    {
        if (!estaDisponivel())
        {
            throw new MovimentacaoInvalidaException("A bolsa " + id + " está " + status + " e não pode ser enviada.");
        }
        if (estaVencida(hoje))
        {
            throw new MovimentacaoInvalidaException("A bolsa " + id + " venceu em " + DATA.format(dataValidade)
                    + " e não pode ser enviada.");
        }
        if (estaForaDaFaixa())
        {
            throw new MovimentacaoInvalidaException("A bolsa " + id + " está a " + temperaturaCelsius
                    + " °C, fora da faixa ideal, e não pode ser enviada.");
        }
    }

    /** Sai do estoque para o hospital (PI3-236), pelo mesmo caminho de status de toda bolsa. */
    public void despacharPara(String hospitalId, String nomeDoHospital, LocalDate hoje)
    {
        conferirEnvio(hoje);
        alterarStatus(StatusBolsa.RESERVADA, hoje);
        alterarStatus(StatusBolsa.EM_TRANSITO, hoje);
        this.localizacao = "Em transporte refrigerado → " + nomeDoHospital;
    }

    /** Chegou ao hospital (PI3-236): a partir daqui, é onde a bolsa está. */
    public void receberEm(String hospitalId, String nomeDoHospital, LocalDate hoje)
    {
        alterarStatus(StatusBolsa.ENTREGUE, hoje);
        this.hospitalAtualId = hospitalId;
        this.localizacao = nomeDoHospital;
    }

    // ----------------------------------------------------------------- objetos de valor

    public Validade getValidade()
    {
        return new Validade(tipoComponente, dataColeta, dataValidade);
    }

    public Volume getVolume()
    {
        return new Volume(volumeMl);
    }

    public Temperatura getTemperatura()
    {
        return new Temperatura(temperaturaCelsius);
    }

    public List<Movimentacao> getMovimentacoes()
    {
        return Collections.unmodifiableList(movimentacoes);
    }

    public Optional<Movimentacao> ultimaMovimentacao()
    {
        return movimentacoes.isEmpty() ? Optional.empty() : Optional.of(movimentacoes.get(movimentacoes.size() - 1));
    }

    // ----------------------------------------------------------------- dados

    public String getId()
    {
        return id;
    }

    public TipoComponente getTipoComponente()
    {
        return tipoComponente;
    }

    public TipoSanguineo getTipoSanguineo()
    {
        return tipoSanguineo;
    }

    public LocalDate getDataColeta()
    {
        return dataColeta;
    }

    public LocalDate getDataValidade()
    {
        return dataValidade;
    }

    public String getLoteSintetico()
    {
        return loteSintetico;
    }

    public double getVolumeMl()
    {
        return volumeMl;
    }

    public double getTemperaturaCelsius()
    {
        return temperaturaCelsius;
    }

    public String getLocalizacao()
    {
        return localizacao;
    }

    public StatusBolsa getStatus()
    {
        return status;
    }

    public String getMotivoDescarte()
    {
        return motivoDescarte;
    }

    public CategoriaDescarte getCategoriaDescarte()
    {
        return categoriaDescarte;
    }

    public OffsetDateTime getDataDescarte()
    {
        return dataDescarte;
    }

    public BancoDeSangue getBancoOrigem()
    {
        return bancoOrigem;
    }

    public String getHospitalAtualId()
    {
        return hospitalAtualId;
    }

    @Override
    public String toString()
    {
        return "Bolsa[" + id + "] " + tipoComponente + " " + tipoSanguineo + " válida até " + dataValidade + " - " + status;
    }
}

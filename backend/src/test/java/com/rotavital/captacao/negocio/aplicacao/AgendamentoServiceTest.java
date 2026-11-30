package com.rotavital.captacao.negocio.aplicacao;

import com.rotavital.estoque.negocio.aplicacao.ConsultaDeBancos;

import com.rotavital.acesso.negocio.aplicacao.AcessoNegadoException;
import com.rotavital.acesso.negocio.aplicacao.IdentificacaoService;
import com.rotavital.compartilhado.aplicacao.DadosInvalidosException;
import com.rotavital.compartilhado.aplicacao.RecursoNaoEncontradoException;
import com.rotavital.compartilhado.aplicacao.RegraDeNegocioException;
import com.rotavital.testes.RepositorioFalso;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rotavital.captacao.apresentacao.dto.NovoAgendamentoRequest;
import com.rotavital.compartilhado.config.RelogioConfig;
import com.rotavital.captacao.negocio.dominio.AgendaDoHemocentro;
import com.rotavital.captacao.negocio.dominio.AgendamentoDoacao;
import com.rotavital.estoque.negocio.dominio.BancoDeSangue;
import com.rotavital.captacao.negocio.dominio.CampanhaDoacao;
import com.rotavital.compartilhado.dominio.Endereco;
import com.rotavital.atendimento.negocio.dominio.Gravidade;
import com.rotavital.distribuicao.negocio.dominio.Hospital;
import com.rotavital.atendimento.negocio.dominio.Paciente;
import com.rotavital.acesso.negocio.dominio.PapelUsuario;
import com.rotavital.atendimento.negocio.dominio.Sexo;
import com.rotavital.captacao.negocio.dominio.StatusAgendamento;
import com.rotavital.compartilhado.dominio.TipoComponente;
import com.rotavital.compartilhado.dominio.TipoSanguineo;
import com.rotavital.acesso.negocio.dominio.Usuario;
import com.rotavital.captacao.dados.AgendamentoDoacaoRepository;
import com.rotavital.estoque.dados.BancoDeSangueRepository;
import com.rotavital.captacao.dados.CampanhaDoacaoRepository;
import com.rotavital.acesso.dados.UsuarioRepository;

// Agendar, remarcar e fechar agendamentos de uma campanha (PI3-192), com os repositórios em memória.
public class AgendamentoServiceTest
{
    private static final ZoneOffset RECIFE = ZoneOffset.ofHours(-3);
    // Segunda-feira, 02/11/2026, 10h em Recife.
    private static final OffsetDateTime AGORA = OffsetDateTime.of(2026, 11, 2, 10, 0, 0, 0, RECIFE);
    // Quarta-feira, 04/11/2026, 09h30: dentro do expediente.
    private static final OffsetDateTime QUARTA = OffsetDateTime.of(2026, 11, 4, 9, 30, 0, 0, RECIFE);

    private final Usuario medico = new Usuario(UUID.randomUUID(), null, "Dra. Ana Lima", PapelUsuario.MEDICO, "HS-01", null);
    private final Usuario admin = new Usuario(UUID.randomUUID(), null, "Equipe técnica", PapelUsuario.ADMIN, null, null);
    private final Usuario doador = new Usuario(UUID.randomUUID(), null, "João Doador", PapelUsuario.DOADOR, null,
            TipoSanguineo.O_NEGATIVO);
    private final Usuario outroDoador = new Usuario(UUID.randomUUID(), null, "Rita Doadora", PapelUsuario.DOADOR, null,
            TipoSanguineo.A_POSITIVO);
    private final BancoDeSangue banco = new BancoDeSangue("BS-01", "Hemope Central", new Endereco("Recife/PE", -8.06, -34.88));

    private CampanhaDoacao campanha;
    private AgendamentoDoacao agendamentoExistente;
    private boolean doadorJaTemAgendamento;
    // Doadores já marcados no horário consultado (vagas) e os agendamentos do dia (lista de horários).
    private long ocupadosNoHorario;
    private List<AgendamentoDoacao> agendamentosDoDia = List.of();
    private AgendamentoService servico;

    @BeforeEach
    public void montarServico()
    {
        Hospital hospital = new Hospital("HS-01", "Hospital da Restauração", new Endereco("Recife/PE", -8.05, -34.89));
        Paciente paciente = new Paciente(hospital, "Maria Souza", Sexo.FEMININO, LocalDate.of(1990, 5, 10),
                TipoSanguineo.O_NEGATIVO, TipoComponente.HEMACIAS, 2, "Cirurgia cardíaca", Gravidade.CRITICO, AGORA);
        campanha = new CampanhaDoacao(paciente, medico, AGORA.minusDays(3));
        agendamentoExistente = new AgendamentoDoacao(doador, banco, campanha, QUARTA, AGORA.minusDays(1));

        List<Usuario> todos = List.of(medico, admin, doador, outroDoador);
        UsuarioRepository usuarios = RepositorioFalso.respondendo(UsuarioRepository.class, "findById",
                argumentos -> todos.stream().filter(usuario -> usuario.getId().equals(argumentos[0])).findFirst());
        CampanhaDoacaoRepository campanhas = RepositorioFalso.respondendo(CampanhaDoacaoRepository.class, "findById",
                argumentos -> Optional.of(campanha));
        BancoDeSangueRepository bancos = RepositorioFalso.respondendo(BancoDeSangueRepository.class, "findById",
                argumentos -> Optional.ofNullable("BS-01".equals(argumentos[0]) ? banco : null));
        AgendamentoDoacaoRepository agendamentos = RepositorioFalso.respondendo(AgendamentoDoacaoRepository.class, Map.of(
                "save", argumentos -> argumentos[0],
                "findById", argumentos -> Optional.of(agendamentoExistente),
                "existsByDoadorIdAndStatus", argumentos -> doadorJaTemAgendamento,
                "findByCampanhaIdOrderByAgendadoParaAsc", argumentos -> List.of(agendamentoExistente),
                "countByBancoIdAndStatusAndAgendadoPara", argumentos -> ocupadosNoHorario,
                "findByBancoIdAndStatusAndAgendadoParaBetween", argumentos -> agendamentosDoDia));

        servico = new AgendamentoService(agendamentos, campanhas, new ConsultaDeBancos(bancos), new IdentificacaoService(usuarios),
                Clock.fixed(AGORA.toInstant(), RelogioConfig.FUSO));
    }

    @Test
    public void doadorAgendaNaCampanhaAtiva()
    {
        AgendamentoDoacao agendamento = servico.agendar(doador.getId(), UUID.randomUUID(),
                new NovoAgendamentoRequest("BS-01", QUARTA));

        Assertions.assertEquals(StatusAgendamento.AGENDADO, agendamento.getStatus());
        Assertions.assertSame(doador, agendamento.getDoador());
        Assertions.assertSame(campanha, agendamento.getCampanha());
        Assertions.assertSame(banco, agendamento.getBanco());
        Assertions.assertEquals(QUARTA, agendamento.getAgendadoPara());
        Assertions.assertEquals(AGORA, agendamento.getCriadoEm());
    }

    @Test
    public void medicoEAdminNaoAgendam()
    {
        NovoAgendamentoRequest pedido = new NovoAgendamentoRequest("BS-01", QUARTA);

        AcessoNegadoException erro = Assertions.assertThrows(AcessoNegadoException.class,
                () -> servico.agendar(medico.getId(), UUID.randomUUID(), pedido));
        Assertions.assertThrows(AcessoNegadoException.class, () -> servico.agendar(admin.getId(), UUID.randomUUID(), pedido));

        Assertions.assertEquals("Só doador pode agendar doação.", erro.getMessage());
    }

    @Test
    public void camposAusentesEBancoInexistenteSaoRecusados()
    {
        DadosInvalidosException vazio = Assertions.assertThrows(DadosInvalidosException.class,
                () -> servico.agendar(doador.getId(), UUID.randomUUID(), new NovoAgendamentoRequest(" ", null)));
        DadosInvalidosException semBanco = Assertions.assertThrows(DadosInvalidosException.class,
                () -> servico.agendar(doador.getId(), UUID.randomUUID(), new NovoAgendamentoRequest("BS-99", QUARTA)));

        Assertions.assertEquals("O campo 'bancoId' é obrigatório. O campo 'agendadoPara' é obrigatório.", vazio.getMessage());
        Assertions.assertEquals("Nenhum banco de sangue encontrado com id BS-99.", semBanco.getMessage());
    }

    @Test
    public void horarioNoPassadoNoDomingoOuForaDoExpedienteERecusado()
    {
        for (OffsetDateTime horario : List.of(
                AGORA.minusHours(1),
                OffsetDateTime.of(2026, 11, 8, 10, 0, 0, 0, RECIFE),
                OffsetDateTime.of(2026, 11, 4, 6, 59, 0, 0, RECIFE),
                OffsetDateTime.of(2026, 11, 4, 19, 1, 0, 0, RECIFE)))
        {
            Assertions.assertThrows(RegraDeNegocioException.class,
                    () -> servico.agendar(doador.getId(), UUID.randomUUID(), new NovoAgendamentoRequest("BS-01", horario)),
                    horario.toString());
        }
    }

    @Test
    public void horarioEmOutroFusoEConferidoNoHorarioDeRecife()
    {
        // 12h30 UTC = 09h30 em Recife: dentro do expediente.
        OffsetDateTime emUtc = QUARTA.withOffsetSameInstant(ZoneOffset.UTC);

        AgendamentoDoacao agendamento = servico.agendar(doador.getId(), UUID.randomUUID(),
                new NovoAgendamentoRequest("BS-01", emUtc));

        Assertions.assertEquals(StatusAgendamento.AGENDADO, agendamento.getStatus());
    }

    @Test
    public void campanhaEncerradaNaoRecebeAgendamento()
    {
        campanha.encerrar(AGORA.minusHours(2));

        RegraDeNegocioException erro = Assertions.assertThrows(RegraDeNegocioException.class,
                () -> servico.agendar(doador.getId(), UUID.randomUUID(), new NovoAgendamentoRequest("BS-01", QUARTA)));

        Assertions.assertEquals("A campanha de Maria Souza foi encerrada e não recebe mais agendamentos.", erro.getMessage());
    }

    @Test
    public void doadorComAgendamentoEmAbertoNaoMarcaOutro()
    {
        doadorJaTemAgendamento = true;

        Assertions.assertThrows(RegraDeNegocioException.class,
                () -> servico.agendar(doador.getId(), UUID.randomUUID(), new NovoAgendamentoRequest("BS-01", QUARTA)));
    }

    @Test
    public void doadorRemarcaOProprioAgendamento()
    {
        OffsetDateTime sabado = OffsetDateTime.of(2026, 11, 7, 18, 0, 0, 0, RECIFE);

        AgendamentoDoacao agendamento = servico.remarcar(doador.getId(), UUID.randomUUID(), sabado);

        Assertions.assertEquals(sabado, agendamento.getAgendadoPara());
    }

    @Test
    public void ninguemRemarcaAgendamentoDeOutroDoadorNemOMedico()
    {
        Assertions.assertThrows(AcessoNegadoException.class,
                () -> servico.remarcar(outroDoador.getId(), UUID.randomUUID(), QUARTA.plusDays(1)));
        Assertions.assertThrows(AcessoNegadoException.class,
                () -> servico.remarcar(medico.getId(), UUID.randomUUID(), QUARTA.plusDays(1)));
    }

    @Test
    public void doadorSoCancela()
    {
        AcessoNegadoException erro = Assertions.assertThrows(AcessoNegadoException.class,
                () -> servico.mudarStatus(doador.getId(), UUID.randomUUID(), StatusAgendamento.REALIZADO));
        Assertions.assertTrue(erro.getMessage().startsWith("O doador só pode cancelar"));

        AgendamentoDoacao agendamento = servico.mudarStatus(doador.getId(), UUID.randomUUID(), StatusAgendamento.CANCELADO);

        Assertions.assertEquals(StatusAgendamento.CANCELADO, agendamento.getStatus());
    }

    @Test
    public void medicoRegistraDoacaoFeita()
    {
        AgendamentoDoacao agendamento = servico.mudarStatus(medico.getId(), UUID.randomUUID(), StatusAgendamento.REALIZADO);

        Assertions.assertEquals(StatusAgendamento.REALIZADO, agendamento.getStatus());
    }

    @Test
    public void faltaSoDepoisDoHorarioMarcado()
    {
        RegraDeNegocioException erro = Assertions.assertThrows(RegraDeNegocioException.class,
                () -> servico.mudarStatus(medico.getId(), UUID.randomUUID(), StatusAgendamento.FALTOU));

        Assertions.assertEquals("A falta só pode ser registrada depois do horário marcado (04/11/2026 às 09:30).",
                erro.getMessage());
    }

    @Test
    public void agendamentoFechadoNaoMudaMais()
    {
        agendamentoExistente.mudarStatus(StatusAgendamento.CANCELADO);

        RegraDeNegocioException erro = Assertions.assertThrows(RegraDeNegocioException.class,
                () -> servico.mudarStatus(medico.getId(), UUID.randomUUID(), StatusAgendamento.REALIZADO));
        Assertions.assertThrows(RegraDeNegocioException.class,
                () -> servico.remarcar(doador.getId(), UUID.randomUUID(), QUARTA.plusDays(1)));

        Assertions.assertEquals("O agendamento já foi cancelado e não pode mais ser alterado.", erro.getMessage());
    }

    @Test
    public void statusAgendadoOuAusenteERecusado()
    {
        Assertions.assertThrows(DadosInvalidosException.class,
                () -> servico.mudarStatus(medico.getId(), UUID.randomUUID(), StatusAgendamento.AGENDADO));
        Assertions.assertThrows(DadosInvalidosException.class,
                () -> servico.mudarStatus(medico.getId(), UUID.randomUUID(), null));
    }

    @Test
    public void doadorNaoVeAgendamentosDaCampanha()
    {
        Assertions.assertThrows(AcessoNegadoException.class,
                () -> servico.listarDaCampanha(doador.getId(), UUID.randomUUID()));
        Assertions.assertEquals(List.of(agendamentoExistente), servico.listarDaCampanha(admin.getId(), UUID.randomUUID()));
    }

    @Test
    public void horarioForaDaAgendaDeMeiaEmMeiaHoraERecusado()
    {
        OffsetDateTime quebrado = OffsetDateTime.of(2026, 11, 4, 9, 10, 0, 0, RECIFE);

        RegraDeNegocioException erro = Assertions.assertThrows(RegraDeNegocioException.class,
                () -> servico.agendar(doador.getId(), UUID.randomUUID(), new NovoAgendamentoRequest("BS-01", quebrado)));

        Assertions.assertEquals("O horário escolhido (04/11/2026 às 09:10) não está na agenda do hemocentro: "
                + "escolha um horário de meia em meia hora, como 09:00 ou 09:30.", erro.getMessage());
    }

    @Test
    public void horarioLotadoNaoRecebeMaisDoador()
    {
        ocupadosNoHorario = AgendaDoHemocentro.VAGAS_POR_HORARIO;

        RegraDeNegocioException erro = Assertions.assertThrows(RegraDeNegocioException.class,
                () -> servico.agendar(doador.getId(), UUID.randomUUID(), new NovoAgendamentoRequest("BS-01", QUARTA)));

        Assertions.assertEquals("O horário 04/11/2026 às 09:30 já está lotado no Hemope Central. Escolha outro horário.",
                erro.getMessage());
    }

    @Test
    public void remarcarParaOMesmoHorarioLotadoNaoContaODoadorDuasVezes()
    {
        // As 3 vagas de quarta 09h30 incluem a do próprio doador.
        ocupadosNoHorario = AgendaDoHemocentro.VAGAS_POR_HORARIO;

        AgendamentoDoacao mesmo = servico.remarcar(doador.getId(), UUID.randomUUID(), QUARTA);
        Assertions.assertEquals(QUARTA, mesmo.getAgendadoPara());

        Assertions.assertThrows(RegraDeNegocioException.class,
                () -> servico.remarcar(doador.getId(), UUID.randomUUID(), QUARTA.plusMinutes(30)));
    }

    @Test
    public void horariosDoDiaMostramAsVagasQueSobram()
    {
        agendamentosDoDia = List.of(
                new AgendamentoDoacao(doador, banco, campanha, QUARTA, AGORA),
                // Mesmo instante em UTC: conta no horário das 09h30 de Recife.
                new AgendamentoDoacao(outroDoador, banco, campanha, QUARTA.withOffsetSameInstant(ZoneOffset.UTC), AGORA));

        List<HorarioDaAgenda> horarios = servico.horariosDoDia("BS-01", QUARTA.toLocalDate());

        Assertions.assertEquals(25, horarios.size());
        Assertions.assertEquals(OffsetDateTime.of(2026, 11, 4, 7, 0, 0, 0, RECIFE), horarios.get(0).inicio());
        Assertions.assertEquals(OffsetDateTime.of(2026, 11, 4, 19, 0, 0, 0, RECIFE), horarios.get(24).inicio());

        HorarioDaAgenda nove = horarios.get(5);
        Assertions.assertEquals(new HorarioDaAgenda(QUARTA, 1, true), nove);
        Assertions.assertEquals(AgendaDoHemocentro.VAGAS_POR_HORARIO, horarios.get(4).vagasRestantes());
    }

    @Test
    public void horariosQueJaPassaramOuNoDomingoNaoSaoOferecidos()
    {
        // Hoje (segunda, 10h): 07h às 10h já passaram; 10h30 em diante, não.
        List<HorarioDaAgenda> hoje = servico.horariosDoDia("BS-01", AGORA.toLocalDate());

        Assertions.assertFalse(hoje.get(6).disponivel(), "10:00");
        Assertions.assertTrue(hoje.get(7).disponivel(), "10:30");
        Assertions.assertEquals(List.of(), servico.horariosDoDia("BS-01", LocalDate.of(2026, 11, 8)));
    }

    @Test
    public void horariosDeHemocentroInexistenteOuSemDataSaoRecusados()
    {
        Assertions.assertThrows(RecursoNaoEncontradoException.class,
                () -> servico.horariosDoDia("BS-99", QUARTA.toLocalDate()));
        Assertions.assertThrows(DadosInvalidosException.class, () -> servico.horariosDoDia("BS-01", null));
    }
}

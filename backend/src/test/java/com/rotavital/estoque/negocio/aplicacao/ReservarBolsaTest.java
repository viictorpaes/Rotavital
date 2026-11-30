package com.rotavital.estoque.negocio.aplicacao;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rotavital.acesso.dados.UsuarioRepository;
import com.rotavital.acesso.negocio.aplicacao.AcessoNegadoException;
import com.rotavital.acesso.negocio.aplicacao.IdentificacaoService;
import com.rotavital.acesso.negocio.dominio.PapelUsuario;
import com.rotavital.acesso.negocio.dominio.Usuario;
import com.rotavital.compartilhado.aplicacao.DadosInvalidosException;
import com.rotavital.compartilhado.aplicacao.RecursoNaoEncontradoException;
import com.rotavital.compartilhado.aplicacao.RegraDeNegocioException;
import com.rotavital.compartilhado.dominio.Endereco;
import com.rotavital.compartilhado.dominio.TipoComponente;
import com.rotavital.compartilhado.dominio.TipoSanguineo;
import com.rotavital.estoque.negocio.dominio.BancoDeSangue;
import com.rotavital.estoque.negocio.dominio.Bolsa;
import com.rotavital.estoque.negocio.dominio.StatusBolsa;
import com.rotavital.testes.RepositorioFalso;

// HU-11 no caso de uso: o BolsaRepository é um falso em memória, sem Spring e sem banco.
public class ReservarBolsaTest
{
    private static final LocalDate HOJE = LocalDate.of(2026, 10, 1);
    private static final Clock RELOGIO = Clock.fixed(Instant.parse("2026-10-01T15:00:00Z"), ZoneId.of("America/Recife"));

    private final Usuario admin = new Usuario(UUID.randomUUID(), null, "Marina", PapelUsuario.ADMIN, "BS-01", null);
    private final Usuario medico = new Usuario(UUID.randomUUID(), null, "Dra. Ana", PapelUsuario.MEDICO, "BS-01", null);

    private Bolsa apta;
    private Bolsa quente;
    private ReservarBolsa reservarBolsa;

    @BeforeEach
    public void criarCasoDeUso()
    {
        BancoDeSangue banco = new BancoDeSangue("BS-01", "Hemope Central", new Endereco("Recife/PE", -8.05, -34.88));
        apta = new Bolsa("CH-1042", TipoComponente.HEMACIAS, TipoSanguineo.O_NEGATIVO, HOJE.minusDays(10),
                HOJE.plusDays(19), "LOTE-1", 450.0, 4.0, "R1", banco);
        quente = new Bolsa("CH-1077", TipoComponente.HEMACIAS, TipoSanguineo.A_POSITIVO, HOJE.minusDays(10),
                HOJE.plusDays(24), "LOTE-2", 450.0, 9.5, "R1", banco);
        Map<String, Bolsa> bolsas = Map.of(apta.getId(), apta, quente.getId(), quente);
        BolsaRepository repositorio = RepositorioFalso.respondendo(BolsaRepository.class, "findById",
                argumentos -> Optional.ofNullable(bolsas.get(argumentos[0])));
        Map<UUID, Usuario> pessoas = Map.of(admin.getId(), admin, medico.getId(), medico);
        UsuarioRepository usuarios = RepositorioFalso.respondendo(UsuarioRepository.class, "findById",
                argumentos -> Optional.ofNullable(pessoas.get(argumentos[0])));

        reservarBolsa = new ReservarBolsa(repositorio, new IdentificacaoService(usuarios), RELOGIO);
    }

    @Test
    public void adminReservaBolsaAptaParaARequisicao()
    {
        Bolsa reservada = reservarBolsa.reservar(admin.getId(), "CH-1042", " R-001 ");

        Assertions.assertEquals(StatusBolsa.RESERVADA, reservada.getStatus());
        Assertions.assertEquals("R-001", reservada.ultimaMovimentacao().orElseThrow().getRequisicaoId());
    }

    @Test
    public void recusaDaBolsaViraRegraDeNegocioENaoMudaNada()
    {
        RegraDeNegocioException erro = Assertions.assertThrows(RegraDeNegocioException.class,
                () -> reservarBolsa.reservar(admin.getId(), "CH-1077", "R-001"));

        Assertions.assertTrue(erro.getMessage().contains("fora da faixa de 2.0 °C a 6.0 °C"));
        Assertions.assertEquals(StatusBolsa.DISPONIVEL, quente.getStatus());
    }

    @Test
    public void soOAdminReserva()
    {
        Assertions.assertThrows(AcessoNegadoException.class,
                () -> reservarBolsa.reservar(medico.getId(), "CH-1042", "R-001"));
        Assertions.assertEquals(StatusBolsa.DISPONIVEL, apta.getStatus());
    }

    @Test
    public void bolsaInexistenteERequisicaoEmBranco()
    {
        Assertions.assertThrows(RecursoNaoEncontradoException.class,
                () -> reservarBolsa.reservar(admin.getId(), "CH-9999", "R-001"));
        Assertions.assertThrows(DadosInvalidosException.class,
                () -> reservarBolsa.reservar(admin.getId(), "CH-1042", "  "));
    }
}

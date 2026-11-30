package com.rotavital.estoque.negocio.aplicacao;

import com.rotavital.estoque.negocio.dominio.BolsaDescartada;

import java.util.List;

import java.util.ArrayList;

import com.rotavital.acesso.negocio.aplicacao.AcessoNegadoException;
import com.rotavital.acesso.negocio.aplicacao.IdentificacaoService;
import com.rotavital.acesso.negocio.aplicacao.UsuarioNaoIdentificadoException;
import com.rotavital.compartilhado.aplicacao.DadosInvalidosException;
import com.rotavital.compartilhado.aplicacao.RecursoNaoEncontradoException;
import com.rotavital.compartilhado.aplicacao.RegraDeNegocioException;
import com.rotavital.testes.RepositorioFalso;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rotavital.estoque.negocio.dominio.BancoDeSangue;
import com.rotavital.estoque.negocio.dominio.Bolsa;
import com.rotavital.estoque.negocio.dominio.CategoriaDescarte;
import com.rotavital.compartilhado.dominio.Endereco;
import com.rotavital.acesso.negocio.dominio.PapelUsuario;
import com.rotavital.estoque.negocio.dominio.StatusBolsa;
import com.rotavital.compartilhado.dominio.TipoComponente;
import com.rotavital.compartilhado.dominio.TipoSanguineo;
import com.rotavital.acesso.negocio.dominio.Usuario;
import com.rotavital.estoque.negocio.aplicacao.BolsaRepository;
import com.rotavital.acesso.dados.UsuarioRepository;

// PI3-243: só o admin descarta, sempre com motivo padronizado, e a data vem do relógio.
public class DescarteDeBolsaServiceTest
{
    private static final LocalDate HOJE = LocalDate.of(2026, 10, 1);
    private static final Clock RELOGIO = Clock.fixed(Instant.parse("2026-10-01T15:00:00Z"), ZoneId.of("America/Recife"));

    private final Usuario admin = new Usuario(UUID.randomUUID(), null, "Admin Rota Vital", PapelUsuario.ADMIN, null, null);
    private final Usuario medico = new Usuario(UUID.randomUUID(), null, "Dra. Ana", PapelUsuario.MEDICO, "BS-01", null);

    private final List<Object> eventos = new ArrayList<>();
    private Bolsa bolsa;
    private MovimentacaoDeBolsaService servico;

    @BeforeEach
    public void criarServico()
    {
        BancoDeSangue banco = new BancoDeSangue("BS-01", "Hemope Central", new Endereco("Recife/PE", -8.05, -34.88));
        bolsa = new Bolsa("CH-1042", TipoComponente.HEMACIAS, TipoSanguineo.O_NEGATIVO,
                HOJE.minusDays(5), HOJE.plusDays(30), "LOTE-0001", 450.0, 4.0, "R1", banco);

        BolsaRepository bolsas = RepositorioFalso.respondendo(BolsaRepository.class, "findById",
                argumentos -> Optional.ofNullable("CH-1042".equals(argumentos[0]) ? bolsa : null));
        Map<UUID, Usuario> pessoas = Map.of(admin.getId(), admin, medico.getId(), medico);
        UsuarioRepository usuarios = RepositorioFalso.respondendo(UsuarioRepository.class, "findById",
                argumentos -> Optional.ofNullable(pessoas.get(argumentos[0])));

        servico = new MovimentacaoDeBolsaService(bolsas, bolsaId -> false, eventos::add, new IdentificacaoService(usuarios), RELOGIO);
    }

    @Test
    public void descartePublicaOEventoBolsaDescartadaParaADistribuicao()
    {
        servico.descartar(admin.getId(), "CH-1042", CategoriaDescarte.BOLSA_DANIFICADA, null);

        Assertions.assertEquals(List.of(new BolsaDescartada("CH-1042", CategoriaDescarte.BOLSA_DANIFICADA,
                OffsetDateTime.now(RELOGIO))), eventos);
    }

    @Test
    public void descarteRecusadoNaoPublicaEvento()
    {
        Assertions.assertThrows(RegraDeNegocioException.class, () -> servico.descartar(admin.getId(), "CH-1042",
                CategoriaDescarte.VALIDADE_EXPIRADA, null));

        Assertions.assertTrue(eventos.isEmpty());
    }

    @Test
    public void adminDescartaComMotivoObservacaoEDataDoRelogio()
    {
        Bolsa descartada = servico.descartar(admin.getId(), "CH-1042",
                CategoriaDescarte.TEMPERATURA_FORA_DO_PADRAO, "  Geladeira R1 marcou 9 °C  ");

        Assertions.assertEquals(StatusBolsa.DESCARTADA, descartada.getStatus());
        Assertions.assertEquals(CategoriaDescarte.TEMPERATURA_FORA_DO_PADRAO, descartada.getCategoriaDescarte());
        Assertions.assertEquals("Geladeira R1 marcou 9 °C", descartada.getMotivoDescarte());
        Assertions.assertEquals(OffsetDateTime.now(RELOGIO), descartada.getDataDescarte());
    }

    @Test
    public void observacaoEmBrancoFicaVazia()
    {
        servico.descartar(admin.getId(), "CH-1042", CategoriaDescarte.BOLSA_DANIFICADA, "   ");

        Assertions.assertNull(bolsa.getMotivoDescarte());
    }

    @Test
    public void medicoNaoDescarta()
    {
        AcessoNegadoException erro = Assertions.assertThrows(AcessoNegadoException.class,
                () -> servico.descartar(medico.getId(), "CH-1042", CategoriaDescarte.BOLSA_DANIFICADA, null));

        Assertions.assertEquals("Só admin pode descartar uma bolsa.", erro.getMessage());
        Assertions.assertEquals(StatusBolsa.DISPONIVEL, bolsa.getStatus());
    }

    @Test
    public void semUsuarioNaoDescarta()
    {
        Assertions.assertThrows(UsuarioNaoIdentificadoException.class,
                () -> servico.descartar(null, "CH-1042", CategoriaDescarte.BOLSA_DANIFICADA, null));
    }

    @Test
    public void motivoEObrigatorio()
    {
        DadosInvalidosException erro = Assertions.assertThrows(DadosInvalidosException.class,
                () -> servico.descartar(admin.getId(), "CH-1042", null, "Rompeu"));

        Assertions.assertEquals("Escolha o motivo do descarte (categoriaDescarte): "
                + "VALIDADE_EXPIRADA, TEMPERATURA_FORA_DO_PADRAO, BOLSA_DANIFICADA ou OUTRO.", erro.getMessage());
    }

    @Test
    public void outroExigeObservacao()
    {
        DadosInvalidosException erro = Assertions.assertThrows(DadosInvalidosException.class,
                () -> servico.descartar(admin.getId(), "CH-1042", CategoriaDescarte.OUTRO, " "));

        Assertions.assertEquals("Descreva o motivo do descarte quando ele for \"Outro\".", erro.getMessage());
    }

    @Test
    public void observacaoTemNoMaximo500Caracteres()
    {
        Assertions.assertThrows(DadosInvalidosException.class,
                () -> servico.descartar(admin.getId(), "CH-1042", CategoriaDescarte.OUTRO, "x".repeat(501)));
        Assertions.assertDoesNotThrow(
                () -> servico.descartar(admin.getId(), "CH-1042", CategoriaDescarte.OUTRO, "x".repeat(500)));
    }

    @Test
    public void validadeExpiradaEmBolsaNaValidadeDa422()
    {
        RegraDeNegocioException erro = Assertions.assertThrows(RegraDeNegocioException.class,
                () -> servico.descartar(admin.getId(), "CH-1042", CategoriaDescarte.VALIDADE_EXPIRADA, null));

        Assertions.assertEquals("A bolsa CH-1042 vence em 31/10/2026: o motivo \"Validade expirada\" só vale para bolsa vencida.",
                erro.getMessage());
    }

    @Test
    public void bolsaInexistenteDa404()
    {
        Assertions.assertThrows(RecursoNaoEncontradoException.class,
                () -> servico.descartar(admin.getId(), "CH-9999", CategoriaDescarte.BOLSA_DANIFICADA, null));
    }

    @Test
    public void bolsaJaDescartadaNaoEDescartadaDeNovo()
    {
        servico.descartar(admin.getId(), "CH-1042", CategoriaDescarte.BOLSA_DANIFICADA, null);

        RegraDeNegocioException erro = Assertions.assertThrows(RegraDeNegocioException.class,
                () -> servico.descartar(admin.getId(), "CH-1042", CategoriaDescarte.OUTRO, "De novo"));

        Assertions.assertEquals("A bolsa CH-1042 está DESCARTADA e não pode passar para DESCARTADA.", erro.getMessage());
        Assertions.assertEquals(CategoriaDescarte.BOLSA_DANIFICADA, bolsa.getCategoriaDescarte());
    }

    @Test
    public void bolsaDescartadaNaoPodeSerReservada()
    {
        servico.descartar(admin.getId(), "CH-1042", CategoriaDescarte.BOLSA_DANIFICADA, null);

        RegraDeNegocioException erro = Assertions.assertThrows(RegraDeNegocioException.class,
                () -> servico.alterarStatus("CH-1042", StatusBolsa.RESERVADA));

        Assertions.assertEquals("A bolsa CH-1042 está DESCARTADA e não pode passar para RESERVADA.", erro.getMessage());
    }

    @Test
    public void mudarStatusParaDescartadaSemOFluxoDeDescarteDa400()
    {
        Assertions.assertThrows(DadosInvalidosException.class,
                () -> servico.alterarStatus("CH-1042", StatusBolsa.DESCARTADA));
    }
}

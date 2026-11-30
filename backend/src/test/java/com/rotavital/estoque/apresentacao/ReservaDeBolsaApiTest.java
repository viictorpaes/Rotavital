package com.rotavital.estoque.apresentacao;

import java.nio.charset.StandardCharsets;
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
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.rotavital.acesso.dados.UsuarioRepository;
import com.rotavital.acesso.negocio.aplicacao.IdentificacaoService;
import com.rotavital.acesso.negocio.dominio.PapelUsuario;
import com.rotavital.acesso.negocio.dominio.Usuario;
import com.rotavital.compartilhado.dominio.Endereco;
import com.rotavital.compartilhado.dominio.TipoComponente;
import com.rotavital.compartilhado.dominio.TipoSanguineo;
import com.rotavital.compartilhado.web.TratadorDeErros;
import com.rotavital.distribuicao.dados.TransferenciaDeBolsaRepository;
import com.rotavital.estoque.dados.BancoDeSangueRepository;
import com.rotavital.estoque.negocio.aplicacao.BolsaRepository;
import com.rotavital.estoque.negocio.aplicacao.CorrecaoDeBolsaService;
import com.rotavital.estoque.negocio.aplicacao.EstoqueService;
import com.rotavital.estoque.negocio.aplicacao.MovimentacaoDeBolsaService;
import com.rotavital.estoque.negocio.aplicacao.ReservarBolsa;
import com.rotavital.estoque.negocio.dominio.BancoDeSangue;
import com.rotavital.estoque.negocio.dominio.Bolsa;
import com.rotavital.estoque.negocio.dominio.StatusBolsa;
import com.rotavital.testes.RepositorioFalso;

// HU-11 pela API: POST /api/v1/hemocomponentes/{id}/reserva (critério CA6: 422 no formato ErroDTO e 403).
public class ReservaDeBolsaApiTest
{
    private static final LocalDate HOJE = LocalDate.of(2026, 10, 1);

    private final ObjectMapper json = new ObjectMapper();
    private final Usuario admin = new Usuario(UUID.randomUUID(), null, "Marina", PapelUsuario.ADMIN, "BS-01", null);
    private final Usuario medico = new Usuario(UUID.randomUUID(), null, "Dra. Ana", PapelUsuario.MEDICO, "BS-01", null);

    private Bolsa apta;
    private MockMvc api;

    @BeforeEach
    public void criarApi()
    {
        BancoDeSangue banco = new BancoDeSangue("BS-01", "Hemope Central", new Endereco("Recife/PE", -8.05, -34.88));
        apta = new Bolsa("CH-1042", TipoComponente.HEMACIAS, TipoSanguineo.O_NEGATIVO, HOJE.minusDays(10),
                HOJE.plusDays(19), "LOTE-1", 450.0, 4.0, "R1", banco);
        Bolsa vencida = new Bolsa("CH-1090", TipoComponente.HEMACIAS, TipoSanguineo.B_NEGATIVO, HOJE.minusDays(30),
                HOJE.minusDays(1), "LOTE-2", 450.0, 4.0, "R1", banco);
        Map<String, Bolsa> estoque = Map.of(apta.getId(), apta, vencida.getId(), vencida);

        BolsaRepository bolsas = RepositorioFalso.respondendo(BolsaRepository.class, "findById",
                argumentos -> Optional.ofNullable(estoque.get(argumentos[0])));
        Map<UUID, Usuario> pessoas = Map.of(admin.getId(), admin, medico.getId(), medico);
        UsuarioRepository usuarios = RepositorioFalso.respondendo(UsuarioRepository.class, "findById",
                argumentos -> Optional.ofNullable(pessoas.get(argumentos[0])));
        TransferenciaDeBolsaRepository transferencias = RepositorioFalso.respondendo(TransferenciaDeBolsaRepository.class, Map.of());
        BancoDeSangueRepository bancos = RepositorioFalso.respondendo(BancoDeSangueRepository.class, Map.of());
        Clock relogio = Clock.fixed(Instant.parse("2026-10-01T15:00:00Z"), ZoneId.of("America/Recife"));

        IdentificacaoService identificacao = new IdentificacaoService(usuarios);
        MovimentacaoDeBolsaController controller = new MovimentacaoDeBolsaController(
                new MovimentacaoDeBolsaService(bolsas, transferencias, identificacao, relogio),
                new CorrecaoDeBolsaService(bolsas, new EstoqueService(bancos, bolsas, relogio), identificacao, relogio),
                new ReservarBolsa(bolsas, identificacao, relogio));

        api = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new TratadorDeErros())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(Jackson2ObjectMapperBuilder.json()
                        .featuresToDisable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS).build()))
                .build();
    }

    private MockHttpServletResponse reservar(UUID usuario, String bolsa, String corpo) throws Exception
    {
        MockHttpServletRequestBuilder pedido = MockMvcRequestBuilders.post("/api/v1/hemocomponentes/{id}/reserva", bolsa)
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo);
        if (usuario != null)
        {
            pedido.header("X-Usuario-Id", usuario.toString());
        }
        return api.perform(pedido).andReturn().getResponse();
    }

    private JsonNode corpo(MockHttpServletResponse resposta) throws Exception
    {
        return json.readTree(resposta.getContentAsString(StandardCharsets.UTF_8));
    }

    @Test
    public void adminReservaBolsaAptaERecebe200() throws Exception
    {
        MockHttpServletResponse resposta = reservar(admin.getId(), "CH-1042", "{\"requisicaoId\":\"R-001\"}");

        Assertions.assertEquals(200, resposta.getStatus());
        Assertions.assertEquals("RESERVADA", corpo(resposta).get("status").asText());
        Assertions.assertEquals(StatusBolsa.RESERVADA, apta.getStatus());
    }

    @Test
    public void bolsaVencidaRecebe422NoFormatoErroDTO() throws Exception
    {
        MockHttpServletResponse resposta = reservar(admin.getId(), "CH-1090", "{\"requisicaoId\":\"R-001\"}");

        Assertions.assertEquals(422, resposta.getStatus());
        Assertions.assertEquals("A bolsa CH-1090 venceu em 30/09/2026 e só pode ser descartada.",
                corpo(resposta).get("detail").asText());
    }

    @Test
    public void medicoRecebe403ESemUsuario401() throws Exception
    {
        Assertions.assertEquals(403, reservar(medico.getId(), "CH-1042", "{\"requisicaoId\":\"R-001\"}").getStatus());
        Assertions.assertEquals(401, reservar(null, "CH-1042", "{\"requisicaoId\":\"R-001\"}").getStatus());
        Assertions.assertEquals(StatusBolsa.DISPONIVEL, apta.getStatus());
    }

    @Test
    public void bolsaInexistenteRecebe404ESemRequisicao400() throws Exception
    {
        Assertions.assertEquals(404, reservar(admin.getId(), "CH-1999", "{\"requisicaoId\":\"R-001\"}").getStatus());
        Assertions.assertEquals(400, reservar(admin.getId(), "CH-1042", "{}").getStatus());
    }
}

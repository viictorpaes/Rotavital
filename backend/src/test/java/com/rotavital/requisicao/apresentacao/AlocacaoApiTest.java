package com.rotavital.requisicao.apresentacao;

import com.rotavital.estoque.negocio.aplicacao.ConsultaDeBancos;

import com.rotavital.distribuicao.negocio.aplicacao.ConsultaDeHospitais;

import com.rotavital.compartilhado.web.TratadorDeErros;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rotavital.compartilhado.web.ErroDTO;
import com.rotavital.estoque.negocio.dominio.BancoDeSangue;
import com.rotavital.estoque.negocio.dominio.Bolsa;
import com.rotavital.distribuicao.negocio.dominio.Conexao;
import com.rotavital.compartilhado.dominio.Endereco;
import com.rotavital.distribuicao.negocio.dominio.Hospital;
import com.rotavital.compartilhado.dominio.PontoDeRedeBase;
import com.rotavital.estoque.negocio.dominio.StatusBolsa;
import com.rotavital.compartilhado.dominio.TipoComponente;
import com.rotavital.compartilhado.dominio.TipoSanguineo;
import com.rotavital.estoque.dados.BancoDeSangueRepository;
import com.rotavital.distribuicao.dados.ConexaoRepository;
import com.rotavital.distribuicao.dados.HospitalRepository;
import com.rotavital.distribuicao.dados.PontoDeRedeRepository;
import com.rotavital.requisicao.negocio.aplicacao.AlocacaoService;
import com.rotavital.distribuicao.negocio.aplicacao.RedeDistribuicaoService;
import com.rotavital.testes.RepositorioFalso;

// AV2 (AED) — POST /api/v1/alocacoes: do pedido à rota, pela API.
public class AlocacaoApiTest
{
    private static final String URL = "/api/v1/alocacoes";
    private static final Clock RELOGIO = Clock.fixed(Instant.parse("2026-11-29T12:00:00Z"), ZoneId.of("America/Recife"));

    private final ObjectMapper json = new ObjectMapper();
    private final BancoDeSangue banco = new BancoDeSangue("BS-01", "Hemope Central", new Endereco("Recife/PE", -8.0578, -34.8829));
    private final Hospital real = new Hospital("real-portugues", "Real Hospital Português", new Endereco("Recife/PE", -8.0479, -34.8993));
    private final Hospital clinicas = new Hospital("HOSP-01", "Hospital das Clinicas", new Endereco("Recife/PE", -8.0476, -34.8770));
    private Bolsa oNegativo;
    private MockMvc api;

    @BeforeEach
    public void criarApi()
    {
        oNegativo = bolsa("CH-1101", TipoSanguineo.O_NEGATIVO, LocalDate.of(2026, 11, 30));
        bolsa("CH-1201", TipoSanguineo.A_POSITIVO, LocalDate.of(2026, 12, 20));

        List<PontoDeRedeBase> pontos = List.of(banco, real, clinicas);
        List<Conexao> conexoes = new ArrayList<>();
        conexoes.add(new Conexao(banco, real, 2.1, 7));
        conexoes.add(new Conexao(real, banco, 2.1, 7));
        conexoes.add(new Conexao(banco, clinicas, 3.2, 9));
        conexoes.add(new Conexao(clinicas, banco, 3.2, 9));

        BancoDeSangueRepository bancos = RepositorioFalso.respondendo(BancoDeSangueRepository.class, "findById",
                argumentos -> Optional.ofNullable("BS-01".equals(argumentos[0]) ? banco : null));
        HospitalRepository hospitais = RepositorioFalso.respondendo(HospitalRepository.class, "findById",
                argumentos -> pontos.stream().filter(p -> p instanceof Hospital && p.getId().equals(argumentos[0]))
                        .map(Hospital.class::cast).findFirst());
        PontoDeRedeRepository repositorioDePontos = RepositorioFalso.respondendo(PontoDeRedeRepository.class,
                Map.<String, Function<Object[], Object>>of("findAll", argumentos -> pontos));
        ConexaoRepository repositorioDeConexoes = RepositorioFalso.respondendo(ConexaoRepository.class,
                "findAllByOrderByIdAsc", argumentos -> conexoes);

        AlocacaoService servico = new AlocacaoService(new ConsultaDeBancos(bancos), new ConsultaDeHospitais(hospitais),
                new RedeDistribuicaoService(repositorioDePontos, repositorioDeConexoes), RELOGIO);

        api = MockMvcBuilders.standaloneSetup(new AlocacaoController(servico))
                .setControllerAdvice(new TratadorDeErros())
                .build();
    }

    private Bolsa bolsa(String id, TipoSanguineo tipo, LocalDate validade)
    {
        Bolsa bolsa = new Bolsa(id, TipoComponente.HEMACIAS, tipo, validade.minusDays(30),
                validade, "LOTE-" + id, 450.0, 4.0, "R1", banco);
        banco.getEstoque().adicionarBolsa(bolsa);
        return bolsa;
    }

    private MockHttpServletResponse enviar(String corpo) throws Exception
    {
        return api.perform(MockMvcRequestBuilders.post(URL).contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andReturn().getResponse();
    }

    private ErroDTO erro(String corpo) throws Exception
    {
        return json.readValue(enviar(corpo).getContentAsString(StandardCharsets.UTF_8), ErroDTO.class);
    }

    @Test
    public void alocaABolsaCompativelQueVencePrimeiroEDevolveARota() throws Exception
    {
        MockHttpServletResponse resposta = enviar("""
                {"bancoId": "BS-01", "pedidos": [
                  {"hospitalId": "real-portugues", "tipoComponente": "HEMACIAS", "tipoSanguineo": "A_POSITIVO", "quantidade": 1},
                  {"hospitalId": "HOSP-01", "tipoComponente": "HEMACIAS", "tipoSanguineo": "B_NEGATIVO", "quantidade": 1}
                ]}""");

        Assertions.assertEquals(201, resposta.getStatus());
        JsonNode corpo = json.readTree(resposta.getContentAsString(StandardCharsets.UTF_8));
        Assertions.assertEquals(1, corpo.get("bolsasAlocadas").asInt());

        // A+ recebe a O- (vence em 30/11) antes da A+ (20/12); B- não tem compatível e fica pendente.
        JsonNode primeira = corpo.at("/alocacoes/0");
        Assertions.assertEquals("ALOCADA", primeira.get("status").asText());
        Assertions.assertEquals("CH-1101", primeira.at("/bolsas/0/id").asText());
        Assertions.assertEquals("PENDENTE", corpo.at("/alocacoes/1/status").asText());
        Assertions.assertEquals(0, corpo.at("/alocacoes/1/quantidadeAlocada").asInt());
        Assertions.assertEquals(StatusBolsa.RESERVADA, oNegativo.getStatus());

        Assertions.assertEquals("BS-01", corpo.at("/rota/origemId").asText());
        Assertions.assertEquals("real-portugues", corpo.at("/rota/paradas/0").asText());
        Assertions.assertEquals(2.1, corpo.at("/rota/distanciaTotalKm").asDouble());
        Assertions.assertEquals(7.0, corpo.at("/rota/tempoTotalMin").asDouble());
    }

    @Test
    public void semBolsaCompativelDa422ENaoReservaNada() throws Exception
    {
        ErroDTO erro = erro("""
                {"bancoId": "BS-01", "pedidos": [
                  {"hospitalId": "HOSP-01", "tipoComponente": "PLAQUETAS", "tipoSanguineo": "O_NEGATIVO", "quantidade": 1}
                ]}""");

        Assertions.assertEquals(422, erro.status());
        Assertions.assertTrue(erro.detail().contains("continuam PENDENTE"), erro.detail());
        Assertions.assertEquals(StatusBolsa.DISPONIVEL, oNegativo.getStatus());
    }

    @Test
    public void bancoOuHospitalInexistenteDa404() throws Exception
    {
        Assertions.assertEquals(404, erro("""
                {"bancoId": "BS-99", "pedidos": [
                  {"hospitalId": "HOSP-01", "tipoComponente": "HEMACIAS", "tipoSanguineo": "O_NEGATIVO", "quantidade": 1}
                ]}""").status());
        Assertions.assertEquals(404, erro("""
                {"bancoId": "BS-01", "pedidos": [
                  {"hospitalId": "HOSP-99", "tipoComponente": "HEMACIAS", "tipoSanguineo": "O_NEGATIVO", "quantidade": 1}
                ]}""").status());
    }

    @Test
    public void pedidoMalPreenchidoDa400() throws Exception
    {
        Assertions.assertEquals(400, erro("{\"bancoId\": \"BS-01\", \"pedidos\": []}").status());
        Assertions.assertEquals(400, erro("""
                {"bancoId": "BS-01", "pedidos": [
                  {"hospitalId": "HOSP-01", "tipoComponente": "HEMACIAS", "tipoSanguineo": "O_NEGATIVO", "quantidade": 0}
                ]}""").status());
    }
}

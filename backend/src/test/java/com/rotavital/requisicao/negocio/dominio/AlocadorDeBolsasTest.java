package com.rotavital.requisicao.negocio.dominio;

import com.rotavital.compartilhado.dominio.Endereco;
import com.rotavital.compartilhado.dominio.TipoComponente;
import com.rotavital.compartilhado.dominio.TipoSanguineo;
import com.rotavital.distribuicao.negocio.dominio.RedeDistribuicao;
import com.rotavital.distribuicao.negocio.dominio.RedeDoSeed;
import com.rotavital.distribuicao.negocio.dominio.RotaDeEntrega;
import com.rotavital.distribuicao.negocio.dominio.RoteirizadorVizinhoMaisProximo;
import com.rotavital.estoque.negocio.dominio.BancoDeSangue;
import com.rotavital.estoque.negocio.dominio.BolsaHemocomponente;
import com.rotavital.estoque.negocio.dominio.IndiceDeEstoque;
import com.rotavital.estoque.negocio.dominio.StatusBolsa;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

// AV2 (AED) — fluxo integrado: fila → índice + matriz + FEFO → reserva → vizinho mais próximo.
// O mesmo cenário do teste 8 em C, com os mesmos resultados.
public class AlocadorDeBolsasTest
{
    private static final LocalDate HOJE = LocalDate.of(2026, 11, 29);

    private final BancoDeSangue banco = new BancoDeSangue("BS-01", "Hemope Central", new Endereco("Recife/PE", -8.0578, -34.8829));
    private final RedeDistribuicao rede = RedeDoSeed.montar(banco);

    private BolsaHemocomponente bolsa(String id, TipoComponente componente, TipoSanguineo tipo, String validade)
    {
        double temperatura = componente == TipoComponente.HEMACIAS ? 4.0 : -25.0;
        BolsaHemocomponente bolsa = new BolsaHemocomponente(id, componente, tipo, LocalDate.of(2026, 11, 1),
                LocalDate.parse(validade), "LOTE-" + id, 450.0, temperatura, "R1", banco);
        banco.getEstoque().adicionarBolsa(bolsa);
        return bolsa;
    }

    private RequisicaoHospitalar pedido(String hospital, TipoComponente componente, TipoSanguineo tipo, int quantidade)
    {
        return new RequisicaoHospitalar(RedeDoSeed.hospital(rede, hospital), componente, tipo, quantidade);
    }

    private static List<String> ids(List<BolsaHemocomponente> bolsas)
    {
        return bolsas.stream().map(BolsaHemocomponente::getId).toList();
    }

    @Test
    public void alocaPorCompatibilidadeEValidadeECalculaARota()
    {
        BolsaHemocomponente ch1101 = bolsa("CH-1101", TipoComponente.HEMACIAS, TipoSanguineo.O_NEGATIVO, "2026-11-30");
        bolsa("CH-1102", TipoComponente.HEMACIAS, TipoSanguineo.O_NEGATIVO, "2026-12-02");
        BolsaHemocomponente ch1201 = bolsa("CH-1201", TipoComponente.HEMACIAS, TipoSanguineo.A_POSITIVO, "2026-12-20");
        bolsa("CH-1104", TipoComponente.HEMACIAS, TipoSanguineo.O_NEGATIVO, "2026-11-28"); // vencida
        bolsa("PL-2001", TipoComponente.PLASMA, TipoSanguineo.AB_POSITIVO, "2027-06-01");

        FilaRequisicoesHospitalares fila = new FilaRequisicoesHospitalares();
        RequisicaoHospitalar req1 = pedido("real-portugues", TipoComponente.HEMACIAS, TipoSanguineo.A_POSITIVO, 2);
        RequisicaoHospitalar req2 = pedido("HOSP-01", TipoComponente.PLASMA, TipoSanguineo.O_POSITIVO, 1);
        RequisicaoHospitalar req3 = pedido("upa-norte", TipoComponente.PLAQUETAS, TipoSanguineo.B_NEGATIVO, 1);
        fila.adicionar(req1);
        fila.adicionar(req2);
        fila.adicionar(req3);

        IndiceDeEstoque indice = banco.getEstoque().indice();
        PilhaOperacoes<String> historico = new PilhaOperacoes<>();
        AlocadorDeBolsas.Resultado resultado = new AlocadorDeBolsas(indice, new RoteirizadorVizinhoMaisProximo(rede), historico)
                .processar(fila, "BS-01", HOJE);

        Assertions.assertTrue(fila.consultarProxima().isEmpty());
        Assertions.assertEquals(3, resultado.alocacoes().size());
        Assertions.assertEquals(3, resultado.bolsasAlocadas());

        // REQ-1 (A+): O- serve; FEFO pega CH-1101 e CH-1102, pula a vencida e deixa a A+ de 20/12.
        Assertions.assertEquals(List.of("CH-1101", "CH-1102"), ids(resultado.alocacoes().get(0).bolsas()));
        Assertions.assertEquals(StatusRequisicao.ALOCADA, req1.getStatus());
        Assertions.assertEquals(StatusBolsa.RESERVADA, ch1101.getStatus());
        Assertions.assertEquals(StatusBolsa.DISPONIVEL, ch1201.getStatus());

        // REQ-2 (plasma O+): doador AB, pela regra invertida do plasma.
        Assertions.assertEquals(List.of("PL-2001"), ids(resultado.alocacoes().get(1).bolsas()));
        Assertions.assertEquals(StatusRequisicao.ALOCADA, req2.getStatus());

        // REQ-3 (plaquetas B-): nenhuma compatível; continua PENDENTE.
        Assertions.assertTrue(resultado.alocacoes().get(2).bolsas().isEmpty());
        Assertions.assertFalse(resultado.alocacoes().get(2).atendidaPorCompleto());
        Assertions.assertEquals(StatusRequisicao.PENDENTE, req3.getStatus());

        // Reservadas saem do índice; a pilha guarda as 3 reservas, a última no topo.
        Assertions.assertEquals(List.of("CH-1104"), ids(indice.buscar(TipoSanguineo.O_NEGATIVO, TipoComponente.HEMACIAS)));
        Assertions.assertEquals(3, historico.listar().size());
        Assertions.assertEquals("RESERVAR_BOLSA PL-2001 -> " + req2.getId(), historico.consultarMaisRecente().orElseThrow());

        // Rota só pelos hospitais atendidos: BS-01 → real-portugues (2,1) → HOSP-01 (2,1 + 3,2).
        RotaDeEntrega rota = resultado.rota().orElseThrow();
        Assertions.assertEquals(List.of("real-portugues", "HOSP-01"), rota.paradas());
        Assertions.assertEquals(7.4, rota.distanciaTotalKm(), 1e-9);
        Assertions.assertEquals(List.of("BS-01", "real-portugues", "BS-01", "HOSP-01"), rota.caminho());
    }

    @Test
    public void semBolsaCompativelNadaEReservadoENaoHaRota()
    {
        bolsa("CH-1201", TipoComponente.HEMACIAS, TipoSanguineo.A_POSITIVO, "2026-12-20");
        FilaRequisicoesHospitalares fila = new FilaRequisicoesHospitalares();
        RequisicaoHospitalar pedido = pedido("hc-pe", TipoComponente.HEMACIAS, TipoSanguineo.O_NEGATIVO, 1);
        fila.adicionar(pedido);

        AlocadorDeBolsas.Resultado resultado = new AlocadorDeBolsas(banco.getEstoque().indice(),
                new RoteirizadorVizinhoMaisProximo(rede), new PilhaOperacoes<>()).processar(fila, "BS-01", HOJE);

        Assertions.assertEquals(0, resultado.bolsasAlocadas());
        Assertions.assertTrue(resultado.rota().isEmpty());
        Assertions.assertEquals(StatusRequisicao.PENDENTE, pedido.getStatus());
    }

    @Test
    public void pedidoParcialAlocaOQueTemEContinuaPendente()
    {
        bolsa("CH-1101", TipoComponente.HEMACIAS, TipoSanguineo.O_NEGATIVO, "2026-11-30");
        FilaRequisicoesHospitalares fila = new FilaRequisicoesHospitalares();
        RequisicaoHospitalar pedido = pedido("barao-lucena", TipoComponente.HEMACIAS, TipoSanguineo.B_NEGATIVO, 3);
        fila.adicionar(pedido);

        AlocadorDeBolsas.Resultado resultado = new AlocadorDeBolsas(banco.getEstoque().indice(),
                new RoteirizadorVizinhoMaisProximo(rede), new PilhaOperacoes<>()).processar(fila, "BS-01", HOJE);

        Assertions.assertEquals(1, resultado.bolsasAlocadas());
        Assertions.assertEquals(StatusRequisicao.PENDENTE, pedido.getStatus());
        Assertions.assertEquals(List.of("barao-lucena"), resultado.rota().orElseThrow().paradas());
    }
}

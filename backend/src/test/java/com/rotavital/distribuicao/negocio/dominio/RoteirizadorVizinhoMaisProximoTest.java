package com.rotavital.distribuicao.negocio.dominio;

import com.rotavital.compartilhado.dominio.Endereco;
import com.rotavital.estoque.negocio.dominio.BancoDeSangue;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

// AV2 (AED) — algoritmo 4: vizinho mais próximo sobre a rede do seed. Mesmos casos do teste 7 em C.
public class RoteirizadorVizinhoMaisProximoTest
{
    private final BancoDeSangue banco = new BancoDeSangue("BS-01", "Hemope Central", new Endereco("Recife/PE", -8.0578, -34.8829));

    @Test
    public void cobreOsSeisHospitaisDoSeedEscolhendoSempreOMaisPerto()
    {
        RotaDeEntrega rota = new RoteirizadorVizinhoMaisProximo(RedeDoSeed.montar(banco))
                .calcular("BS-01", RedeDoSeed.HOSPITAIS);

        Assertions.assertEquals(List.of("barao-lucena", "hc-pe", "real-portugues", "getulio-vargas", "HOSP-01",
                "upa-norte"), rota.paradas());
        // 1,9 + 2,4 + 6,4 + 5,2 + 10,3 + 10,0
        Assertions.assertEquals(36.2, rota.distanciaTotalKm(), 1e-9);
        // hc-pe → real-portugues passa por barao-lucena e BS-01.
        Assertions.assertEquals(List.of("BS-01", "barao-lucena", "hc-pe", "barao-lucena", "BS-01", "real-portugues"),
                rota.caminho().subList(0, 6));
        Assertions.assertEquals(12, rota.caminho().size());
        Assertions.assertTrue(rota.inalcancaveis().isEmpty());
        // Minutos dos trechos pelo caminho de menor distância: 6 + 6 + (6 + 6 + 7) + 13 + (16 + 9) + (9 + 6 + 12)
        Assertions.assertEquals(96.0, rota.tempoTotalMin(), 1e-9);
    }

    @Test
    public void pontoSemLigacaoEIdInexistenteFicamDeForaSemTravar()
    {
        RedeDistribuicao rede = RedeDoSeed.montar(banco);
        rede.adicionarPonto(new Hospital("ILHA", "Ilha", new Endereco("Fernando de Noronha/PE", -3.85, -32.42)));

        RotaDeEntrega rota = new RoteirizadorVizinhoMaisProximo(rede)
                .calcular("BS-01", List.of("ILHA", "HOSP-01", "NAO-EXISTE"));

        Assertions.assertEquals(List.of("HOSP-01"), rota.paradas());
        Assertions.assertEquals(List.of("NAO-EXISTE", "ILHA"), rota.inalcancaveis());
        Assertions.assertEquals(3.2, rota.distanciaTotalKm(), 1e-9);
    }

    @Test
    public void origemInexistenteDaErroESemDestinosAFicaNoBanco()
    {
        RoteirizadorVizinhoMaisProximo roteirizador = new RoteirizadorVizinhoMaisProximo(RedeDoSeed.montar(banco));

        Assertions.assertThrows(IllegalArgumentException.class, () -> roteirizador.calcular("NAO-EXISTE", List.of("HOSP-01")));

        RotaDeEntrega parada = roteirizador.calcular("BS-01", List.of());
        Assertions.assertTrue(parada.paradas().isEmpty());
        Assertions.assertEquals(List.of("BS-01"), parada.caminho());
        Assertions.assertEquals(0.0, parada.distanciaTotalKm());
    }

    @Test
    public void destinoRepetidoContaUmaVez()
    {
        RotaDeEntrega rota = new RoteirizadorVizinhoMaisProximo(RedeDoSeed.montar(banco))
                .calcular("BS-01", List.of("HOSP-01", "HOSP-01"));

        Assertions.assertEquals(List.of("HOSP-01"), rota.paradas());
        Assertions.assertEquals(3.2, rota.distanciaTotalKm(), 1e-9);
    }
}

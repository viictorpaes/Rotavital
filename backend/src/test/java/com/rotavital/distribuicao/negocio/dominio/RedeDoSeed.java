package com.rotavital.distribuicao.negocio.dominio;

import com.rotavital.compartilhado.dominio.Endereco;
import com.rotavital.compartilhado.dominio.PontoDeRede;
import com.rotavital.estoque.negocio.dominio.BancoDeSangue;
import java.util.List;

/**
 * A rede do seed do Supabase (supabase/seed.sql), igual à de c/testes_av2.c: o BS-01 em estrela até os
 * seis hospitais, mais quatro ligações diretas entre hospitais. Ida e volta são duas conexões dirigidas,
 * como a tabela conexao guarda.
 */
public final class RedeDoSeed
{
    public static final List<String> HOSPITAIS = List.of("HOSP-01", "hc-pe", "real-portugues", "barao-lucena",
            "getulio-vargas", "upa-norte");

    private RedeDoSeed()
    {
    }

    public static RedeDistribuicao montar(BancoDeSangue banco)
    {
        RedeDistribuicao rede = new RedeDistribuicao();
        rede.adicionarPonto(banco);
        for (String id : HOSPITAIS)
        {
            rede.adicionarPonto(new Hospital(id, id, new Endereco("Recife/PE", -8.05, -34.9)));
        }

        conectar(rede, "BS-01", "HOSP-01", 3.2, 9);
        conectar(rede, "BS-01", "hc-pe", 7.8, 18);
        conectar(rede, "BS-01", "real-portugues", 2.1, 7);
        conectar(rede, "BS-01", "barao-lucena", 1.9, 6);
        conectar(rede, "BS-01", "getulio-vargas", 7.1, 16);
        conectar(rede, "BS-01", "upa-norte", 8.4, 20);
        conectar(rede, "barao-lucena", "hc-pe", 2.4, 6);
        conectar(rede, "barao-lucena", "upa-norte", 4.9, 12);
        conectar(rede, "real-portugues", "barao-lucena", 4.9, 12);
        conectar(rede, "real-portugues", "getulio-vargas", 5.2, 13);
        return rede;
    }

    public static Hospital hospital(RedeDistribuicao rede, String id)
    {
        return (Hospital) ponto(rede, id);
    }

    private static PontoDeRede ponto(RedeDistribuicao rede, String id)
    {
        return rede.getPontos().stream().filter(p -> p.getId().equals(id)).findFirst().orElseThrow();
    }

    private static void conectar(RedeDistribuicao rede, String a, String b, double km, double min)
    {
        rede.adicionarConexaoDirigida(new Conexao(ponto(rede, a), ponto(rede, b), km, min));
        rede.adicionarConexaoDirigida(new Conexao(ponto(rede, b), ponto(rede, a), km, min));
    }
}

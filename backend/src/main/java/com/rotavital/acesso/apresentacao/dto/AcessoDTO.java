package com.rotavital.acesso.apresentacao.dto;

import java.util.List;
import java.util.UUID;

import com.rotavital.acesso.negocio.dominio.SessaoAutenticada;
import com.rotavital.acesso.negocio.dominio.Usuario;

// telaInicial é a rota do frontend para onde o perfil vai depois do login (ex.: /painel).
// accessToken é o token do Supabase Auth; a API ainda não o exige (decisão 6 de docs/PERFIS_DE_ACESSO.md).
public record AcessoDTO(
        UUID id,
        String nome,
        TipoAcesso tipoAcesso,
        String telaInicial,
        List<String> menu,
        String accessToken,
        long expiraEmSegundos
)
{
    private static final List<String> MENU_OPERACIONAL =
            List.of("Início", "Estoque", "Requisição", "Rede", "Pacientes", "Doações");
    private static final List<String> MENU_ADMIN =
            List.of("Início", "Estoque", "Requisição", "Rede", "Pacientes", "Doações", "Diagnóstico & Logs");

    /**
     * Telas e menu por perfil: seções 3 e 4 de docs/PERFIS_DE_ACESSO.md. É o formato público do contexto
     * Acesso: o login (AcessoController) e o cadastro do doador (contexto Captação) devolvem o mesmo acesso.
     */
    public static AcessoDTO de(Usuario usuario, SessaoAutenticada sessao)
    {
        return switch (usuario.getPapel())
        {
            case MEDICO -> acesso(usuario, sessao, TipoAcesso.MEDICO, "/painel", MENU_OPERACIONAL);
            case DOADOR -> acesso(usuario, sessao, TipoAcesso.DOADOR, "/portal-doador", List.of());
            case ADMIN -> acesso(usuario, sessao, TipoAcesso.ADMIN, "/admin", MENU_ADMIN);
        };
    }

    private static AcessoDTO acesso(Usuario usuario, SessaoAutenticada sessao, TipoAcesso tipo, String telaInicial,
            List<String> menu)
    {
        return new AcessoDTO(usuario.getId(), usuario.getNome(), tipo, telaInicial, menu,
                sessao.accessToken(), sessao.expiraEmSegundos());
    }
}

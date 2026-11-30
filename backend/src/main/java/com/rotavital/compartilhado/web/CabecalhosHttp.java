package com.rotavital.compartilhado.web;

/** Cabeçalhos HTTP usados pelos controllers de todos os contextos. */
public final class CabecalhosHttp
{
    // Quem está fazendo a ação (id da tabela usuario). Decisão 6 de docs/PERFIS_DE_ACESSO.md.
    public static final String USUARIO = "X-Usuario-Id";

    private CabecalhosHttp()
    {
    }
}

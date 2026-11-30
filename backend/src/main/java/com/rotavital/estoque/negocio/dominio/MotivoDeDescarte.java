package com.rotavital.estoque.negocio.dominio;

import java.util.Objects;

/**
 * Objeto de valor: por que a bolsa foi descartada (invariante I7). A categoria é obrigatória e a
 * observação, texto livre de até 500 caracteres, é obrigatória quando a categoria é OUTRO.
 */
public final class MotivoDeDescarte
{
    public static final int TAMANHO_MAXIMO_OBSERVACAO = 500;

    private final CategoriaDescarte categoria;
    private final String observacao;

    public MotivoDeDescarte(CategoriaDescarte categoria, String observacao)
    {
        String texto = observacao == null || observacao.isBlank() ? null : observacao.strip();
        if (categoria == null)
        {
            throw new ValorInvalidoException("Escolha o motivo do descarte (categoriaDescarte): "
                    + "VALIDADE_EXPIRADA, TEMPERATURA_FORA_DO_PADRAO, BOLSA_DANIFICADA ou OUTRO.");
        }
        if (categoria == CategoriaDescarte.OUTRO && texto == null)
        {
            throw new ValorInvalidoException("Descreva o motivo do descarte quando ele for \"Outro\".");
        }
        if (texto != null && texto.length() > TAMANHO_MAXIMO_OBSERVACAO)
        {
            throw new ValorInvalidoException("A observação do descarte deve ter no máximo "
                    + TAMANHO_MAXIMO_OBSERVACAO + " caracteres.");
        }
        this.categoria = categoria;
        this.observacao = texto;
    }

    public CategoriaDescarte categoria()
    {
        return categoria;
    }

    public String observacao()
    {
        return observacao;
    }

    @Override
    public boolean equals(Object outro)
    {
        return outro instanceof MotivoDeDescarte m && m.categoria == categoria && Objects.equals(m.observacao, observacao);
    }

    @Override
    public int hashCode()
    {
        return Objects.hash(categoria, observacao);
    }

    @Override
    public String toString()
    {
        return observacao == null ? categoria.getRotulo() : categoria.getRotulo() + ": " + observacao;
    }
}

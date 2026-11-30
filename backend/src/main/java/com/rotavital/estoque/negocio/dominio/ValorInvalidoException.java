package com.rotavital.estoque.negocio.dominio;

/** Um objeto de valor do Estoque recusou o dado no construtor (ex.: volume acima de 700 ml). */
public class ValorInvalidoException extends IllegalArgumentException
{
    public ValorInvalidoException(String mensagem)
    {
        super(mensagem);
    }
}

package com.rotavital.estoque.negocio.dominio;

import com.rotavital.compartilhado.dominio.Endereco;
import com.rotavital.compartilhado.dominio.PontoDeRedeBase;
import java.util.ArrayList;
import java.util.List;

public class BancoDeSangue extends PontoDeRedeBase
{
    // Bolsas armazenadas neste banco (lado inverso de Bolsa.bancoOrigem),
    // da que vence primeiro para a que vence por último (FEFO).
    private List<Bolsa> bolsas = new ArrayList<>();

    private final Estoque estoque = new Estoque(this);

    // Exigido pelo Hibernate para criar o objeto ao ler do banco; no código, use o construtor com parâmetros.
    protected BancoDeSangue()
    {
    }

    public BancoDeSangue(String id, String nome, Endereco endereco)
    {
        super(id, nome, endereco);
    }

    public Estoque getEstoque()
    {
        return estoque;
    }

    // Usado só pelo Estoque: é sempre a lista atual, inclusive a que o JPA carrega do banco.
    List<Bolsa> bolsas()
    {
        return bolsas;
    }

    @Override
    public String toString()
    {
        return "Banco de Sangue " + getNome() + " (" + getEndereco() + ")";
    }
}

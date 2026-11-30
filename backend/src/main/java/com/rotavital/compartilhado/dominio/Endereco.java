package com.rotavital.compartilhado.dominio;

// Value object: não tem tabela própria, vira colunas da tabela do ponto (ponto_rede).
public class Endereco
{
    private String logradouro;

    private double latitude;

    private double longitude;

    // Opcionais no banco; o Portal do Doador mostra "logradouro — cidade/UF" (PI3-205).
    private String cidade;

    // char(2) no banco: sem o tipo CHAR, o ddl-auto=validate esperaria varchar.
    private String uf;

    // Exigido pelo Hibernate para criar o objeto ao ler do banco; no código, use o construtor com parâmetros.
    protected Endereco()
    {
    }

    public Endereco(String logradouro, double latitude, double longitude)
    {
        this.logradouro = logradouro;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public String getLogradouro()
    {
        return logradouro;
    }

    public double getLatitude()
    {
        return latitude;
    }

    public double getLongitude()
    {
        return longitude;
    }

    public String getCidade()
    {
        return cidade;
    }

    public String getUf()
    {
        return uf;
    }

    @Override
    public String toString()
    {
        return logradouro;
    }
}

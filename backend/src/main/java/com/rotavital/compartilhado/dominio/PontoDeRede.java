package com.rotavital.compartilhado.dominio;

public interface PontoDeRede
{
    String getId();
    String getNome();
    double getLatitude();
    double getLongitude();
    Endereco getEndereco();
}
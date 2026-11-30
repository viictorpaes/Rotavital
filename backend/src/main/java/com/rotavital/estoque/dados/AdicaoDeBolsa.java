package com.rotavital.estoque.dados;

import com.rotavital.estoque.negocio.dominio.Bolsa;

/**
 * Pedaço do BolsaRepositoryJpa escrito à mão: o código da bolsa é gerado pelo sistema, então o save()
 * do Spring Data acharia que a bolsa já existe e faria um merge (que sobrescreve). Aqui é sempre INSERT.
 */
interface AdicaoDeBolsa
{
    Bolsa adicionar(Bolsa bolsa);
}

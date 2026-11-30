package com.rotavital.estoque.dados;

import com.rotavital.estoque.negocio.dominio.Bolsa;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/** Implementação do AdicaoDeBolsa que o Spring Data junta ao BolsaRepositoryJpa (sufixo Impl). */
class AdicaoDeBolsaImpl implements AdicaoDeBolsa
{
    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Bolsa adicionar(Bolsa bolsa)
    {
        entityManager.persist(bolsa);
        return bolsa;
    }
}

package com.rotavital.estoque.negocio.aplicacao;

/**
 * Porta do Estoque para saber se uma bolsa está numa transferência em andamento. O Estoque não conhece a
 * Distribuição: quem implementa é a própria Distribuição (inversão de dependência), e a seta continua
 * saindo do Estoque, que é o fornecedor (relação 2 do mapa de contextos).
 */
public interface TransferenciasDaBolsa
{
    boolean estaEmTransferencia(String codigoDaBolsa);
}

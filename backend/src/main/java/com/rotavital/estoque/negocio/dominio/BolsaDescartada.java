package com.rotavital.estoque.negocio.dominio;

import java.time.OffsetDateTime;

/**
 * Evento de domínio do Estoque (Parte 2 de SO, seção A.5): uma bolsa foi descartada. Quem escuta é a
 * Distribuição, que cancela a transferência em trânsito daquela bolsa. Assim o Estoque não mexe mais na
 * transferência, que é de outro contexto (regra 6 da seção C.2).
 */
public record BolsaDescartada(String codigoDaBolsa, CategoriaDescarte categoria, OffsetDateTime quando)
{
}

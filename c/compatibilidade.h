#ifndef COMPATIBILIDADE_H
#define COMPATIBILIDADE_H

#include <stdbool.h>
#include "rotavital_tipos.h"

/* -------------------------------------------------------------
 * ALGORITMO 1 (AV2): COMPATIBILIDADE ABO/Rh POR MATRIZ
 *
 * Duas matrizes 8x8 indexadas por [doador][receptor], na mesma ordem do
 * enum TipoSanguineo (A+, A-, B+, B-, AB+, AB-, O+, O-):
 *  - MATRIZ_HEMACIAS: vale para hemácias e plaquetas (as plaquetas têm
 *    hemácias residuais e seguem a regra mais conservadora);
 *  - MATRIZ_PLASMA: vale para plasma e crioprecipitado. É a regra inversa:
 *    o plasma leva os anticorpos do doador, então quem doa é que precisa ter
 *    todos os antígenos ABO do receptor, e o Rh não conta.
 *
 * Equivalência no Java: com.rotavital.estoque.negocio.dominio.MatrizDeCompatibilidade
 * ------------------------------------------------------------- */

#define NUM_TIPOS_SANGUINEOS 8

extern const bool MATRIZ_HEMACIAS[NUM_TIPOS_SANGUINEOS][NUM_TIPOS_SANGUINEOS];
extern const bool MATRIZ_PLASMA[NUM_TIPOS_SANGUINEOS][NUM_TIPOS_SANGUINEOS];

/* Responde em O(1), com uma leitura na matriz do componente, se o receptor pode
 * receber o hemocomponente do doador. */
bool compatibilidade_pode_transfundir(TipoComponente componente,
                                      TipoSanguineo doador,
                                      TipoSanguineo receptor);

#endif /* COMPATIBILIDADE_H */

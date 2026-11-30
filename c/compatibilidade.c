#include "compatibilidade.h"

/* Linhas = doador, colunas = receptor, na ordem do enum TipoSanguineo:
 *                    A+ A- B+ B- AB+ AB- O+ O-
 *
 * Hemácias: o receptor tem anticorpos contra os antígenos ABO que não tem, e
 * quem é Rh- pode criar anticorpos contra o Rh. Então as hemácias do doador
 * só podem levar antígenos que o receptor também tem. O- doa para todos;
 * AB+ só doa para AB+. */
const bool MATRIZ_HEMACIAS[NUM_TIPOS_SANGUINEOS][NUM_TIPOS_SANGUINEOS] = {
    /* A+  */ { 1, 0, 0, 0, 1, 0, 0, 0 },
    /* A-  */ { 1, 1, 0, 0, 1, 1, 0, 0 },
    /* B+  */ { 0, 0, 1, 0, 1, 0, 0, 0 },
    /* B-  */ { 0, 0, 1, 1, 1, 1, 0, 0 },
    /* AB+ */ { 0, 0, 0, 0, 1, 0, 0, 0 },
    /* AB- */ { 0, 0, 0, 0, 1, 1, 0, 0 },
    /* O+  */ { 1, 0, 1, 0, 1, 0, 1, 0 },
    /* O-  */ { 1, 1, 1, 1, 1, 1, 1, 1 }
};

/* Plasma: a regra se inverte. O plasma traz os anticorpos do doador, que não
 * podem atacar os antígenos do receptor: o doador precisa ter todos os
 * antígenos ABO do receptor. O Rh não entra. AB doa para todos; O só para O. */
const bool MATRIZ_PLASMA[NUM_TIPOS_SANGUINEOS][NUM_TIPOS_SANGUINEOS] = {
    /* A+  */ { 1, 1, 0, 0, 0, 0, 1, 1 },
    /* A-  */ { 1, 1, 0, 0, 0, 0, 1, 1 },
    /* B+  */ { 0, 0, 1, 1, 0, 0, 1, 1 },
    /* B-  */ { 0, 0, 1, 1, 0, 0, 1, 1 },
    /* AB+ */ { 1, 1, 1, 1, 1, 1, 1, 1 },
    /* AB- */ { 1, 1, 1, 1, 1, 1, 1, 1 },
    /* O+  */ { 0, 0, 0, 0, 0, 0, 1, 1 },
    /* O-  */ { 0, 0, 0, 0, 0, 0, 1, 1 }
};

bool compatibilidade_pode_transfundir(TipoComponente componente,
                                      TipoSanguineo doador,
                                      TipoSanguineo receptor) {
    if ((int) doador < 0 || (int) doador >= NUM_TIPOS_SANGUINEOS ||
        (int) receptor < 0 || (int) receptor >= NUM_TIPOS_SANGUINEOS) {
        return false; /* Tipo inválido nunca é compatível */
    }

    switch (componente) {
        case COMPONENTE_HEMACIAS:
        case COMPONENTE_PLAQUETAS:
            return MATRIZ_HEMACIAS[doador][receptor];
        case COMPONENTE_PLASMA:
        case COMPONENTE_CRIOPRECIPITADO:
            return MATRIZ_PLASMA[doador][receptor];
    }
    return false;
}

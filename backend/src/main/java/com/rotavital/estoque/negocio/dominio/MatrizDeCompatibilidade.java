package com.rotavital.estoque.negocio.dominio;

import com.rotavital.compartilhado.dominio.TipoComponente;
import com.rotavital.compartilhado.dominio.TipoSanguineo;

/**
 * Algoritmo 1 da AV2 (AED): compatibilidade ABO/Rh por matriz.
 *
 * Duas matrizes 8 × 8 indexadas por [doador][receptor], na ordem do enum {@link TipoSanguineo}
 * (A+, A-, B+, B-, AB+, AB-, O+, O-) — a mesma ordem do enum em C, então a linha i daqui é a
 * linha i de {@code c/compatibilidade.c}. A consulta é uma leitura na matriz: O(1).
 */
public final class MatrizDeCompatibilidade
{
    private static final boolean S = true;
    private static final boolean N = false;

    /*
     * Hemácias (e plaquetas, que têm hemácias residuais): as hemácias do doador só podem levar
     * antígenos que o receptor também tem. O- doa para todos; AB+ só doa para AB+.
     *                                              A+ A- B+ B- AB+ AB- O+ O-
     */
    private static final boolean[][] HEMACIAS = {
            /* A+  */ { S, N, N, N, S, N, N, N },
            /* A-  */ { S, S, N, N, S, S, N, N },
            /* B+  */ { N, N, S, N, S, N, N, N },
            /* B-  */ { N, N, S, S, S, S, N, N },
            /* AB+ */ { N, N, N, N, S, N, N, N },
            /* AB- */ { N, N, N, N, S, S, N, N },
            /* O+  */ { S, N, S, N, S, N, S, N },
            /* O-  */ { S, S, S, S, S, S, S, S }
    };

    /*
     * Plasma (e crioprecipitado): a regra se inverte. O plasma leva os anticorpos do doador, então
     * o doador precisa ter todos os antígenos ABO do receptor. O Rh não conta. AB doa para todos.
     *                                              A+ A- B+ B- AB+ AB- O+ O-
     */
    private static final boolean[][] PLASMA = {
            /* A+  */ { S, S, N, N, N, N, S, S },
            /* A-  */ { S, S, N, N, N, N, S, S },
            /* B+  */ { N, N, S, S, N, N, S, S },
            /* B-  */ { N, N, S, S, N, N, S, S },
            /* AB+ */ { S, S, S, S, S, S, S, S },
            /* AB- */ { S, S, S, S, S, S, S, S },
            /* O+  */ { N, N, N, N, N, N, S, S },
            /* O-  */ { N, N, N, N, N, N, S, S }
    };

    private MatrizDeCompatibilidade()
    {
    }

    /** O receptor pode receber o componente deste doador? Uma leitura na matriz do componente: O(1). */
    public static boolean podeTransfundir(TipoComponente componente, TipoSanguineo doador, TipoSanguineo receptor)
    {
        boolean[][] matriz = switch (componente)
        {
            case HEMACIAS, PLAQUETAS -> HEMACIAS;
            case PLASMA, CRIOPRECIPITADO -> PLASMA;
        };
        return matriz[doador.ordinal()][receptor.ordinal()];
    }
}

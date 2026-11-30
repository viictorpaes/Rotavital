package com.rotavital.estoque.negocio.dominio;

import com.rotavital.compartilhado.dominio.TipoComponente;
import com.rotavital.compartilhado.dominio.TipoSanguineo;

/**
 * Quem pode receber de quem, pelo sistema ABO e pelo fator Rh, para cada hemocomponente.
 * É a regra que impede uma reação transfusional: um erro aqui põe o paciente em risco.
 */
public final class CompatibilidadeSanguinea
{
    private CompatibilidadeSanguinea()
    {
    }

    /**
     * Consulta a {@link MatrizDeCompatibilidade} (AV2): a regra que antes era calculada pelos
     * antígenos agora é uma leitura na matriz 8 × 8 do componente, igual à versão em C.
     */
    public static boolean podeTransfundir(TipoComponente componente, TipoSanguineo doador, TipoSanguineo receptor)
    {
        return MatrizDeCompatibilidade.podeTransfundir(componente, doador, receptor);
    }
}

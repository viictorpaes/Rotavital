package com.rotavital.api.dto.requisicao;

import java.util.List;

import com.rotavital.api.dto.estoque.BolsaHemocomponenteDTO;
import com.rotavital.dominio.AlocadorDeBolsas;
import com.rotavital.dominio.RequisicaoHospitalar;
import com.rotavital.dominio.StatusRequisicao;
import com.rotavital.dominio.TipoComponente;
import com.rotavital.dominio.TipoSanguineo;

/** O que um pedido recebeu: ALOCADA se veio tudo; PENDENTE se faltou bolsa compatível. */
public record AlocacaoDaRequisicaoDTO(
        String requisicaoId,
        String hospitalId,
        TipoComponente tipoComponente,
        TipoSanguineo tipoSanguineo,
        int quantidadePedida,
        int quantidadeAlocada,
        StatusRequisicao status,
        List<BolsaHemocomponenteDTO> bolsas)
{
    public static AlocacaoDaRequisicaoDTO de(AlocadorDeBolsas.AlocacaoDaRequisicao alocacao)
    {
        RequisicaoHospitalar requisicao = alocacao.requisicao();
        return new AlocacaoDaRequisicaoDTO(requisicao.getId(), requisicao.getHospital().getId(),
                requisicao.getTipoComponente(), requisicao.getTipoSanguineo(), requisicao.getQuantidade(),
                alocacao.bolsas().size(), requisicao.getStatus(),
                alocacao.bolsas().stream().map(BolsaHemocomponenteDTO::de).toList());
    }
}

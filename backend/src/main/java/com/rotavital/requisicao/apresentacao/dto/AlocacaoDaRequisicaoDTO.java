package com.rotavital.requisicao.apresentacao.dto;

import java.util.List;

import com.rotavital.estoque.apresentacao.dto.BolsaHemocomponenteDTO;
import com.rotavital.requisicao.negocio.dominio.AlocadorDeBolsas;
import com.rotavital.requisicao.negocio.dominio.RequisicaoHospitalar;
import com.rotavital.requisicao.negocio.dominio.StatusRequisicao;
import com.rotavital.compartilhado.dominio.TipoComponente;
import com.rotavital.compartilhado.dominio.TipoSanguineo;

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

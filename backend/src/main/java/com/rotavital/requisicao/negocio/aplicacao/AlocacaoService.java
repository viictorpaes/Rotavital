package com.rotavital.requisicao.negocio.aplicacao;

import com.rotavital.distribuicao.negocio.aplicacao.ConsultaDeHospitais;

import com.rotavital.estoque.negocio.aplicacao.ConsultaDeBancos;

import com.rotavital.compartilhado.aplicacao.DadosInvalidosException;
import com.rotavital.compartilhado.aplicacao.RecursoNaoEncontradoException;
import com.rotavital.compartilhado.aplicacao.RegraDeNegocioException;
import com.rotavital.distribuicao.negocio.aplicacao.RedeDistribuicaoService;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.rotavital.requisicao.apresentacao.dto.NovaRequisicaoRequest;
import com.rotavital.requisicao.negocio.dominio.AlocadorDeBolsas;
import com.rotavital.estoque.negocio.dominio.BancoDeSangue;
import com.rotavital.requisicao.negocio.dominio.FilaRequisicoesHospitalares;
import com.rotavital.distribuicao.negocio.dominio.Hospital;
import com.rotavital.requisicao.negocio.dominio.PilhaOperacoes;
import com.rotavital.requisicao.negocio.dominio.RequisicaoHospitalar;
import com.rotavital.distribuicao.negocio.dominio.RoteirizadorVizinhoMaisProximo;

/**
 * Fluxo integrado da AV2 (AED): recebe os pedidos, aloca as bolsas compatíveis por validade e
 * calcula a rota de entrega. A regra está no domínio ({@link AlocadorDeBolsas}); aqui só se carregam
 * o banco, os hospitais e a rede, dentro de uma transação: as bolsas reservadas são gravadas no
 * commit, e se nenhuma bolsa for alocada a exceção desfaz tudo.
 */
@Service
public class AlocacaoService
{
    // Mesmo limite da constraint ck_requisicao_quantidade da tabela requisicao_hospitalar.
    private static final int QUANTIDADE_MAXIMA = 100;

    private final ConsultaDeBancos bancos;
    private final ConsultaDeHospitais hospitais;
    private final RedeDistribuicaoService redeDistribuicao;
    private final Clock relogio;

    public AlocacaoService(ConsultaDeBancos bancos, ConsultaDeHospitais hospitais,
            RedeDistribuicaoService redeDistribuicao, Clock relogio)
    {
        this.bancos = bancos;
        this.hospitais = hospitais;
        this.redeDistribuicao = redeDistribuicao;
        this.relogio = relogio;
    }

    @Transactional
    public AlocadorDeBolsas.Resultado alocar(String bancoId, List<NovaRequisicaoRequest> pedidos)
    {
        if (bancoId == null || bancoId.isBlank())
        {
            throw new DadosInvalidosException("O campo 'bancoId' é obrigatório.");
        }
        if (pedidos == null || pedidos.isEmpty())
        {
            throw new DadosInvalidosException("Envie pelo menos um pedido em 'pedidos'.");
        }

        BancoDeSangue banco = bancos.buscar(bancoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Nenhum banco de sangue encontrado com id " + bancoId + "."));

        // Os pedidos entram na fila da AV1 na ordem em que vieram: é a ordem de atendimento.
        FilaRequisicoesHospitalares fila = new FilaRequisicoesHospitalares();
        for (NovaRequisicaoRequest pedido : pedidos)
        {
            fila.adicionar(requisicao(pedido));
        }

        AlocadorDeBolsas alocador = new AlocadorDeBolsas(banco.getEstoque().indice(),
                new RoteirizadorVizinhoMaisProximo(redeDistribuicao.carregarRede()), new PilhaOperacoes<>());
        AlocadorDeBolsas.Resultado resultado = alocador.processar(fila, bancoId, LocalDate.now(relogio));

        if (resultado.bolsasAlocadas() == 0)
        {
            // 422: os pedidos estão certos, só não há bolsa compatível agora; nada é reservado.
            throw new RegraDeNegocioException("Nenhuma bolsa compatível e dentro da validade no estoque de "
                    + bancoId + " para os pedidos enviados; as requisições continuam PENDENTE.");
        }
        return resultado;
    }

    private RequisicaoHospitalar requisicao(NovaRequisicaoRequest pedido)
    {
        if (pedido == null || pedido.hospitalId() == null || pedido.tipoComponente() == null
                || pedido.tipoSanguineo() == null)
        {
            throw new DadosInvalidosException("Cada pedido precisa de 'hospitalId', 'tipoComponente' e 'tipoSanguineo'.");
        }
        if (pedido.quantidade() < 1 || pedido.quantidade() > QUANTIDADE_MAXIMA)
        {
            throw new DadosInvalidosException("O campo 'quantidade' deve estar entre 1 e " + QUANTIDADE_MAXIMA + ".");
        }

        Hospital hospital = hospitais.buscar(pedido.hospitalId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Nenhum hospital encontrado com id " + pedido.hospitalId() + "."));
        return new RequisicaoHospitalar(hospital, pedido.tipoComponente(), pedido.tipoSanguineo(), pedido.quantidade());
    }
}

package com.rotavital.requisicao.apresentacao;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.rotavital.requisicao.apresentacao.dto.AlocacaoDaRequisicaoDTO;
import com.rotavital.requisicao.apresentacao.dto.AlocacaoIntegradaDTO;
import com.rotavital.requisicao.apresentacao.dto.NovaAlocacaoRequest;
import com.rotavital.distribuicao.apresentacao.dto.RotaDeEntregaDTO;
import com.rotavital.requisicao.negocio.dominio.AlocadorDeBolsas;
import com.rotavital.requisicao.negocio.aplicacao.AlocacaoService;

/**
 * AV2 (AED) — do pedido à rota. Os pedidos entram na fila, cada um recebe as bolsas compatíveis
 * (matriz ABO/Rh) de validade mais próxima (FEFO), buscadas pelo índice hash, e a resposta traz a
 * rota de entrega pelo vizinho mais próximo. 201 com as alocações; 422 se nenhuma bolsa servir;
 * 404 para banco ou hospital inexistente; 400 para pedido mal preenchido (TratadorDeErros).
 */
@RestController
@RequestMapping("/api/v1")
public class AlocacaoController
{
    private final AlocacaoService alocacaoService;

    public AlocacaoController(AlocacaoService alocacaoService)
    {
        this.alocacaoService = alocacaoService;
    }

    @PostMapping("/alocacoes")
    @ResponseStatus(HttpStatus.CREATED)
    public AlocacaoIntegradaDTO alocar(@RequestBody NovaAlocacaoRequest pedido)
    {
        AlocadorDeBolsas.Resultado resultado = alocacaoService.alocar(pedido.bancoId(), pedido.pedidos());
        return new AlocacaoIntegradaDTO(pedido.bancoId(), resultado.bolsasAlocadas(),
                resultado.alocacoes().stream().map(AlocacaoDaRequisicaoDTO::de).toList(),
                resultado.rota().map(RotaDeEntregaDTO::de).orElse(null));
    }
}

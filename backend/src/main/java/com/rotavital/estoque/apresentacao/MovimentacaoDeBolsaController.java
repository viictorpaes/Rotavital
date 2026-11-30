package com.rotavital.estoque.apresentacao;

import com.rotavital.compartilhado.web.CabecalhosHttp;

import java.util.UUID;

import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.rotavital.estoque.apresentacao.dto.AtualizarBolsaRequest;
import com.rotavital.estoque.apresentacao.dto.BolsaHemocomponenteDTO;
import com.rotavital.estoque.negocio.dominio.Bolsa;
import com.rotavital.estoque.negocio.dominio.StatusBolsa;
import com.rotavital.estoque.negocio.aplicacao.CorrecaoDeBolsaService;
import com.rotavital.compartilhado.aplicacao.DadosInvalidosException;
import com.rotavital.estoque.negocio.aplicacao.MovimentacaoDeBolsaService;
import com.rotavital.estoque.negocio.aplicacao.ReservarBolsa;
import com.rotavital.estoque.apresentacao.dto.ReservarBolsaRequest;

// HU-08 — baixa da bolsa ao concluir o procedimento (e as demais movimentações de status).
// HU-03 — correção dos dados de uma bolsa disponível, no mesmo PATCH (uma coisa de cada vez).
@RestController
@RequestMapping("/api/v1")
public class MovimentacaoDeBolsaController
{
    private final MovimentacaoDeBolsaService movimentacaoDeBolsaService;
    private final CorrecaoDeBolsaService correcaoDeBolsaService;
    private final ReservarBolsa reservarBolsa;

    public MovimentacaoDeBolsaController(MovimentacaoDeBolsaService movimentacaoDeBolsaService,
            CorrecaoDeBolsaService correcaoDeBolsaService, ReservarBolsa reservarBolsa)
    {
        this.movimentacaoDeBolsaService = movimentacaoDeBolsaService;
        this.correcaoDeBolsaService = correcaoDeBolsaService;
        this.reservarBolsa = reservarBolsa;
    }

    // HU-11: reserva a bolsa para uma requisição, só se ela estiver apta. Só o admin (X-Usuario-Id).
    // 200 com a bolsa reservada; 400 sem requisicaoId; 401/403 sem permissão; 404 bolsa inexistente;
    // 422 quando a bolsa recusa (vencida, fora da faixa de temperatura ou em outro status).
    @PostMapping("/hemocomponentes/{id}/reserva")
    public BolsaHemocomponenteDTO reservar(@PathVariable("id") String id,
            @RequestHeader(name = CabecalhosHttp.USUARIO, required = false) UUID usuarioId,
            @RequestBody ReservarBolsaRequest pedido)
    {
        return BolsaHemocomponenteDTO.de(reservarBolsa.reservar(usuarioId, id, pedido == null ? null : pedido.requisicaoId()));
    }

    // Contrato (docs/openapi.yaml): {"status": "UTILIZADA"} muda o status; {"volumeMl": 430, ...} corrige
    // os dados. A correção exige o header X-Usuario-Id (médico ou admin; tipo sanguíneo só admin), e o
    // descarte {"status": "DESCARTADA", "categoriaDescarte": "VALIDADE_EXPIRADA"} exige admin (PI3-243).
    @PatchMapping("/hemocomponentes/{id}")
    public BolsaHemocomponenteDTO atualizar(@PathVariable("id") String id,
            @RequestHeader(name = CabecalhosHttp.USUARIO, required = false) UUID usuarioId,
            @RequestBody AtualizarBolsaRequest dados)
    {
        if (dados.temCorrecao() && dados.status() != null)
        {
            throw new DadosInvalidosException("Mude o status ou corrija os dados da bolsa, uma coisa de cada vez.");
        }
        if (!dados.temCorrecao() && dados.status() == null)
        {
            throw new DadosInvalidosException("Envie o novo status ou ao menos um campo para corrigir.");
        }

        Bolsa bolsa;
        if (dados.temCorrecao())
        {
            bolsa = correcaoDeBolsaService.corrigir(usuarioId, id, dados);
        }
        else if (dados.status() == StatusBolsa.DESCARTADA)
        {
            bolsa = movimentacaoDeBolsaService.descartar(usuarioId, id, dados.categoriaDescarte(), dados.motivoDescarte());
        }
        else
        {
            bolsa = movimentacaoDeBolsaService.alterarStatus(id, dados.status());
        }

        return BolsaHemocomponenteDTO.de(bolsa);
    }
}

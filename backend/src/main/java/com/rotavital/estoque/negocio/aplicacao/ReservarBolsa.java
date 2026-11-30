package com.rotavital.estoque.negocio.aplicacao;

import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.rotavital.acesso.negocio.aplicacao.IdentificacaoService;
import com.rotavital.acesso.negocio.dominio.PapelUsuario;
import com.rotavital.compartilhado.aplicacao.DadosInvalidosException;
import com.rotavital.compartilhado.aplicacao.RecursoNaoEncontradoException;
import com.rotavital.compartilhado.aplicacao.RegraDeNegocioException;
import com.rotavital.estoque.negocio.dominio.Bolsa;
import com.rotavital.estoque.negocio.dominio.MovimentacaoInvalidaException;

/**
 * Caso de uso da HU-11: reservar para uma requisição só bolsa apta (Parte 2 de SO, seção C.2.1).
 *
 * <ol>
 *   <li>confere o papel ADMIN de quem chama (401 sem usuário, 403 para outro papel);</li>
 *   <li>carrega a bolsa pela porta {@link BolsaRepository} (404 se não existir);</li>
 *   <li>pede à raiz {@code bolsa.reservarPara(requisicao, hoje)}: a regra (I1, I2 e I3) está na Bolsa,
 *       não aqui. Se a bolsa recusar, responde 422 e nada é gravado;</li>
 *   <li>a transação grava a bolsa e a movimentação nova (cascata do agregado).</li>
 * </ol>
 */
@Service
public class ReservarBolsa
{
    private final BolsaRepository bolsas;
    private final IdentificacaoService identificacao;
    private final Clock relogio;

    public ReservarBolsa(BolsaRepository bolsas, IdentificacaoService identificacao, Clock relogio)
    {
        this.bolsas = bolsas;
        this.identificacao = identificacao;
        this.relogio = relogio;
    }

    @Transactional
    public Bolsa reservar(UUID usuarioId, String codigoDaBolsa, String requisicaoId)
    {
        identificacao.exigir(usuarioId, "reservar uma bolsa", PapelUsuario.ADMIN);
        if (requisicaoId == null || requisicaoId.isBlank())
        {
            throw new DadosInvalidosException("Informe a requisição que a bolsa vai atender (requisicaoId).");
        }

        Bolsa bolsa = bolsas.findById(codigoDaBolsa)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Nenhuma bolsa encontrada com id " + codigoDaBolsa + "."));
        try
        {
            bolsa.reservarPara(requisicaoId.strip(), LocalDate.now(relogio));
        }
        catch (MovimentacaoInvalidaException recusa)
        {
            throw new RegraDeNegocioException(recusa.getMessage());
        }
        return bolsa;
    }
}

package com.rotavital.requisicao.negocio.dominio;

import com.rotavital.distribuicao.negocio.dominio.RotaDeEntrega;
import com.rotavital.distribuicao.negocio.dominio.RoteirizadorVizinhoMaisProximo;
import com.rotavital.estoque.negocio.dominio.BolsaHemocomponente;
import com.rotavital.estoque.negocio.dominio.IndiceDeEstoque;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Fluxo integrado da AV2 (AED): do pedido à rota. Junta os quatro algoritmos com as estruturas da AV1.
 *
 * <ol>
 *   <li>retira as requisições da {@link FilaRequisicoesHospitalares} na ordem de chegada (FIFO);</li>
 *   <li>para cada bolsa pedida, consulta o {@link IndiceDeEstoque} só nos tipos que a
 *       {@link MatrizDeCompatibilidade} aceita e pega a de validade mais próxima (FEFO);</li>
 *   <li>reserva a bolsa, tira do índice e registra a operação na {@link PilhaOperacoes};</li>
 *   <li>calcula a rota pelo {@link RoteirizadorVizinhoMaisProximo}, saindo do banco e passando
 *       pelos hospitais que receberam bolsas.</li>
 * </ol>
 *
 * É a tradução de {@code alocacao_processar_fila} ({@code c/alocacao.c}).
 */
public class AlocadorDeBolsas
{
    /** O que cada requisição recebeu. ALOCADA se veio tudo; senão continua PENDENTE. */
    public record AlocacaoDaRequisicao(RequisicaoHospitalar requisicao, List<BolsaHemocomponente> bolsas)
    {
        public AlocacaoDaRequisicao
        {
            bolsas = List.copyOf(bolsas);
        }

        public boolean atendidaPorCompleto()
        {
            return bolsas.size() == requisicao.getQuantidade();
        }
    }

    /** Alocações na ordem da fila e a rota de entrega (vazia se nenhuma bolsa foi alocada). */
    public record Resultado(List<AlocacaoDaRequisicao> alocacoes, Optional<RotaDeEntrega> rota)
    {
        public Resultado
        {
            alocacoes = List.copyOf(alocacoes);
        }

        public int bolsasAlocadas()
        {
            return alocacoes.stream().mapToInt(a -> a.bolsas().size()).sum();
        }
    }

    private final IndiceDeEstoque indice;
    private final RoteirizadorVizinhoMaisProximo roteirizador;
    private final PilhaOperacoes<String> historico;

    public AlocadorDeBolsas(IndiceDeEstoque indice, RoteirizadorVizinhoMaisProximo roteirizador,
            PilhaOperacoes<String> historico)
    {
        this.indice = indice;
        this.roteirizador = roteirizador;
        this.historico = historico;
    }

    /** Processa a fila inteira (ela termina vazia). */
    public Resultado processar(FilaRequisicoesHospitalares fila, String bancoId, LocalDate hoje)
    {
        List<AlocacaoDaRequisicao> alocacoes = new ArrayList<>();
        Set<String> destinos = new LinkedHashSet<>(); // Hospitais atendidos, sem repetir, na ordem da fila

        // 1. FIFO: a requisição que chegou primeiro é atendida primeiro.
        Optional<RequisicaoHospitalar> proxima;
        while ((proxima = fila.retirarProxima()).isPresent())
        {
            RequisicaoHospitalar requisicao = proxima.get();
            List<BolsaHemocomponente> reservadas = new ArrayList<>();

            for (int i = 0; i < requisicao.getQuantidade(); i++)
            {
                // 2. Índice hash + matriz ABO/Rh + FEFO numa consulta só.
                Optional<BolsaHemocomponente> bolsa = indice.melhorCompativel(
                        requisicao.getTipoComponente(), requisicao.getTipoSanguineo(), hoje);
                if (bolsa.isEmpty())
                {
                    break; // Acabaram as compatíveis: o resto do pedido fica pendente
                }

                // 3. Reserva e tira do índice: ele só guarda bolsas disponíveis.
                bolsa.get().reservar();
                indice.remover(bolsa.get());
                reservadas.add(bolsa.get());
                historico.registrar("RESERVAR_BOLSA " + bolsa.get().getId() + " -> " + requisicao.getId());
            }

            if (reservadas.size() == requisicao.getQuantidade())
            {
                requisicao.marcarComoAlocada();
            }
            if (!reservadas.isEmpty())
            {
                destinos.add(requisicao.getHospital().getId());
            }
            alocacoes.add(new AlocacaoDaRequisicao(requisicao, reservadas));
        }

        // 4. Rota de entrega pelos hospitais atendidos.
        Optional<RotaDeEntrega> rota = destinos.isEmpty()
                ? Optional.empty()
                : Optional.of(roteirizador.calcular(bancoId, destinos));

        return new Resultado(alocacoes, rota);
    }
}

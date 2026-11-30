package com.rotavital.estoque.negocio.aplicacao;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;

import com.rotavital.compartilhado.dominio.TipoComponente;
import com.rotavital.compartilhado.dominio.TipoSanguineo;
import com.rotavital.estoque.negocio.dominio.Bolsa;
import com.rotavital.estoque.negocio.dominio.StatusBolsa;

/**
 * Porta de saída do Estoque para guardar e buscar bolsas (Clean Architecture, Parte 2 seção C.2.1).
 * Os casos de uso só conhecem esta interface; quem implementa é o adaptador BolsaRepositoryJpa, na camada
 * de dados. Nos testes unitários, um repositório falso em memória toma o lugar dele.
 */
public interface BolsaRepository
{
    Optional<Bolsa> findById(String codigo);

    /** Guarda uma bolsa nova (INSERT): código repetido é erro, nunca sobrescreve a bolsa que já existe. */
    Bolsa adicionar(Bolsa bolsa);

    // Uma doação gera no máximo uma bolsa de cada componente (constraint uq_bolsa_lote_componente).
    boolean existsByLoteSinteticoAndTipoComponente(String loteSintetico, TipoComponente tipoComponente);

    // Na correção de uma bolsa, o lote só é repetido se outra bolsa (código diferente) já o usar.
    boolean existsByLoteSinteticoAndTipoComponenteAndIdNot(String loteSintetico, TipoComponente tipoComponente, String id);

    // Códigos que começam com a sigla do componente (ex.: "CH" → CH-1042, CH-1043…), para gerar o próximo.
    List<String> buscarIdsComSigla(String sigla);

    // Listagem com filtros opcionais (filtro nulo não restringe), paginada e em ordem FEFO.
    List<Bolsa> buscarComFiltros(String bancoId, TipoComponente tipoComponente, TipoSanguineo tipoSanguineo,
            StatusBolsa status, Pageable pagina);

    // A mesma listagem, só com as bolsas ativas (sem DESCARTADA e UTILIZADA).
    List<Bolsa> buscarAtivasComFiltros(String bancoId, TipoComponente tipoComponente, TipoSanguineo tipoSanguineo,
            Pageable pagina);
}

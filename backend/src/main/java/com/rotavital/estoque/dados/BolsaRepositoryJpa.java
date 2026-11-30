package com.rotavital.estoque.dados;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.rotavital.compartilhado.dominio.TipoComponente;
import com.rotavital.compartilhado.dominio.TipoSanguineo;
import com.rotavital.estoque.negocio.aplicacao.BolsaRepository;
import com.rotavital.estoque.negocio.dominio.Bolsa;
import com.rotavital.estoque.negocio.dominio.StatusBolsa;

/**
 * Adaptador de saída: implementa a porta BolsaRepository com Spring Data JPA sobre a tabela
 * bolsa_hemocomponente. O mapeamento da Bolsa fica em META-INF/jpa/estoque.orm.xml, também nesta
 * camada: a classe do domínio não tem nenhuma anotação de JPA.
 */
public interface BolsaRepositoryJpa extends JpaRepository<Bolsa, String>, BolsaRepository, AdicaoDeBolsa
{
    @Override
    boolean existsByLoteSinteticoAndTipoComponente(String loteSintetico, TipoComponente tipoComponente);

    @Override
    boolean existsByLoteSinteticoAndTipoComponenteAndIdNot(String loteSintetico, TipoComponente tipoComponente, String id);

    @Override
    @Query("select b.id from Bolsa b where b.id like concat(:sigla, '-%')")
    List<String> buscarIdsComSigla(@Param("sigla") String sigla);

    @Override
    @Query("""
            select b from Bolsa b
            where (:bancoId is null or b.bancoOrigem.id = :bancoId)
              and (:tipoComponente is null or b.tipoComponente = :tipoComponente)
              and (:tipoSanguineo is null or b.tipoSanguineo = :tipoSanguineo)
              and (:status is null or b.status = :status)
            order by b.dataValidade asc, b.id asc
            """)
    List<Bolsa> buscarComFiltros(@Param("bancoId") String bancoId,
            @Param("tipoComponente") TipoComponente tipoComponente,
            @Param("tipoSanguineo") TipoSanguineo tipoSanguineo,
            @Param("status") StatusBolsa status,
            Pageable pagina);

    @Override
    @Query("""
            select b from Bolsa b
            where (:bancoId is null or b.bancoOrigem.id = :bancoId)
              and (:tipoComponente is null or b.tipoComponente = :tipoComponente)
              and (:tipoSanguineo is null or b.tipoSanguineo = :tipoSanguineo)
              and b.status not in (com.rotavital.estoque.negocio.dominio.StatusBolsa.DESCARTADA, com.rotavital.estoque.negocio.dominio.StatusBolsa.UTILIZADA)
            order by b.dataValidade asc, b.id asc
            """)
    List<Bolsa> buscarAtivasComFiltros(@Param("bancoId") String bancoId,
            @Param("tipoComponente") TipoComponente tipoComponente,
            @Param("tipoSanguineo") TipoSanguineo tipoSanguineo,
            Pageable pagina);
}

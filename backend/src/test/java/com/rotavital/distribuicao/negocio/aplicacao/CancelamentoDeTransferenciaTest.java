package com.rotavital.distribuicao.negocio.aplicacao;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.rotavital.acesso.negocio.dominio.PapelUsuario;
import com.rotavital.acesso.negocio.dominio.Usuario;
import com.rotavital.compartilhado.dominio.Endereco;
import com.rotavital.compartilhado.dominio.TipoComponente;
import com.rotavital.compartilhado.dominio.TipoSanguineo;
import com.rotavital.compartilhado.geo.FonteDoTrajeto;
import com.rotavital.compartilhado.geo.Trajeto;
import com.rotavital.distribuicao.dados.TransferenciaDeBolsaRepository;
import com.rotavital.distribuicao.negocio.dominio.Hospital;
import com.rotavital.distribuicao.negocio.dominio.StatusTransferencia;
import com.rotavital.distribuicao.negocio.dominio.TransferenciaDeBolsa;
import com.rotavital.estoque.negocio.dominio.BancoDeSangue;
import com.rotavital.estoque.negocio.dominio.Bolsa;
import com.rotavital.estoque.negocio.dominio.BolsaDescartada;
import com.rotavital.estoque.negocio.dominio.CategoriaDescarte;
import com.rotavital.testes.RepositorioFalso;

// Evento entre contextos (opcional da Parte 3): o Estoque publica BolsaDescartada e a Distribuição,
// que é dona da transferência, cancela a que estava em trânsito.
public class CancelamentoDeTransferenciaTest
{
    private static final OffsetDateTime AGORA = OffsetDateTime.of(2026, 11, 2, 10, 0, 0, 0, ZoneOffset.ofHours(-3));

    @Test
    public void bolsaDescartadaCancelaATransferenciaEmTransito()
    {
        BancoDeSangue hemope = new BancoDeSangue("BS-01", "Hemope", new Endereco("Recife/PE", -8.05, -34.88));
        Hospital clinicas = new Hospital("hc-pe", "Hospital das Clínicas", new Endereco("Recife/PE", -8.05, -34.94));
        Bolsa bolsa = new Bolsa("CH-1042", TipoComponente.HEMACIAS, TipoSanguineo.O_NEGATIVO,
                LocalDate.of(2026, 10, 25), LocalDate.of(2026, 11, 20), "LOTE-1", 450.0, 4.0, "R1", hemope);
        Usuario medico = new Usuario(UUID.randomUUID(), null, "Dra. Ana", PapelUsuario.MEDICO, null, null);
        TransferenciaDeBolsa transferencia = TransferenciaDeBolsa.despachar(bolsa, clinicas,
                new Trajeto(9.4, 21, FonteDoTrajeto.ESTIMATIVA, null), medico, AGORA);

        TransferenciaDeBolsaRepository transferencias = RepositorioFalso.respondendo(TransferenciaDeBolsaRepository.class,
                Map.of("findByBolsaIdAndStatus", argumentos -> "CH-1042".equals(argumentos[0])
                        && argumentos[1] == StatusTransferencia.EM_TRANSITO ? Optional.of(transferencia) : Optional.empty()));

        new CancelamentoDeTransferencia(transferencias)
                .quandoABolsaForDescartada(new BolsaDescartada("CH-1042", CategoriaDescarte.TEMPERATURA_FORA_DO_PADRAO, AGORA));

        Assertions.assertEquals(StatusTransferencia.CANCELADA, transferencia.getStatus());
    }

    @Test
    public void bolsaSemTransferenciaNaoQuebraNada()
    {
        TransferenciaDeBolsaRepository transferencias = RepositorioFalso.respondendo(TransferenciaDeBolsaRepository.class,
                "findByBolsaIdAndStatus", argumentos -> Optional.empty());

        Assertions.assertDoesNotThrow(() -> new CancelamentoDeTransferencia(transferencias)
                .quandoABolsaForDescartada(new BolsaDescartada("CH-1099", CategoriaDescarte.BOLSA_DANIFICADA, AGORA)));
    }
}

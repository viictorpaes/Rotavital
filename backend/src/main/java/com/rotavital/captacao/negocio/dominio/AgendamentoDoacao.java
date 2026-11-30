package com.rotavital.captacao.negocio.dominio;

import com.rotavital.acesso.negocio.dominio.Usuario;
import com.rotavital.estoque.negocio.dominio.BancoDeSangue;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Doação marcada por um doador em um banco de sangue (HU-09, HU-10, tabela agendamento_doacao).
 * doador_papel e banco_tipo ficam com o default do banco ('DOADOR' e 'BANCO_DE_SANGUE').
 */
public class AgendamentoDoacao
{
    // Gerado pelo Hibernate ao gravar; assim o save() do Spring Data insere direto, sem consultar antes.
    private UUID id;

    private Usuario doador;

    private BancoDeSangue banco;

    private CampanhaDoacao campanha;

    private OffsetDateTime agendadoPara;

    private StatusAgendamento status;

    private OffsetDateTime criadoEm;

    // Exigido pelo Hibernate para criar o objeto ao ler do banco; no código, use o construtor com parâmetros.
    protected AgendamentoDoacao()
    {
    }

    public AgendamentoDoacao(Usuario doador, BancoDeSangue banco, CampanhaDoacao campanha,
            OffsetDateTime agendadoPara, OffsetDateTime criadoEm)
    {
        this.doador = doador;
        this.banco = banco;
        this.campanha = campanha;
        this.agendadoPara = agendadoPara;
        this.status = StatusAgendamento.AGENDADO;
        this.criadoEm = criadoEm;
    }

    public boolean estaEmAberto()
    {
        return status == StatusAgendamento.AGENDADO;
    }

    public void remarcar(OffsetDateTime novoHorario)
    {
        this.agendadoPara = novoHorario;
    }

    public void mudarStatus(StatusAgendamento novo)
    {
        this.status = novo;
    }

    public UUID getId()
    {
        return id;
    }

    public Usuario getDoador()
    {
        return doador;
    }

    public BancoDeSangue getBanco()
    {
        return banco;
    }

    public CampanhaDoacao getCampanha()
    {
        return campanha;
    }

    public OffsetDateTime getAgendadoPara()
    {
        return agendadoPara;
    }

    public StatusAgendamento getStatus()
    {
        return status;
    }

    public OffsetDateTime getCriadoEm()
    {
        return criadoEm;
    }
}

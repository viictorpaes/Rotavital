package com.rotavital.captacao.negocio.dominio;

import com.rotavital.acesso.negocio.dominio.Usuario;
import com.rotavital.atendimento.negocio.dominio.Paciente;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Paciente divulgado para doação (HU-06, tabela campanha_doacao). Só um médico publica
 * (publicada_por_papel fica com o default 'MEDICO' do banco) e o paciente tem no máximo
 * uma campanha ativa.
 */
public class CampanhaDoacao
{
    // Gerado pelo Hibernate ao gravar; assim o save() do Spring Data insere direto, sem consultar antes.
    private UUID id;

    private Paciente paciente;

    private Usuario publicadaPor;

    private OffsetDateTime publicadaEm;

    private StatusCampanha status;

    private OffsetDateTime encerradaEm;

    // Exigido pelo Hibernate para criar o objeto ao ler do banco; no código, use o construtor com parâmetros.
    protected CampanhaDoacao()
    {
    }

    public CampanhaDoacao(Paciente paciente, Usuario publicadaPor, OffsetDateTime publicadaEm)
    {
        this.paciente = paciente;
        this.publicadaPor = publicadaPor;
        this.publicadaEm = publicadaEm;
        this.status = StatusCampanha.ATIVA;
    }

    public boolean estaAtiva()
    {
        return status == StatusCampanha.ATIVA;
    }

    public void encerrar(OffsetDateTime quando)
    {
        this.status = StatusCampanha.ENCERRADA;
        this.encerradaEm = quando;
    }

    public UUID getId()
    {
        return id;
    }

    public Paciente getPaciente()
    {
        return paciente;
    }

    public Usuario getPublicadaPor()
    {
        return publicadaPor;
    }

    public OffsetDateTime getPublicadaEm()
    {
        return publicadaEm;
    }

    public StatusCampanha getStatus()
    {
        return status;
    }

    public OffsetDateTime getEncerradaEm()
    {
        return encerradaEm;
    }
}

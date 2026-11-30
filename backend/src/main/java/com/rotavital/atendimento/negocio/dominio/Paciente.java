package com.rotavital.atendimento.negocio.dominio;

import com.rotavital.compartilhado.dominio.TipoComponente;
import com.rotavital.compartilhado.dominio.TipoSanguineo;
import com.rotavital.distribuicao.negocio.dominio.Hospital;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.Period;
import java.util.UUID;

/**
 * Pessoa que precisa de hemocomponente (tabela paciente). Na campanha de doação (HU-06),
 * é quem aparece para os doadores na tela de Doações e no portal.
 * hospital_tipo e atualizado_em ficam com o default e o gatilho do banco.
 */
public class Paciente
{
    // Gerado pelo Hibernate ao gravar; assim o save() do Spring Data insere direto, sem consultar antes.
    private UUID id;

    private Hospital hospital;

    private String nome;

    private Sexo sexo;

    private LocalDate dataNascimento;

    private TipoSanguineo tipoSanguineo;

    private TipoComponente tipoComponente;

    private int unidadesNecessarias;

    private String causa;

    private Gravidade gravidade;

    private StatusPaciente status;

    private OffsetDateTime criadoEm;

    // Exigido pelo Hibernate para criar o objeto ao ler do banco; no código, use o construtor com parâmetros.
    protected Paciente()
    {
    }

    public Paciente(Hospital hospital, String nome, Sexo sexo, LocalDate dataNascimento, TipoSanguineo tipoSanguineo,
            TipoComponente tipoComponente, int unidadesNecessarias, String causa, Gravidade gravidade,
            OffsetDateTime criadoEm)
    {
        this.status = StatusPaciente.AGUARDANDO;
        this.criadoEm = criadoEm;
        atualizar(hospital, nome, sexo, dataNascimento, tipoSanguineo, tipoComponente, unidadesNecessarias, causa,
                gravidade);
    }

    // Edição da campanha: troca os dados clínicos divulgados, mantendo id, status e data de criação.
    public void atualizar(Hospital hospital, String nome, Sexo sexo, LocalDate dataNascimento,
            TipoSanguineo tipoSanguineo, TipoComponente tipoComponente, int unidadesNecessarias, String causa,
            Gravidade gravidade)
    {
        this.hospital = hospital;
        this.nome = nome.trim();
        this.sexo = sexo;
        this.dataNascimento = dataNascimento;
        this.tipoSanguineo = tipoSanguineo;
        this.tipoComponente = tipoComponente;
        this.unidadesNecessarias = unidadesNecessarias;
        this.causa = causa.trim();
        this.gravidade = gravidade;
    }

    public int idadeEm(LocalDate data)
    {
        return Period.between(dataNascimento, data).getYears();
    }

    public UUID getId()
    {
        return id;
    }

    public Hospital getHospital()
    {
        return hospital;
    }

    public String getNome()
    {
        return nome;
    }

    public Sexo getSexo()
    {
        return sexo;
    }

    public LocalDate getDataNascimento()
    {
        return dataNascimento;
    }

    public TipoSanguineo getTipoSanguineo()
    {
        return tipoSanguineo;
    }

    public TipoComponente getTipoComponente()
    {
        return tipoComponente;
    }

    public int getUnidadesNecessarias()
    {
        return unidadesNecessarias;
    }

    public String getCausa()
    {
        return causa;
    }

    public Gravidade getGravidade()
    {
        return gravidade;
    }

    public StatusPaciente getStatus()
    {
        return status;
    }

    public OffsetDateTime getCriadoEm()
    {
        return criadoEm;
    }
}

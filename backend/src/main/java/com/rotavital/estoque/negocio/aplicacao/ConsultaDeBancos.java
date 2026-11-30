package com.rotavital.estoque.negocio.aplicacao;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.rotavital.estoque.dados.BancoDeSangueRepository;
import com.rotavital.estoque.negocio.dominio.BancoDeSangue;

/**
 * Interface pública do Estoque para os outros contextos (serviço aberto, relações 1 e 6 do mapa de
 * contextos): a Requisição e a Captação pedem o banco de sangue aqui, e não ao repositório do Estoque.
 */
@Service
public class ConsultaDeBancos
{
    private final BancoDeSangueRepository bancos;

    public ConsultaDeBancos(BancoDeSangueRepository bancos)
    {
        this.bancos = bancos;
    }

    public Optional<BancoDeSangue> buscar(String bancoId)
    {
        return bancos.findById(bancoId);
    }

    public List<BancoDeSangue> listar()
    {
        return bancos.findAll();
    }
}

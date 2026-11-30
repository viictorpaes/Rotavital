package com.rotavital.captacao.negocio.aplicacao;

import com.rotavital.acesso.negocio.dominio.SessaoAutenticada;
import com.rotavital.acesso.negocio.dominio.Usuario;

// Resultado do cadastro pelo portal: o doador gravado e a sessão, que fica nula enquanto o e-mail não é confirmado.
public record DoadorCadastrado(
        Usuario doador,
        SessaoAutenticada sessao
)

{
    public boolean precisaConfirmarEmail()
    {
        return sessao == null;
    }
}

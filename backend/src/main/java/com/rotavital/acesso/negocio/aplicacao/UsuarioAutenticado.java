package com.rotavital.acesso.negocio.aplicacao;

import com.rotavital.acesso.negocio.dominio.SessaoAutenticada;
import com.rotavital.acesso.negocio.dominio.Usuario;

// Resultado de um login aceito: quem entrou (tabela usuario) e a sessão do Supabase Auth.
public record UsuarioAutenticado(
        Usuario usuario,
        SessaoAutenticada sessao
)

{

}

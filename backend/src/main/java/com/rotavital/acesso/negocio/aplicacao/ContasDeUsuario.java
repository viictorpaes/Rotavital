package com.rotavital.acesso.negocio.aplicacao;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.rotavital.acesso.dados.UsuarioRepository;
import com.rotavital.acesso.negocio.dominio.Usuario;

/**
 * Interface pública do Acesso para os outros contextos (relação 7 do mapa, conformista): o cadastro do
 * doador (Captação) consulta e grava o usuário por aqui, e não pelo UsuarioRepository.
 */
@Service
public class ContasDeUsuario
{
    private final UsuarioRepository usuarios;

    public ContasDeUsuario(UsuarioRepository usuarios)
    {
        this.usuarios = usuarios;
    }

    public boolean emailJaCadastrado(String email)
    {
        return usuarios.existsByEmailIgnoreCase(email);
    }

    public Optional<Usuario> buscarPelaContaDeAutenticacao(UUID authUserId)
    {
        return usuarios.findByAuthUserId(authUserId);
    }

    public Usuario guardar(Usuario usuario)
    {
        return usuarios.save(usuario);
    }
}

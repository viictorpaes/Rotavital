package com.rotavital.acesso.apresentacao;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.rotavital.acesso.apresentacao.dto.AcessoDTO;
import com.rotavital.acesso.apresentacao.dto.NovoAcessoRequest;
import com.rotavital.acesso.negocio.aplicacao.AutenticacaoService;
import com.rotavital.acesso.negocio.aplicacao.UsuarioAutenticado;

@RestController
@RequestMapping("/api/v1")
public class AcessoController
{
    private final AutenticacaoService autenticacaoService;

    public AcessoController(AutenticacaoService autenticacaoService)
    {
        this.autenticacaoService = autenticacaoService;
    }

    // Login com e-mail e senha. Os erros (400, 401, 503) saem pelo TratadorDeErros.
    @PostMapping("/acessos")
    public ResponseEntity<AcessoDTO> entrar(@RequestBody NovoAcessoRequest request)
    {
        UsuarioAutenticado autenticado = autenticacaoService.entrar(request.email(), request.senha());
        return ResponseEntity.ok(AcessoDTO.de(autenticado.usuario(), autenticado.sessao()));
    }
}

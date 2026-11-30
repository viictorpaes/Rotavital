package com.rotavital.arquitetura;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Regras de dependência da Parte 2 de SO (seção C.2), conferidas a cada mvn test na esteira: quem quebrar
 * uma delas não passa no CI e não chega à produção. Lê os imports do código de src/main/java, então não
 * precisa de dependência nova (faz o papel do ArchUnit planejado na seção C.2).
 *
 * <ul>
 *   <li>Regra 5: o domínio não depende de banco nem de framework (JPA, Hibernate, Spring).</li>
 *   <li>Regra 4: o domínio não importa apresentação, aplicação nem dados.</li>
 *   <li>Regra 1: a apresentação não usa repositório nem cliente externo (camada de dados).</li>
 *   <li>Regra 6: nenhum contexto acessa a camada de dados (as tabelas) de outro contexto; usa a
 *       interface pública (negocio.aplicacao) dele ou um evento.</li>
 * </ul>
 */
public class RegrasDeArquiteturaTest
{
    private static final Path RAIZ = Path.of("src/main/java/com/rotavital");
    private static final Set<String> CONTEXTOS =
            Set.of("estoque", "requisicao", "distribuicao", "captacao", "atendimento", "acesso");
    private static final Pattern IMPORT = Pattern.compile("^import\\s+(static\\s+)?([\\w.]+)", Pattern.MULTILINE);
    private static final Pattern PACOTE = Pattern.compile("^package\\s+([\\w.]+);", Pattern.MULTILINE);

    private record Classe(String pacote, String nome, List<String> imports)
    {
        String contexto()
        {
            String[] partes = pacote.split("\\.");
            return partes.length > 2 ? partes[2] : "";
        }
    }

    private static List<Classe> classes;

    @BeforeAll
    public static void lerOCodigo() throws IOException
    {
        classes = new ArrayList<>();
        try (Stream<Path> arquivos = Files.walk(RAIZ))
        {
            for (Path arquivo : arquivos.filter(p -> p.toString().endsWith(".java")).toList())
            {
                String texto = Files.readString(arquivo, StandardCharsets.UTF_8);
                Matcher pacote = PACOTE.matcher(texto);
                if (!pacote.find())
                {
                    continue;
                }
                List<String> imports = new ArrayList<>();
                Matcher imp = IMPORT.matcher(texto);
                while (imp.find())
                {
                    imports.add(imp.group(2));
                }
                classes.add(new Classe(pacote.group(1), arquivo.getFileName().toString(), imports));
            }
        }
        Assertions.assertTrue(classes.size() > 100, "O teste precisa enxergar o código do backend.");
    }

    private static boolean ehDominio(Classe classe)
    {
        return classe.pacote().contains(".negocio.dominio") || classe.pacote().equals("com.rotavital.compartilhado.dominio");
    }

    private static void semViolacoes(List<String> violacoes, String regra)
    {
        Assertions.assertTrue(violacoes.isEmpty(), regra + ":\n  " + String.join("\n  ", violacoes));
    }

    @Test
    public void dominioNaoDependeDeBancoNemDeFramework()
    {
        List<String> violacoes = new ArrayList<>();
        for (Classe classe : classes)
        {
            if (!ehDominio(classe))
            {
                continue;
            }
            for (String imp : classe.imports())
            {
                if (imp.startsWith("jakarta.persistence") || imp.startsWith("org.hibernate")
                        || imp.startsWith("org.springframework") || imp.startsWith("com.fasterxml"))
                {
                    violacoes.add(classe.pacote() + "." + classe.nome() + " importa " + imp);
                }
            }
        }
        semViolacoes(violacoes, "Regra 5: o domínio é Java puro (o mapeamento fica em META-INF/jpa/*.orm.xml)");
    }

    @Test
    public void dominioNaoImportaAsCamadasDeFora()
    {
        List<String> violacoes = new ArrayList<>();
        for (Classe classe : classes)
        {
            if (!ehDominio(classe))
            {
                continue;
            }
            for (String imp : classe.imports())
            {
                if (imp.startsWith("com.rotavital.") && (imp.contains(".apresentacao.") || imp.contains(".dados.")
                        || imp.contains(".negocio.aplicacao.") || imp.contains(".compartilhado.web.")))
                {
                    violacoes.add(classe.pacote() + "." + classe.nome() + " importa " + imp);
                }
            }
        }
        semViolacoes(violacoes, "Regra 4: o domínio não conhece apresentação, aplicação nem dados");
    }

    @Test
    public void apresentacaoNaoUsaACamadaDeDados()
    {
        List<String> violacoes = new ArrayList<>();
        for (Classe classe : classes)
        {
            if (!classe.pacote().contains(".apresentacao") && !classe.pacote().contains(".web"))
            {
                continue;
            }
            for (String imp : classe.imports())
            {
                if (imp.startsWith("com.rotavital.") && imp.contains(".dados."))
                {
                    violacoes.add(classe.pacote() + "." + classe.nome() + " importa " + imp);
                }
            }
        }
        semViolacoes(violacoes, "Regra 1: o controller chama a aplicação, nunca um repositório");
    }

    @Test
    public void nenhumContextoAcessaOsDadosDeOutro()
    {
        List<String> violacoes = new ArrayList<>();
        for (Classe classe : classes)
        {
            if (!CONTEXTOS.contains(classe.contexto()))
            {
                continue;
            }
            for (String imp : classe.imports())
            {
                String[] partes = imp.split("\\.");
                if (partes.length > 3 && imp.startsWith("com.rotavital.") && CONTEXTOS.contains(partes[2])
                        && !partes[2].equals(classe.contexto()) && partes[3].equals("dados"))
                {
                    violacoes.add(classe.pacote() + "." + classe.nome() + " importa " + imp);
                }
            }
        }
        semViolacoes(violacoes, "Regra 6: um contexto fala com outro pela interface pública ou por evento");
    }

    @Test
    public void cadaContextoTemAsTresCamadas()
    {
        for (String contexto : CONTEXTOS)
        {
            Path pasta = RAIZ.resolve(contexto);
            Assertions.assertTrue(Files.isDirectory(pasta.resolve("apresentacao")), contexto + " sem apresentacao");
            Assertions.assertTrue(Files.isDirectory(pasta.resolve("negocio/aplicacao")), contexto + " sem negocio.aplicacao");
            Assertions.assertTrue(Files.isDirectory(pasta.resolve("negocio/dominio")), contexto + " sem negocio.dominio");
        }
    }
}

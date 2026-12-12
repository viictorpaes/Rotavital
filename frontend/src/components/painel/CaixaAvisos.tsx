import { useState } from "react";
import { Link } from "react-router-dom";
import { AlertTriangle, ChevronLeft, ChevronRight } from "lucide-react";
import type { AvisoPainel } from "@/types";
import { formatarTempoRelativo, type OrdenacaoAvisos } from "@/lib/painel";
import { PontoStatus } from "@/components/ui/PontoStatus";
import { cn } from "@/lib/utilitarios";

const ORDENACOES: { valor: OrdenacaoAvisos; label: string }[] =
[
  { valor: "severidade", label: "Severidade" },
  { valor: "tempo", label: "Mais recentes" },
];

/** Quantos avisos cabem numa página da caixa. */
export const AVISOS_POR_PAGINA = 5;

const CLASSES_BOTAO_PAGINA =
  "flex items-center gap-1 rounded-md border border-rota-border bg-white px-3 py-1.5 text-sm font-semibold " +
  "text-gray-700 hover:border-gray-400 disabled:cursor-not-allowed disabled:opacity-40";

export function CaixaAvisos({
  avisos,
  ordenacao,
  onOrdenacaoChange,
}: Readonly<{
  avisos: AvisoPainel[];
  ordenacao: OrdenacaoAvisos;
  onOrdenacaoChange: (valor: OrdenacaoAvisos) => void;
}>)
{
  const [pagina, setPagina] = useState(0);

  // A lista muda quando o estoque é recarregado: se a página atual deixou de existir, mostra a última.
  const totalPaginas = Math.max(1, Math.ceil(avisos.length / AVISOS_POR_PAGINA));
  const paginaAtual = Math.min(pagina, totalPaginas - 1);
  const inicio = paginaAtual * AVISOS_POR_PAGINA;
  const avisosDaPagina = avisos.slice(inicio, inicio + AVISOS_POR_PAGINA);

  function mudarOrdenacao(valor: OrdenacaoAvisos)
  {
    onOrdenacaoChange(valor);
    setPagina(0);
  }

  return (
    <section className="space-y-3">
      <div className="flex flex-wrap items-center gap-3">
        <h2 className="font-mono text-xs font-semibold uppercase tracking-widest text-gray-500">
          Caixa de avisos
        </h2>
        <p className="text-xs text-gray-400">{avisos.length} ativos</p>

        <div className="ml-auto flex items-center gap-1" role="group" aria-label="Ordenar avisos">
          {ORDENACOES.map(({ valor, label }) => (
            <button
              key={valor}
              type="button"
              onClick={() => mudarOrdenacao(valor)}
              aria-pressed={ordenacao === valor}
              className={cn(
                "rounded-full px-3 py-1 font-mono text-[11px] font-semibold uppercase tracking-wide transition-colors",
                ordenacao === valor
                  ? "bg-rota-red text-white"
                  : "bg-rota-surface2 text-gray-600 hover:text-gray-900",
              )}
            >
              {label}
            </button>
          ))}
        </div>
      </div>

      <div className="divide-y divide-rota-border overflow-hidden rounded-xl border border-rota-border bg-white">
        {avisosDaPagina.map((aviso) => (
          <Link
            key={aviso.id}
            to={aviso.destino}
            className="flex items-start gap-3 p-4 transition-colors hover:bg-rota-surface2"
          >
            <AlertTriangle
              className={cn(
                "mt-0.5 h-4 w-4 shrink-0",
                aviso.severidade === "critico" ? "text-rota-red" : "text-amber-500",
              )}
            />
            <div className="min-w-0 space-y-1">
              <div className="flex flex-wrap items-center gap-2">
                <PontoStatus status={aviso.severidade} />
                <span className="font-mono text-[11px] text-gray-400">
                  {formatarTempoRelativo(aviso.registradoEm)}
                </span>
              </div>
              <p className="text-sm font-semibold text-gray-900">{aviso.titulo}</p>
              <p className="text-xs text-gray-500">{aviso.detalhe}</p>
            </div>
          </Link>
        ))}
      </div>

      {totalPaginas > 1 && (
        <nav aria-label="Paginação dos avisos" className="flex items-center justify-between gap-3">
          <button
            type="button"
            className={CLASSES_BOTAO_PAGINA}
            disabled={paginaAtual === 0}
            onClick={() => setPagina(paginaAtual - 1)}
          >
            <ChevronLeft className="h-4 w-4" />
            Anterior
          </button>
          <span className="text-center font-mono text-xs text-gray-500">
            Página {paginaAtual + 1} de {totalPaginas}
            <span className="hidden sm:inline">
              {" "}· avisos {inicio + 1}–{inicio + avisosDaPagina.length} de {avisos.length}
            </span>
          </span>
          <button
            type="button"
            className={CLASSES_BOTAO_PAGINA}
            disabled={paginaAtual >= totalPaginas - 1}
            onClick={() => setPagina(paginaAtual + 1)}
          >
            Próxima
            <ChevronRight className="h-4 w-4" />
          </button>
        </nav>
      )}
    </section>
  );
}

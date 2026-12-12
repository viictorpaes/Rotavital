import type { RequisicaoRecebida } from "@/types";

/**
 * Remessas chegando de outras instituições, ainda sem conferência física (HU-05).
 * Mock desta primeira versão — substituído por GET /requisicoes?status=em-transito.
 */
export const requisicoesRecebidas: RequisicaoRecebida[] =
[
  {
    id: "INC-001",
    componente: "Concentrado de Hemácias",
    tipoSanguineo: "O-",
    unidades: 6,
    origem: "Hemocentro Regional de Caruaru",
    chegadaEm: "Hoje · 07:50",
  },
  {
    id: "INC-002",
    componente: "Concentrado de Plaquetas",
    tipoSanguineo: "A+",
    unidades: 4,
    origem: "Hemocentro Regional de Garanhuns",
    chegadaEm: "Hoje · 09:20",
  },
  {
    id: "INC-003",
    componente: "Plasma Fresco Congelado",
    tipoSanguineo: "AB+",
    unidades: 10,
    origem: "Hemocentro de Petrolina — Intercâmbio Sertão",
    chegadaEm: "Hoje · 10:40",
  },
  {
    id: "INC-004",
    componente: "Concentrado de Hemácias",
    tipoSanguineo: "B-",
    unidades: 3,
    origem: "Hospital das Clínicas de PE — devolução de reserva não utilizada",
    chegadaEm: "Hoje · 11:15",
  },
  {
    id: "INC-005",
    componente: "Crioprecipitado",
    tipoSanguineo: "O+",
    unidades: 8,
    origem: "Hemocentro de Alagoas — Intercâmbio PE/AL",
    chegadaEm: "Ontem · 18:30",
  },
];

// Tipos e chamadas da API de geração, indicadores e faturas.

import { api } from "./api";

export type PeriodKey = "dia" | "semana" | "mes" | "ano" | "periodo";

export interface EnergyPoint {
  label: string;
  kwh: number;
}

export interface Invoice {
  id: string;
  mes: string;
  competencia: string;
  consumoKwh: number;
  valor: number;
  vencimento: string;
  status: "paga" | "pendente" | "vencida";
  concessionaria: string;
  /** Mês de referência no formato da API ("2026-08"). */
  competenciaIso: string;
  pagaEm?: string;
}

export interface Inversor {
  id: number;
  codigo: string;
  modelo: string;
  potenciaNominalKw: number;
  potenciaModulosKwp: number;
}

export interface Usina {
  id: number;
  nome: string;
  cidade: string;
  concessionaria: string;
  tarifaKwh: number;
  potenciaKwp: number;
  inversores: Inversor[];
}

export interface Geracao {
  periodo: PeriodKey;
  inicio: string;
  fim: string;
  totalKwh: number;
  pontos: EnergyPoint[];
}

export interface Indicadores {
  periodo: PeriodKey;
  inicio: string;
  fim: string;
  producaoKwh: number;
  variacaoPercentual: number | null;
  potenciaInstantaneaKw: number;
  economiaReais: number;
  co2EvitadoKg: number;
  performanceRatio: number | null;
}

interface FaturaApi {
  id: number;
  competencia: string; // "2026-08"
  consumoKwh: number;
  valor: number;
  vencimento: string; // "2026-09-10"
  pagaEm: string | null;
  status: Invoice["status"];
  concessionaria: string;
}

const MESES = ["Jan", "Fev", "Mar", "Abr", "Mai", "Jun", "Jul", "Ago", "Set", "Out", "Nov", "Dez"];

function filtroPeriodo(period: PeriodKey, de?: string, ate?: string) {
  const q = new URLSearchParams({ periodo: period });
  if (period === "periodo" && de && ate) {
    q.set("de", de);
    q.set("ate", ate);
  }
  return q.toString();
}

export function listarUsinas() {
  return api<Usina[]>("/api/usinas");
}

export interface NovaUsina {
  nome: string;
  cidade: string;
  concessionaria: string;
  tarifaKwh: number;
  inversores: Array<Omit<Inversor, "id">>;
}

export function criarUsina(dados: NovaUsina) {
  return api<Usina>("/api/usinas", { method: "POST", body: JSON.stringify(dados) });
}

export function buscarGeracao(usinaId: number, period: PeriodKey, de?: string, ate?: string) {
  return api<Geracao>(`/api/usinas/${usinaId}/geracao?${filtroPeriodo(period, de, ate)}`);
}

export function buscarIndicadores(usinaId: number, period: PeriodKey, de?: string, ate?: string) {
  return api<Indicadores>(`/api/usinas/${usinaId}/indicadores?${filtroPeriodo(period, de, ate)}`);
}

export async function listarFaturas(usinaId: number): Promise<Invoice[]> {
  const faturas = await api<FaturaApi[]>(`/api/usinas/${usinaId}/faturas`);
  return faturas.map(paraInvoice);
}

export interface NovaFatura {
  competencia: string; // "2026-11"
  consumoKwh: number;
  valor: number;
  vencimento: string; // "2026-12-10"
}

export async function criarFatura(usinaId: number, dados: NovaFatura): Promise<Invoice> {
  const f = await api<FaturaApi>(`/api/usinas/${usinaId}/faturas`, {
    method: "POST",
    body: JSON.stringify(dados),
  });
  return paraInvoice(f);
}

export async function pagarFatura(id: string): Promise<Invoice> {
  const f = await api<FaturaApi>(`/api/faturas/${id}/pagamento`, { method: "PATCH" });
  return paraInvoice(f);
}

/** "2026-08-10" vira "10/08/2026". */
export function dataBR(iso: string) {
  const [ano, mes, dia] = iso.split("-");
  return `${dia}/${mes}/${ano}`;
}

// Converte o formato da API (datas ISO) para o formato que as telas já usavam
function paraInvoice(f: FaturaApi): Invoice {
  const [ano, mes] = f.competencia.split("-");
  const invoice: Invoice = {
    id: String(f.id),
    mes: `${MESES[Number(mes) - 1]} ${ano}`,
    competencia: `${mes}/${ano}`,
    competenciaIso: f.competencia,
    consumoKwh: f.consumoKwh,
    valor: f.valor,
    vencimento: dataBR(f.vencimento),
    status: f.status,
    concessionaria: f.concessionaria,
  };
  if (f.pagaEm) invoice.pagaEm = dataBR(f.pagaEm);
  return invoice;
}

export interface Settings {
  nome: string;
  foto: string | null;
  tema: "claro" | "escuro";
  destaque: "roxo" | "azul" | "violeta";
  usina: string;
}

export const DEFAULT_SETTINGS: Settings = {
  nome: "",
  foto: null,
  tema: "claro",
  destaque: "roxo",
  usina: "",
};

const KEY = "conectasolar-settings";

export function loadSettings(): Settings {
  if (typeof window === "undefined") return DEFAULT_SETTINGS;
  try {
    const raw = window.localStorage.getItem(KEY);
    return raw ? { ...DEFAULT_SETTINGS, ...JSON.parse(raw) } : DEFAULT_SETTINGS;
  } catch {
    return DEFAULT_SETTINGS;
  }
}

export function saveSettings(s: Settings) {
  window.localStorage.setItem(KEY, JSON.stringify(s));
}

export function applyTheme(tema: Settings["tema"], destaque: Settings["destaque"]) {
  const root = document.documentElement;
  root.classList.toggle("dark", tema === "escuro");
  if (destaque === "roxo") root.removeAttribute("data-accent");
  else root.setAttribute("data-accent", destaque);
}

export function formatKwh(v: number) {
  return v.toLocaleString("pt-BR", { maximumFractionDigits: 1 });
}

export function formatBRL(v: number) {
  return v.toLocaleString("pt-BR", { style: "currency", currency: "BRL" });
}

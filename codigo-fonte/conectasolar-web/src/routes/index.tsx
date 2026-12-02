import { createFileRoute, Link } from "@tanstack/react-router";
import { useEffect, useMemo, useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { Zap, PiggyBank, Leaf, Gauge, TrendingUp, TrendingDown } from "lucide-react";
import { EnergyChart } from "@/components/EnergyChart";
import { KpiCard } from "@/components/KpiCard";
import { AppSidebar } from "@/components/AppSidebar";
import {
  buscarGeracao,
  buscarIndicadores,
  listarFaturas,
  formatKwh,
  formatBRL,
  type PeriodKey,
} from "@/lib/solar-data";
import { useUsinaAtual } from "@/lib/queries";

export const Route = createFileRoute("/")({
  head: () => ({
    meta: [
      { title: "Geração de Energia — Conecta Solar" },
      {
        name: "description",
        content:
          "Monitore a geração da sua usina solar por dia, semana, mês ou ano com gráficos limpos e comparativo de consumo.",
      },
      { property: "og:title", content: "Geração de Energia — Conecta Solar" },
      {
        property: "og:description",
        content: "Monitoramento de usinas solares com visualização limpa e fácil.",
      },
      { property: "og:type", content: "website" },
      { name: "twitter:card", content: "summary" },
    ],
  }),
  component: GenerationPage,
});

const PERIODS: { key: PeriodKey; label: string }[] = [
  { key: "dia", label: "Dia" },
  { key: "semana", label: "Semana" },
  { key: "mes", label: "Mês" },
  { key: "ano", label: "Ano" },
  { key: "periodo", label: "Período" },
];

const PERIOD_COPY: Record<PeriodKey, { titulo: string; unidade: string }> = {
  dia: { titulo: "Produção hoje", unidade: "kWh" },
  semana: { titulo: "Produção na semana", unidade: "kWh" },
  mes: { titulo: "Produção no mês", unidade: "kWh" },
  ano: { titulo: "Produção no ano", unidade: "kWh" },
  periodo: { titulo: "Produção no período", unidade: "kWh" },
};

function GenerationPage() {
  const [period, setPeriod] = useState<PeriodKey>("dia");
  const [de, setDe] = useState("2026-08-20");
  const [ate, setAte] = useState("2026-08-27");
  const [mostrarConsumo, setMostrarConsumo] = useState(false);

  const usinaQ = useUsinaAtual();
  const usina = usinaQ.data ?? null;
  const usinaId = usina?.id;

  const geracaoQ = useQuery({
    queryKey: ["geracao", usinaId, period, de, ate],
    queryFn: () => buscarGeracao(usinaId!, period, de, ate),
    enabled: !!usinaId,
  });
  const indicadoresQ = useQuery({
    queryKey: ["indicadores", usinaId, period, de, ate],
    queryFn: () => buscarIndicadores(usinaId!, period, de, ate),
    enabled: !!usinaId,
  });

  const data = useMemo(() => geracaoQ.data?.pontos ?? [], [geracaoQ.data]);
  const ind = indicadoresQ.data;
  const erro = usinaQ.error ?? geracaoQ.error ?? indicadoresQ.error;
  // Consumo de cada mês vem da fatura daquela competência (só faz sentido na visão Ano)
  const faturasQ = useQuery({
    queryKey: ["faturas", usinaId],
    queryFn: () => listarFaturas(usinaId!),
    enabled: !!usinaId && period === "ano" && mostrarConsumo,
  });
  const consumo = useMemo(() => {
    if (period !== "ano" || !mostrarConsumo || !faturasQ.data || !geracaoQ.data) return undefined;
    const ano = geracaoQ.data.inicio.slice(0, 4);
    return data.map((d, i) => ({
      label: d.label,
      kwh:
        faturasQ.data.find((f) => f.competencia === `${String(i + 1).padStart(2, "0")}/${ano}`)
          ?.consumoKwh ?? 0,
    }));
  }, [period, mostrarConsumo, faturasQ.data, geracaoQ.data, data]);

  // Rótulo do intervalo visualizado (calculado após a hidratação para evitar divergência SSR)
  const [hoje, setHoje] = useState<Date | null>(null);
  useEffect(() => setHoje(new Date()), []);

  const intervaloLabel = useMemo(() => {
    if (!hoje) return "Carregando período…";
    const fmt = (d: Date, o: Intl.DateTimeFormatOptions) => d.toLocaleDateString("pt-BR", o);
    if (period === "dia") {
      return fmt(hoje, { day: "2-digit", month: "long", year: "numeric" });
    }
    if (period === "semana") {
      const ini = new Date(hoje);
      ini.setDate(hoje.getDate() - 6);
      return `Semana de ${fmt(ini, { day: "2-digit", month: "short" })} a ${fmt(hoje, { day: "2-digit", month: "short", year: "numeric" })}`;
    }
    if (period === "mes") {
      const m = fmt(hoje, { month: "long", year: "numeric" });
      return m.charAt(0).toUpperCase() + m.slice(1);
    }
    if (period === "ano") return `Ano de ${hoje.getFullYear()}`;
    const p = (s: string) => {
      const [y, m, d] = s.split("-");
      return `${d}/${m}/${y}`;
    };
    return `De ${p(de)} até ${p(ate)}`;
  }, [period, de, ate, hoje]);

  const total = geracaoQ.data?.totalKwh ?? 0;
  const variacao = ind?.variacaoPercentual ?? null;
  const pr = ind?.performanceRatio ?? null;

  return (
    <div className="min-h-screen bg-background">
      <AppSidebar />
      <main className="px-5 pt-8 pb-28 lg:pb-12 lg:pl-72 lg:pr-10">
        <div className="mx-auto max-w-5xl">
          {/* Cabeçalho + filtro */}
          <header className="fade-up flex flex-col gap-5 sm:flex-row sm:items-end sm:justify-between">
            <div>
              <p className="text-xs font-medium tracking-widest text-muted-foreground uppercase">
                {usina
                  ? `${usina.nome} • ${formatKwh(usina.potenciaKwp)} kWp`
                  : usinaQ.isPending
                    ? "Carregando usina…"
                    : "Nenhuma usina cadastrada"}
              </p>
              <h1 className="mt-1 text-3xl font-bold tracking-tight">Geração de energia</h1>
            </div>
            <div
              className="flex w-fit rounded-xl border border-border bg-card p-1"
              role="tablist"
              aria-label="Selecionar período"
            >
              {PERIODS.map((p) => (
                <button
                  key={p.key}
                  role="tab"
                  aria-selected={period === p.key}
                  onClick={() => setPeriod(p.key)}
                  className={`rounded-lg px-3.5 py-1.5 text-xs font-semibold transition-all ${
                    period === p.key
                      ? "bg-primary text-primary-foreground shadow-sm"
                      : "text-muted-foreground hover:text-foreground"
                  }`}
                >
                  {p.label}
                </button>
              ))}
            </div>
          </header>

          {erro && (
            <div className="fade-up mt-5 flex flex-wrap items-center justify-between gap-3 rounded-xl border border-destructive/30 bg-destructive/10 p-4 text-sm text-destructive">
              <span>{erro.message}</span>
              <button
                onClick={() => {
                  usinaQ.refetch();
                  geracaoQ.refetch();
                  indicadoresQ.refetch();
                }}
                className="rounded-lg border border-destructive/30 px-3 py-1.5 text-xs font-semibold"
              >
                Tentar de novo
              </button>
            </div>
          )}
          {usinaQ.isSuccess && !usina && (
            <div className="fade-up mt-5 flex flex-wrap items-center justify-between gap-3 rounded-xl border border-border bg-card p-4 text-sm text-muted-foreground">
              <span>Nenhuma usina cadastrada nesta conta ainda.</span>
              <Link
                to="/nova-usina"
                className="rounded-lg bg-primary px-4 py-2 text-xs font-semibold text-primary-foreground transition-opacity hover:opacity-90"
              >
                Cadastrar minha usina
              </Link>
            </div>
          )}

          {/* Seletor de período personalizado */}
          {period === "periodo" && (
            <div className="fade-up mt-5 flex flex-wrap items-center gap-3 rounded-xl border border-border bg-card p-4 text-sm">
              <label className="flex items-center gap-2">
                <span className="text-xs font-medium text-muted-foreground">De</span>
                <input
                  type="date"
                  value={de}
                  onChange={(e) => setDe(e.target.value)}
                  className="rounded-lg border border-input bg-background px-3 py-1.5 text-sm focus:ring-2 focus:ring-ring focus:outline-none"
                />
              </label>
              <label className="flex items-center gap-2">
                <span className="text-xs font-medium text-muted-foreground">Até</span>
                <input
                  type="date"
                  value={ate}
                  onChange={(e) => setAte(e.target.value)}
                  className="rounded-lg border border-input bg-background px-3 py-1.5 text-sm focus:ring-2 focus:ring-ring focus:outline-none"
                />
              </label>
              <span className="text-xs text-muted-foreground">
                Exibindo curva horária média do intervalo selecionado.
              </span>
            </div>
          )}

          {/* Número herói + gráfico */}
          <section className="fade-up mt-6 grid grid-cols-1 gap-5 lg:grid-cols-3">
            <div className="rounded-2xl border border-border bg-card p-6 sm:p-8 lg:col-span-2">
              <div className="flex items-start justify-between">
                <div>
                  <span className="text-xs font-medium text-muted-foreground">
                    {PERIOD_COPY[period].titulo}
                  </span>
                  <div className="mt-1 flex items-baseline gap-2">
                    <span className="font-display text-5xl font-bold tracking-tight">
                      {formatKwh(total)}
                    </span>
                    <span className="text-lg text-muted-foreground">
                      {PERIOD_COPY[period].unidade}
                    </span>
                  </div>
                  <p className="mt-2 text-xs font-semibold text-primary">{intervaloLabel}</p>
                </div>
                {variacao !== null && (
                  <span
                    className={`inline-flex items-center gap-1 rounded-full px-2.5 py-1 text-xs font-semibold ${
                      variacao >= 0
                        ? "bg-success/10 text-success"
                        : "bg-destructive/10 text-destructive"
                    }`}
                  >
                    {variacao >= 0 ? (
                      <TrendingUp className="size-3.5" />
                    ) : (
                      <TrendingDown className="size-3.5" />
                    )}
                    {variacao >= 0 ? "+" : ""}
                    {variacao.toLocaleString("pt-BR")}% vs anterior
                  </span>
                )}
              </div>

              <div className="mt-6">
                <EnergyChart data={data} compareData={consumo} />
              </div>

              {period === "ano" ? (
                <label className="mt-5 flex w-fit cursor-pointer items-center gap-2 text-sm text-muted-foreground">
                  <input
                    type="checkbox"
                    checked={mostrarConsumo}
                    onChange={(e) => setMostrarConsumo(e.target.checked)}
                    className="size-4 accent-[var(--color-primary)]"
                  />
                  Comparar com o consumo das faturas
                </label>
              ) : (
                <p className="mt-5 text-xs text-muted-foreground">
                  A comparação com o consumo das faturas fica na visão Ano, mês a mês.
                </p>
              )}
            </div>

            {/* KPIs */}
            <div className="flex flex-col gap-4">
              <KpiCard
                label="Potência instantânea"
                value={ind ? `${formatKwh(ind.potenciaInstantaneaKw)} kW` : "—"}
                hint={
                  ind && ind.potenciaInstantaneaKw > 0
                    ? "Última leitura dos inversores"
                    : "Sem geração no momento"
                }
                icon={Zap}
              />
              <KpiCard
                label="Economia no período"
                value={ind ? formatBRL(ind.economiaReais) : "—"}
                hint={
                  usina ? `Tarifa ${formatBRL(usina.tarifaKwh)}/kWh` : "Tarifa da concessionária"
                }
                icon={PiggyBank}
                dark
              />
              <KpiCard
                label="CO₂ evitado"
                value={ind ? `${formatKwh(ind.co2EvitadoKg)} kg` : "—"}
                hint="Emissão que a rede deixou de ter"
                icon={Leaf}
              />
              <KpiCard
                label="Performance ratio"
                value={pr !== null ? `${pr.toLocaleString("pt-BR")}%` : "—"}
                hint={
                  pr === null
                    ? "Sem leituras no período"
                    : pr >= 75
                      ? "Sistema operando bem"
                      : "Abaixo do esperado"
                }
                icon={Gauge}
              />
            </div>
          </section>
        </div>
      </main>
    </div>
  );
}

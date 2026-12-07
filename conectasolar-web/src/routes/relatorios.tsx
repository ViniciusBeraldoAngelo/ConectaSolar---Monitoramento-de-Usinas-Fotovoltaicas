import { createFileRoute } from "@tanstack/react-router";
import { useMemo, useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { FileBarChart, FileDown, Sun, Plug, Scale } from "lucide-react";
import { AppSidebar } from "@/components/AppSidebar";
import { EnergyChart } from "@/components/EnergyChart";
import {
  buscarGeracao,
  buscarIndicadores,
  listarFaturas,
  formatKwh,
  formatBRL,
} from "@/lib/solar-data";
import { useUsinaAtual } from "@/lib/queries";

export const Route = createFileRoute("/relatorios")({
  head: () => ({
    meta: [
      { title: "Relatórios — Conecta Solar" },
      {
        name: "description",
        content: "Gere relatórios de geração solar e de consumo a partir das faturas de energia.",
      },
      { property: "og:title", content: "Relatórios — Conecta Solar" },
      {
        property: "og:description",
        content: "Relatórios de geração e consumo da sua usina solar.",
      },
      { property: "og:type", content: "website" },
      { name: "twitter:card", content: "summary" },
    ],
  }),
  component: ReportsPage,
});

type Tipo = "geracao" | "consumo" | "comparativo";

const TIPOS: { key: Tipo; label: string; desc: string; icon: typeof Sun }[] = [
  {
    key: "geracao",
    label: "Geração",
    desc: "Produção da usina no período",
    icon: Sun,
  },
  {
    key: "consumo",
    label: "Consumo",
    desc: "Dados das faturas da concessionária",
    icon: Plug,
  },
  {
    key: "comparativo",
    label: "Comparativo",
    desc: "Geração vs consumo lado a lado",
    icon: Scale,
  },
];

function ReportsPage() {
  const [tipo, setTipo] = useState<Tipo>("comparativo");
  const [gerado, setGerado] = useState(false);

  // O relatório cobre o ano atual, mês a mês, até hoje
  const usinaQ = useUsinaAtual();
  const usina = usinaQ.data ?? null;
  const usinaId = usina?.id;
  const geracaoQ = useQuery({
    queryKey: ["geracao", usinaId, "ano"],
    queryFn: () => buscarGeracao(usinaId!, "ano"),
    enabled: !!usinaId,
  });
  // Economia vem pronta da API (produção exata x tarifa), igual ao painel de geração
  const indicadoresQ = useQuery({
    queryKey: ["indicadores", usinaId, "ano", undefined, undefined],
    queryFn: () => buscarIndicadores(usinaId!, "ano"),
    enabled: !!usinaId,
  });
  const faturasQ = useQuery({
    queryKey: ["faturas", usinaId],
    queryFn: () => listarFaturas(usinaId!),
    enabled: !!usinaId,
  });
  const erro = usinaQ.error ?? geracaoQ.error ?? faturasQ.error;

  const ano = geracaoQ.data ? Number(geracaoQ.data.inicio.slice(0, 4)) : new Date().getFullYear();
  const geracao = useMemo(() => geracaoQ.data?.pontos ?? [], [geracaoQ.data]);
  const invoices = useMemo(() => faturasQ.data ?? [], [faturasQ.data]);

  // Consumo de cada mês vem da fatura daquela competência (0 se ainda não houver fatura)
  const consumo = geracao.map((d, i) => {
    const competencia = `${String(i + 1).padStart(2, "0")}/${ano}`;
    return {
      label: d.label,
      kwh: invoices.find((f) => f.competencia === competencia)?.consumoKwh ?? 0,
    };
  });

  const totalGeracao = geracaoQ.data?.totalKwh ?? 0;
  const totalConsumo = consumo.reduce((s, d) => s + d.kwh, 0);
  const economia = indicadoresQ.data?.economiaReais ?? totalGeracao * (usina?.tarifaKwh ?? 0);

  const dadosGrafico = tipo === "consumo" ? consumo : geracao;
  const dadosComparativo = tipo === "comparativo" ? consumo : undefined;

  return (
    <div className="min-h-screen bg-background">
      <AppSidebar />
      <main className="px-5 pt-8 pb-28 lg:pb-12 lg:pl-72 lg:pr-10">
        <div className="mx-auto max-w-5xl">
          <header className="no-print fade-up">
            <h1 className="text-3xl font-bold tracking-tight">Relatórios</h1>
            <p className="mt-1 text-sm text-muted-foreground">
              Gere análises de geração e consumo em segundos.
            </p>
          </header>

          {/* Configuração do relatório */}
          <section className="no-print fade-up mt-6 rounded-2xl border border-border bg-card p-6">
            <h2 className="text-sm font-semibold">Tipo de relatório</h2>
            <div className="mt-3 grid grid-cols-1 gap-3 sm:grid-cols-3">
              {TIPOS.map((t) => (
                <button
                  key={t.key}
                  onClick={() => setTipo(t.key)}
                  aria-pressed={tipo === t.key}
                  className={`flex items-start gap-3 rounded-xl border p-4 text-left transition-all ${
                    tipo === t.key
                      ? "border-primary bg-primary-soft"
                      : "border-border hover:border-primary/40"
                  }`}
                >
                  <t.icon
                    className={`mt-0.5 size-5 ${tipo === t.key ? "text-primary" : "text-muted-foreground"}`}
                  />
                  <span>
                    <span className="block text-sm font-semibold">{t.label}</span>
                    <span className="mt-0.5 block text-xs text-muted-foreground">{t.desc}</span>
                  </span>
                </button>
              ))}
            </div>

            <div className="mt-5 flex flex-wrap items-end gap-3">
              <p className="flex flex-col gap-1 text-xs font-medium text-muted-foreground">
                Período
                <span className="rounded-lg border border-input bg-background px-3 py-2 text-sm text-foreground">
                  Ano de {ano}, mês a mês
                </span>
              </p>
              <button
                onClick={() => setGerado(true)}
                className="flex items-center gap-2 rounded-xl bg-primary px-5 py-2.5 text-sm font-semibold text-primary-foreground transition-opacity hover:opacity-90"
              >
                <FileBarChart className="size-4" />
                Gerar relatório
              </button>
            </div>
          </section>

          {erro && (
            <p className="fade-up mt-6 rounded-2xl border border-destructive/30 bg-destructive/10 p-4 text-sm text-destructive">
              {erro.message}
            </p>
          )}

          {/* Pré-visualização */}
          {gerado && (
            <section className="fade-up mt-6 rounded-2xl border border-border bg-card p-6 sm:p-8">
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div>
                  <h2 className="font-display text-xl font-bold">
                    Relatório {TIPOS.find((t) => t.key === tipo)?.label}
                  </h2>
                  <p className="text-xs text-muted-foreground">
                    Período: ano de {ano}
                    {usina ? ` • ${usina.nome}` : ""}
                  </p>
                </div>
                <button
                  onClick={() => window.print()}
                  title="Abre a impressão: escolha 'Salvar como PDF' como destino"
                  className="no-print flex items-center gap-2 rounded-xl border border-border px-4 py-2 text-sm font-semibold transition-colors hover:bg-muted"
                >
                  <FileDown className="size-4" />
                  Salvar em PDF
                </button>
              </div>

              <div className="mt-6 grid grid-cols-1 gap-4 sm:grid-cols-3">
                <div className="rounded-xl bg-muted p-4">
                  <p className="text-xs text-muted-foreground">Geração total</p>
                  <p className="mt-1 font-display text-xl font-bold">
                    {formatKwh(totalGeracao)} kWh
                  </p>
                </div>
                <div className="rounded-xl bg-muted p-4">
                  <p className="text-xs text-muted-foreground">Consumo total</p>
                  <p className="mt-1 font-display text-xl font-bold">
                    {formatKwh(totalConsumo)} kWh
                  </p>
                </div>
                <div className="rounded-xl bg-primary-soft p-4">
                  <p className="text-xs text-primary">Economia estimada</p>
                  <p className="mt-1 font-display text-xl font-bold text-primary">
                    {formatBRL(economia)}
                  </p>
                </div>
              </div>

              <div className="mt-6">
                <EnergyChart data={dadosGrafico} compareData={dadosComparativo} />
              </div>
            </section>
          )}
        </div>
      </main>
    </div>
  );
}

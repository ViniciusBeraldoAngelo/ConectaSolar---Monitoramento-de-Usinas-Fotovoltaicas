import { createFileRoute } from "@tanstack/react-router";
import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { FileText, Download, X, Search, Plus, Check } from "lucide-react";
import { AppSidebar } from "@/components/AppSidebar";
import {
  listarFaturas,
  criarFatura,
  pagarFatura,
  buscarGeracao,
  formatBRL,
  formatKwh,
  type Invoice,
} from "@/lib/solar-data";
import { montarPdf } from "@/lib/company";
import { useUsinaAtual } from "@/lib/queries";

export const Route = createFileRoute("/faturas")({
  head: () => ({
    meta: [
      { title: "Faturas de Energia — Conecta Solar" },
      {
        name: "description",
        content:
          "Visualize e baixe as faturas de energia da concessionária diretamente no aplicativo.",
      },
      { property: "og:title", content: "Faturas de Energia — Conecta Solar" },
      {
        property: "og:description",
        content: "Suas faturas da concessionária em um só lugar.",
      },
      { property: "og:type", content: "website" },
      { name: "twitter:card", content: "summary" },
    ],
  }),
  component: InvoicesPage,
});

const STATUS_STYLE: Record<Invoice["status"], string> = {
  paga: "bg-success/10 text-success",
  pendente: "bg-primary-soft text-primary",
  vencida: "bg-destructive/10 text-destructive",
};

const STATUS_LABEL: Record<Invoice["status"], string> = {
  paga: "Paga",
  pendente: "Pendente",
  vencida: "Vencida",
};

function InvoicesPage() {
  const usinaQ = useUsinaAtual();
  const usinaId = usinaQ.data?.id;
  const faturasQ = useQuery({
    queryKey: ["faturas", usinaId],
    queryFn: () => listarFaturas(usinaId!),
    enabled: !!usinaId,
  });
  const invoices = faturasQ.data ?? [];
  const erro = usinaQ.error ?? faturasQ.error;
  const carregando = usinaQ.isPending || (!!usinaId && faturasQ.isPending);
  const [busca, setBusca] = useState("");
  const [filtro, setFiltro] = useState<"todas" | Invoice["status"]>("todas");
  const [aberta, setAberta] = useState<Invoice | null>(null);

  const queryClient = useQueryClient();
  const [novaAberta, setNovaAberta] = useState(false);

  // Geração da usina no mês da fatura aberta
  const geracaoMesQ = useQuery({
    queryKey: ["geracao-mes", usinaId, aberta?.competenciaIso],
    queryFn: () => {
      const [ano, mes] = aberta!.competenciaIso.split("-").map(Number) as [number, number];
      const ultimoDia = new Date(ano, mes, 0).getDate();
      const mm = String(mes).padStart(2, "0");
      return buscarGeracao(usinaId!, "periodo", `${ano}-${mm}-01`, `${ano}-${mm}-${ultimoDia}`);
    },
    enabled: !!usinaId && !!aberta,
  });

  const pagar = useMutation({
    mutationFn: (id: string) => pagarFatura(id),
    onSuccess: (atualizada: Invoice) => {
      setAberta(atualizada);
      queryClient.invalidateQueries({ queryKey: ["faturas", usinaId] });
    },
  });

  const baixarDemonstrativo = (f: Invoice) => {
    const linhas = [
      "ConectaSolar",
      "",
      `DEMONSTRATIVO DA FATURA - ${f.mes.toUpperCase()}`,
      `Concessionaria: ${f.concessionaria}`,
      `Competencia: ${f.competencia}`,
      `Consumo: ${f.consumoKwh} kWh`,
      ...(geracaoMesQ.data
        ? [`Geracao da usina no mes: ${formatKwh(geracaoMesQ.data.totalKwh)} kWh`]
        : []),
      `Valor: ${formatBRL(f.valor)}`,
      `Vencimento: ${f.vencimento}`,
      `Situacao: ${STATUS_LABEL[f.status]}${f.pagaEm ? ` em ${f.pagaEm}` : ""}`,
      "",
      "Documento gerado pelo ConectaSolar a partir dos dados cadastrados.",
      "Nao substitui a fatura oficial da concessionaria.",
    ];
    const url = URL.createObjectURL(montarPdf({ paginas: linhas }));
    const a = document.createElement("a");
    a.href = url;
    a.download = `demonstrativo-${f.competenciaIso}.pdf`;
    a.click();
    setTimeout(() => URL.revokeObjectURL(url), 60000);
  };

  const filtradas = invoices.filter(
    (f) =>
      (filtro === "todas" || f.status === filtro) &&
      f.mes.toLowerCase().includes(busca.toLowerCase()),
  );

  return (
    <div className="min-h-screen bg-background">
      <AppSidebar />
      <main className="px-5 pt-8 pb-28 lg:pb-12 lg:pl-72 lg:pr-10">
        <div className="mx-auto max-w-5xl">
          <header className="fade-up flex flex-wrap items-end justify-between gap-4">
            <div>
              <h1 className="text-3xl font-bold tracking-tight">Faturas</h1>
              <p className="mt-1 text-sm text-muted-foreground">
                Faturas da sua concessionária, sempre à mão.
              </p>
            </div>
            <button
              onClick={() => setNovaAberta(true)}
              disabled={!usinaId}
              className="flex items-center gap-2 rounded-xl bg-primary px-4 py-2.5 text-sm font-semibold text-primary-foreground transition-opacity hover:opacity-90 disabled:opacity-60"
            >
              <Plus className="size-4" />
              Nova fatura
            </button>
          </header>

          {/* Filtros */}
          <div className="fade-up mt-6 flex flex-wrap items-center gap-3">
            <div className="relative">
              <Search className="absolute top-1/2 left-3 size-4 -translate-y-1/2 text-muted-foreground" />
              <input
                value={busca}
                onChange={(e) => setBusca(e.target.value)}
                placeholder="Buscar por mês…"
                className="rounded-xl border border-input bg-card py-2 pr-3 pl-9 text-sm focus:ring-2 focus:ring-ring focus:outline-none"
              />
            </div>
            <div className="flex rounded-xl border border-border bg-card p-1">
              {(["todas", "paga", "pendente"] as const).map((f) => (
                <button
                  key={f}
                  onClick={() => setFiltro(f)}
                  className={`rounded-lg px-3 py-1.5 text-xs font-semibold capitalize transition-all ${
                    filtro === f
                      ? "bg-primary text-primary-foreground"
                      : "text-muted-foreground hover:text-foreground"
                  }`}
                >
                  {f === "todas" ? "Todas" : f === "paga" ? "Pagas" : "Pendentes"}
                </button>
              ))}
            </div>
          </div>

          {/* Lista */}
          <div className="mt-6 space-y-3">
            {filtradas.map((f, i) => (
              <button
                key={f.id}
                onClick={() => setAberta(f)}
                className="fade-up flex w-full items-center gap-4 rounded-2xl border border-border bg-card p-4 text-left transition-colors hover:border-primary/40"
                style={{ animationDelay: `${i * 40}ms` }}
              >
                <div className="grid size-11 shrink-0 place-items-center rounded-xl bg-primary-soft text-primary">
                  <FileText className="size-5" />
                </div>
                <div className="min-w-0 flex-1">
                  <p className="font-semibold">{f.mes}</p>
                  <p className="text-xs text-muted-foreground">
                    {f.concessionaria} • Consumo {f.consumoKwh} kWh
                  </p>
                </div>
                <div className="text-right">
                  <p className="font-display font-bold">{formatBRL(f.valor)}</p>
                  <span
                    className={`mt-1 inline-block rounded-full px-2 py-0.5 text-[10px] font-semibold ${STATUS_STYLE[f.status]}`}
                  >
                    {STATUS_LABEL[f.status]}
                  </span>
                </div>
              </button>
            ))}
            {erro && (
              <p className="rounded-2xl border border-destructive/30 bg-destructive/10 p-4 text-sm text-destructive">
                {erro.message}
              </p>
            )}
            {carregando && !erro && (
              <p className="p-10 text-center text-sm text-muted-foreground">Carregando faturas…</p>
            )}
            {!carregando && !erro && filtradas.length === 0 && (
              <p className="rounded-2xl border border-dashed border-border p-10 text-center text-sm text-muted-foreground">
                Nenhuma fatura encontrada para esse filtro.
              </p>
            )}
          </div>
        </div>
      </main>

      {/* Modal da fatura */}
      {aberta && (
        <div
          className="fixed inset-0 z-50 grid place-items-center bg-foreground/40 p-4 backdrop-blur-sm"
          onClick={() => setAberta(null)}
          role="dialog"
          aria-modal="true"
          aria-label={`Fatura de ${aberta.mes}`}
        >
          <div
            className="fade-up w-full max-w-md rounded-2xl border border-border bg-card p-6 shadow-xl"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-start justify-between">
              <div>
                <h2 className="font-display text-xl font-bold">Fatura {aberta.mes}</h2>
                <p className="text-xs text-muted-foreground">
                  {aberta.concessionaria} • Competência {aberta.competencia}
                </p>
              </div>
              <button
                onClick={() => setAberta(null)}
                className="rounded-lg p-1.5 text-muted-foreground hover:bg-muted"
                aria-label="Fechar"
              >
                <X className="size-4" />
              </button>
            </div>

            <dl className="mt-5 space-y-3 rounded-xl bg-muted p-4 text-sm">
              <div className="flex justify-between">
                <dt className="text-muted-foreground">Consumo</dt>
                <dd className="font-semibold">{aberta.consumoKwh} kWh</dd>
              </div>
              <div className="flex justify-between">
                <dt className="text-muted-foreground">Geração da usina no mês</dt>
                <dd className="font-semibold text-success">
                  {geracaoMesQ.data ? `${formatKwh(geracaoMesQ.data.totalKwh)} kWh` : "…"}
                </dd>
              </div>
              <div className="flex justify-between">
                <dt className="text-muted-foreground">Vencimento</dt>
                <dd className="font-semibold">{aberta.vencimento}</dd>
              </div>
              <div className="flex justify-between">
                <dt className="text-muted-foreground">Situação</dt>
                <dd className="font-semibold">
                  {STATUS_LABEL[aberta.status]}
                  {aberta.pagaEm ? ` em ${aberta.pagaEm}` : ""}
                </dd>
              </div>
              <div className="flex justify-between border-t border-border pt-3">
                <dt className="font-medium">Total</dt>
                <dd className="font-display text-lg font-bold">{formatBRL(aberta.valor)}</dd>
              </div>
            </dl>

            {pagar.error && (
              <p className="mt-4 rounded-xl bg-destructive/10 p-3 text-xs text-destructive">
                {pagar.error.message}
              </p>
            )}
            <div className="mt-5 grid gap-2 sm:grid-cols-2">
              {aberta.status !== "paga" && (
                <button
                  onClick={() => pagar.mutate(aberta.id)}
                  disabled={pagar.isPending}
                  className="flex items-center justify-center gap-2 rounded-xl border border-border py-2.5 text-sm font-semibold transition-colors hover:bg-muted disabled:opacity-60"
                >
                  <Check className="size-4" />
                  {pagar.isPending ? "Registrando..." : "Marcar como paga"}
                </button>
              )}
              <button
                onClick={() => baixarDemonstrativo(aberta)}
                className={`flex items-center justify-center gap-2 rounded-xl bg-primary py-2.5 text-sm font-semibold text-primary-foreground transition-opacity hover:opacity-90 ${
                  aberta.status === "paga" ? "sm:col-span-2" : ""
                }`}
              >
                <Download className="size-4" />
                Baixar demonstrativo
              </button>
            </div>
          </div>
        </div>
      )}

      {novaAberta && usinaId && (
        <NovaFaturaModal
          usinaId={usinaId}
          onFechar={() => setNovaAberta(false)}
          onCriada={() => {
            setNovaAberta(false);
            queryClient.invalidateQueries({ queryKey: ["faturas", usinaId] });
          }}
        />
      )}
    </div>
  );
}

function NovaFaturaModal({
  usinaId,
  onFechar,
  onCriada,
}: {
  usinaId: number;
  onFechar: () => void;
  onCriada: () => void;
}) {
  const [competencia, setCompetencia] = useState("");
  const [consumo, setConsumo] = useState("");
  const [valor, setValor] = useState("");
  const [vencimento, setVencimento] = useState("");
  const [erro, setErro] = useState<string | null>(null);

  const criar = useMutation({
    mutationFn: () =>
      criarFatura(usinaId, {
        competencia,
        consumoKwh: Number(consumo.replace(",", ".")),
        valor: Number(valor.replace(",", ".")),
        vencimento,
      }),
    onSuccess: onCriada,
    onError: (e: Error) => setErro(e.message),
  });

  const enviar = (e: React.FormEvent) => {
    e.preventDefault();
    if (!competencia || !consumo || !valor || !vencimento) {
      setErro("Preencha todos os campos.");
      return;
    }
    setErro(null);
    criar.mutate();
  };

  const campo =
    "w-full rounded-lg border border-input bg-background px-3 py-2 text-sm focus:ring-2 focus:ring-ring focus:outline-none";

  return (
    <div
      className="fixed inset-0 z-50 grid place-items-center bg-foreground/40 p-4 backdrop-blur-sm"
      onClick={onFechar}
      role="dialog"
      aria-modal="true"
      aria-label="Nova fatura"
    >
      <form
        onSubmit={enviar}
        onClick={(e) => e.stopPropagation()}
        className="fade-up w-full max-w-md rounded-2xl border border-border bg-card p-6 shadow-xl"
      >
        <div className="flex items-start justify-between">
          <h2 className="font-display text-xl font-bold">Nova fatura</h2>
          <button
            type="button"
            onClick={onFechar}
            className="rounded-lg p-1.5 text-muted-foreground hover:bg-muted"
            aria-label="Fechar"
          >
            <X className="size-4" />
          </button>
        </div>
        <div className="mt-5 grid gap-4 sm:grid-cols-2">
          <label className="flex flex-col gap-1 text-xs font-medium text-muted-foreground">
            Mês de referência
            <input
              type="month"
              value={competencia}
              onChange={(e) => setCompetencia(e.target.value)}
              className={campo}
            />
          </label>
          <label className="flex flex-col gap-1 text-xs font-medium text-muted-foreground">
            Vencimento
            <input
              type="date"
              value={vencimento}
              onChange={(e) => setVencimento(e.target.value)}
              className={campo}
            />
          </label>
          <label className="flex flex-col gap-1 text-xs font-medium text-muted-foreground">
            Consumo (kWh)
            <input
              inputMode="decimal"
              value={consumo}
              onChange={(e) => setConsumo(e.target.value)}
              placeholder="410"
              className={campo}
            />
          </label>
          <label className="flex flex-col gap-1 text-xs font-medium text-muted-foreground">
            Valor (R$)
            <input
              inputMode="decimal"
              value={valor}
              onChange={(e) => setValor(e.target.value)}
              placeholder="95,40"
              className={campo}
            />
          </label>
        </div>
        {erro && (
          <p className="mt-4 rounded-xl bg-destructive/10 p-3 text-xs text-destructive">{erro}</p>
        )}
        <button
          type="submit"
          disabled={criar.isPending}
          className="mt-5 w-full rounded-xl bg-primary py-2.5 text-sm font-semibold text-primary-foreground transition-opacity hover:opacity-90 disabled:opacity-60"
        >
          {criar.isPending ? "Salvando..." : "Salvar fatura"}
        </button>
      </form>
    </div>
  );
}

import { createFileRoute, useNavigate } from "@tanstack/react-router";
import { useState } from "react";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { Plus, Trash2 } from "lucide-react";
import { AppSidebar } from "@/components/AppSidebar";
import { criarUsina } from "@/lib/solar-data";

export const Route = createFileRoute("/nova-usina")({
  head: () => ({ meta: [{ title: "Cadastrar usina — Conecta Solar" }] }),
  component: NovaUsinaPage,
});

interface LinhaInversor {
  codigo: string;
  modelo: string;
  potenciaNominalKw: string;
  potenciaModulosKwp: string;
}

const INVERSOR_VAZIO: LinhaInversor = {
  codigo: "",
  modelo: "",
  potenciaNominalKw: "",
  potenciaModulosKwp: "",
};

const numero = (texto: string) => Number(texto.replace(",", "."));

function NovaUsinaPage() {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [nome, setNome] = useState("");
  const [cidade, setCidade] = useState("");
  const [concessionaria, setConcessionaria] = useState("");
  const [tarifa, setTarifa] = useState("");
  const [inversores, setInversores] = useState<LinhaInversor[]>([
    { ...INVERSOR_VAZIO, codigo: "INV-01" },
  ]);
  const [erro, setErro] = useState<string | null>(null);

  const salvar = useMutation({
    mutationFn: () =>
      criarUsina({
        nome: nome.trim(),
        cidade: cidade.trim(),
        concessionaria: concessionaria.trim(),
        tarifaKwh: numero(tarifa),
        inversores: inversores.map((i) => ({
          codigo: i.codigo.trim(),
          modelo: i.modelo.trim(),
          potenciaNominalKw: numero(i.potenciaNominalKw),
          potenciaModulosKwp: numero(i.potenciaModulosKwp),
        })),
      }),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ["usinas"] });
      navigate({ to: "/" });
    },
    onError: (e: Error) => setErro(e.message),
  });

  const alterarInversor = (indice: number, campo: keyof LinhaInversor, valor: string) =>
    setInversores((atual) => atual.map((i, n) => (n === indice ? { ...i, [campo]: valor } : i)));

  const adicionarInversor = () =>
    setInversores((atual) => [
      ...atual,
      { ...INVERSOR_VAZIO, codigo: `INV-${String(atual.length + 1).padStart(2, "0")}` },
    ]);

  const removerInversor = (indice: number) =>
    setInversores((atual) => atual.filter((_, n) => n !== indice));

  const enviar = (e: React.FormEvent) => {
    e.preventDefault();
    const incompleto =
      !nome.trim() ||
      !cidade.trim() ||
      !concessionaria.trim() ||
      !(numero(tarifa) > 0) ||
      inversores.some(
        (i) =>
          !i.codigo.trim() ||
          !i.modelo.trim() ||
          !(numero(i.potenciaNominalKw) > 0) ||
          !(numero(i.potenciaModulosKwp) > 0),
      );
    if (incompleto) {
      setErro("Preencha todos os campos com valores válidos.");
      return;
    }
    setErro(null);
    salvar.mutate();
  };

  const campo =
    "w-full rounded-lg border border-input bg-background px-3 py-2 text-sm focus:ring-2 focus:ring-ring focus:outline-none";
  const rotulo = "flex flex-col gap-1 text-xs font-medium text-muted-foreground";

  return (
    <div className="min-h-screen bg-background">
      <AppSidebar />
      <main className="px-5 pt-8 pb-28 lg:pb-12 lg:pl-72 lg:pr-10">
        <div className="mx-auto max-w-3xl">
          <header className="fade-up">
            <h1 className="text-3xl font-bold tracking-tight">Cadastrar usina</h1>
            <p className="mt-1 text-sm text-muted-foreground">
              Informe os dados da usina e dos inversores. O histórico de geração é criado na hora.
            </p>
          </header>

          <form onSubmit={enviar} className="fade-up mt-6 space-y-6">
            <section className="rounded-2xl border border-border bg-card p-6">
              <h2 className="text-sm font-semibold">Usina</h2>
              <div className="mt-4 grid gap-4 sm:grid-cols-2">
                <label className={rotulo}>
                  Nome
                  <input
                    value={nome}
                    onChange={(e) => setNome(e.target.value)}
                    placeholder="Usina Residencial"
                    className={campo}
                  />
                </label>
                <label className={rotulo}>
                  Cidade
                  <input
                    value={cidade}
                    onChange={(e) => setCidade(e.target.value)}
                    placeholder="Goiânia - GO"
                    className={campo}
                  />
                </label>
                <label className={rotulo}>
                  Concessionária
                  <input
                    value={concessionaria}
                    onChange={(e) => setConcessionaria(e.target.value)}
                    placeholder="Equatorial Goiás"
                    className={campo}
                  />
                </label>
                <label className={rotulo}>
                  Tarifa média (R$/kWh)
                  <input
                    inputMode="decimal"
                    value={tarifa}
                    onChange={(e) => setTarifa(e.target.value)}
                    placeholder="0,92"
                    className={campo}
                  />
                </label>
              </div>
            </section>

            <section className="rounded-2xl border border-border bg-card p-6">
              <div className="flex items-center justify-between">
                <h2 className="text-sm font-semibold">Inversores</h2>
                <button
                  type="button"
                  onClick={adicionarInversor}
                  className="flex items-center gap-1.5 rounded-lg border border-border px-3 py-1.5 text-xs font-semibold transition-colors hover:bg-muted"
                >
                  <Plus className="size-3.5" />
                  Adicionar inversor
                </button>
              </div>
              <div className="mt-4 space-y-4">
                {inversores.map((inv, i) => (
                  <div
                    key={i}
                    className="grid gap-3 rounded-xl bg-muted p-4 sm:grid-cols-[1fr_1.4fr_1fr_1fr_auto] sm:items-end"
                  >
                    <label className={rotulo}>
                      Código
                      <input
                        value={inv.codigo}
                        onChange={(e) => alterarInversor(i, "codigo", e.target.value)}
                        className={campo}
                      />
                    </label>
                    <label className={rotulo}>
                      Modelo
                      <input
                        value={inv.modelo}
                        onChange={(e) => alterarInversor(i, "modelo", e.target.value)}
                        placeholder="Monofásico 5 kW"
                        className={campo}
                      />
                    </label>
                    <label className={rotulo}>
                      Potência (kW)
                      <input
                        inputMode="decimal"
                        value={inv.potenciaNominalKw}
                        onChange={(e) => alterarInversor(i, "potenciaNominalKw", e.target.value)}
                        placeholder="5"
                        className={campo}
                      />
                    </label>
                    <label className={rotulo}>
                      Módulos (kWp)
                      <input
                        inputMode="decimal"
                        value={inv.potenciaModulosKwp}
                        onChange={(e) => alterarInversor(i, "potenciaModulosKwp", e.target.value)}
                        placeholder="5,4"
                        className={campo}
                      />
                    </label>
                    <button
                      type="button"
                      onClick={() => removerInversor(i)}
                      disabled={inversores.length === 1}
                      aria-label={`Remover ${inv.codigo || "inversor"}`}
                      className="grid size-9 place-items-center rounded-lg text-muted-foreground transition-colors hover:bg-background disabled:opacity-40"
                    >
                      <Trash2 className="size-4" />
                    </button>
                  </div>
                ))}
              </div>
              <p className="mt-3 text-xs text-muted-foreground">
                Potência é a saída máxima do inversor. Módulos é a soma da potência de pico dos
                painéis ligados a ele.
              </p>
            </section>

            {erro && (
              <p role="alert" className="rounded-xl bg-destructive/10 p-3 text-sm text-destructive">
                {erro}
              </p>
            )}

            <button
              type="submit"
              disabled={salvar.isPending}
              className="w-full rounded-xl bg-primary py-3 text-sm font-semibold text-primary-foreground transition-opacity hover:opacity-90 disabled:opacity-60"
            >
              {salvar.isPending ? "Cadastrando e gerando o histórico..." : "Cadastrar usina"}
            </button>
          </form>
        </div>
      </main>
    </div>
  );
}

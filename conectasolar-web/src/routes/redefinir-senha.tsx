import { createFileRoute, Link } from "@tanstack/react-router";
import { useState } from "react";
import { Lock, Sun } from "lucide-react";
import { redefinirSenha } from "@/lib/auth";

export const Route = createFileRoute("/redefinir-senha")({
  validateSearch: (search: Record<string, unknown>) => ({
    token: typeof search["token"] === "string" ? search["token"] : "",
  }),
  head: () => ({ meta: [{ title: "Redefinir senha — Conecta Solar" }] }),
  component: RedefinirSenhaPage,
});

function RedefinirSenhaPage() {
  const { token } = Route.useSearch();
  const [senha, setSenha] = useState("");
  const [confirmacao, setConfirmacao] = useState("");
  const [erro, setErro] = useState<string | null>(null);
  const [carregando, setCarregando] = useState(false);
  const [pronto, setPronto] = useState(false);

  const enviar = async (e: React.FormEvent) => {
    e.preventDefault();
    if (senha.length < 8) {
      setErro("A senha precisa ter pelo menos 8 caracteres.");
      return;
    }
    if (senha !== confirmacao) {
      setErro("As senhas não conferem.");
      return;
    }
    setErro(null);
    setCarregando(true);
    try {
      await redefinirSenha(token, senha);
      setPronto(true);
    } catch (err) {
      setErro(err instanceof Error ? err.message : "Não foi possível redefinir a senha.");
    }
    setCarregando(false);
  };

  const campo =
    "mt-1.5 flex items-center gap-2 rounded-xl border border-input bg-card px-3 focus-within:ring-2 focus-within:ring-ring";

  return (
    <div className="grid min-h-screen place-items-center bg-background px-5">
      <div className="w-full max-w-sm">
        <div className="flex items-center gap-3">
          <div className="grid size-11 place-items-center rounded-2xl bg-primary text-primary-foreground">
            <Sun className="size-5" />
          </div>
          <span className="font-display text-xl font-bold tracking-tight">Conecta Solar</span>
        </div>

        <h1 className="mt-8 font-display text-3xl font-bold tracking-tight">Criar nova senha</h1>

        {!token ? (
          <p role="alert" className="mt-6 text-sm text-destructive">
            Este endereço não tem um link de redefinição válido. Peça um novo na tela de login.
          </p>
        ) : pronto ? (
          <p
            role="status"
            className="mt-6 rounded-xl bg-success/10 p-3 text-sm font-medium text-success"
          >
            Senha alterada. Você já pode entrar com a senha nova.
          </p>
        ) : (
          <form onSubmit={enviar} className="mt-6 space-y-4">
            <label className="block">
              <span className="text-xs font-semibold text-muted-foreground">Nova senha</span>
              <div className={campo}>
                <Lock className="size-4 shrink-0 text-muted-foreground" />
                <input
                  type="password"
                  autoComplete="new-password"
                  value={senha}
                  onChange={(e) => setSenha(e.target.value)}
                  placeholder="Pelo menos 8 caracteres"
                  className="w-full bg-transparent py-3 text-sm outline-none"
                />
              </div>
            </label>
            <label className="block">
              <span className="text-xs font-semibold text-muted-foreground">
                Confirme a nova senha
              </span>
              <div className={campo}>
                <Lock className="size-4 shrink-0 text-muted-foreground" />
                <input
                  type="password"
                  autoComplete="new-password"
                  value={confirmacao}
                  onChange={(e) => setConfirmacao(e.target.value)}
                  placeholder="••••••••"
                  className="w-full bg-transparent py-3 text-sm outline-none"
                />
              </div>
            </label>
            {erro && (
              <p role="alert" className="text-xs font-medium text-destructive">
                {erro}
              </p>
            )}
            <button
              type="submit"
              disabled={carregando}
              className="w-full rounded-xl bg-primary px-4 py-3 text-sm font-semibold text-primary-foreground transition-opacity hover:opacity-90 disabled:opacity-60"
            >
              {carregando ? "Salvando..." : "Salvar nova senha"}
            </button>
          </form>
        )}

        <p className="mt-6 text-center text-sm">
          <Link to="/login" className="font-semibold text-primary hover:underline">
            Ir para o login
          </Link>
        </p>
      </div>
    </div>
  );
}

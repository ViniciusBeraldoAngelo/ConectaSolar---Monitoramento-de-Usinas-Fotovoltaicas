// Na demo online, a API roda num plano gratuito que "dorme" depois de um tempo sem uso
// e leva cerca de um minuto para acordar. Antes de entrar, o app espera ela responder
// e avisa o visitante se a espera passar de alguns segundos.

import { API_URL } from "./config";

const LIMITE_MS = 120_000;
const INTERVALO_MS = 3_000;
const AVISAR_DEPOIS_MS = 3_000;

// Em desenvolvimento e na versão desktop a API roda na própria máquina e não dorme.
function apiRemota(): boolean {
  if (import.meta.env.DEV) return false;
  return !/^https?:\/\/(localhost|127\.0\.0\.1)(:|\/|$)/.test(API_URL);
}

async function apiRespondeu(): Promise<boolean> {
  try {
    const res = await fetch(`${API_URL}/actuator/health`, { cache: "no-store" });
    return res.ok && (res.headers.get("content-type") ?? "").includes("json");
  } catch {
    return false;
  }
}

/** Dispara uma chamada para a API já ir acordando enquanto o visitante digita. */
export function cutucarApi(): void {
  if (apiRemota()) void apiRespondeu();
}

/**
 * Espera a API responder. Chama `aoDemorar` se ela ainda estiver acordando depois de alguns segundos.
 * Desiste depois de 2 minutos e deixa a chamada seguinte mostrar o erro.
 */
export async function aguardarApi(aoDemorar: () => void): Promise<void> {
  if (!apiRemota()) return;
  const inicio = Date.now();
  const aviso = setTimeout(aoDemorar, AVISAR_DEPOIS_MS);
  try {
    while (Date.now() - inicio < LIMITE_MS) {
      if (await apiRespondeu()) return;
      await new Promise((resolve) => setTimeout(resolve, INTERVALO_MS));
    }
  } finally {
    clearTimeout(aviso);
  }
}

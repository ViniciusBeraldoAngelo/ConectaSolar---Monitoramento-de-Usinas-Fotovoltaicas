// Cliente HTTP da API do ConectaSolar.
// Envia o token da sessão em toda requisição e transforma erros em mensagens legíveis.

import { API_URL } from "./config";
import { getSession, signOut } from "./auth";

export class ApiError extends Error {
  status: number;

  constructor(status: number, message: string) {
    super(message);
    this.status = status;
  }
}

export async function api<T>(path: string, init: RequestInit = {}): Promise<T> {
  const session = getSession();
  const headers = new Headers(init.headers);
  if (init.body) headers.set("Content-Type", "application/json");
  if (session?.token) headers.set("Authorization", `Bearer ${session.token}`);

  let res: Response;
  try {
    res = await fetch(`${API_URL}${path}`, { ...init, headers });
  } catch {
    throw new ApiError(0, "Não foi possível conectar à API. Confira se ela está rodando.");
  }

  // Token vencido ou inválido: encerra a sessão e o app volta para o login
  if (res.status === 401 && session) {
    signOut();
  }

  if (!res.ok) {
    let mensagem = `Erro ${res.status} ao falar com a API.`;
    try {
      const corpo = (await res.json()) as { detail?: string; title?: string };
      mensagem = corpo.detail ?? corpo.title ?? mensagem;
    } catch {
      // resposta sem corpo JSON
    }
    throw new ApiError(res.status, mensagem);
  }

  if (res.status === 204) return undefined as T;
  return (await res.json()) as T;
}

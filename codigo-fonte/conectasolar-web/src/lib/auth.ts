// Sessão do usuário: o token JWT devolvido pela API fica guardado no navegador.

import { API_URL } from "./config";

const KEY = "conectasolar-session";
export const AUTH_EVENT = "conectasolar-auth-changed";

export interface Session {
  email: string;
  nome: string;
  token: string;
  expiraEm: string;
  entrouEm: string;
}

interface TokenResponse {
  token: string;
  expiraEm: string;
  usuario: { id: number; nome: string; email: string };
}

export function getSession(): Session | null {
  if (typeof window === "undefined") return null;
  try {
    const raw = window.localStorage.getItem(KEY);
    if (!raw) return null;
    const session = JSON.parse(raw) as Partial<Session>;
    // Sessões antigas (sem token) ou vencidas não valem mais
    if (!session.token || !session.expiraEm || new Date(session.expiraEm) <= new Date()) {
      window.localStorage.removeItem(KEY);
      return null;
    }
    return session as Session;
  } catch {
    return null;
  }
}

export function signIn(email: string, senha: string): Promise<Session> {
  return autenticar("/api/auth/login", { email, senha });
}

export function signUp(nome: string, email: string, senha: string): Promise<Session> {
  return autenticar("/api/auth/registro", { nome, email, senha });
}

/** RF03: pede o link de redefinição. A resposta é a mesma, exista ou não a conta. */
export async function esqueciSenha(email: string): Promise<string> {
  const dados = await chamarPublico<{ mensagem: string }>("/api/auth/esqueci-senha", { email });
  return dados.mensagem;
}

export async function redefinirSenha(token: string, novaSenha: string): Promise<void> {
  await chamarPublico<void>("/api/auth/redefinir-senha", { token, novaSenha });
}

// Rotas públicas da API (sem token): devolve o corpo ou lança um erro com a mensagem da API
async function chamarPublico<T>(caminho: string, corpo: Record<string, string>): Promise<T> {
  let res: Response;
  try {
    res = await fetch(`${API_URL}${caminho}`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(corpo),
    });
  } catch {
    throw new Error("Não foi possível conectar à API. Confira se ela está rodando.");
  }
  if (!res.ok) {
    let mensagem = `Erro ${res.status} ao falar com a API.`;
    try {
      const erro = (await res.json()) as { detail?: string; campos?: Record<string, string> };
      mensagem =
        (erro.campos ? Object.values(erro.campos)[0] : undefined) ?? erro.detail ?? mensagem;
    } catch {
      // resposta sem corpo JSON
    }
    throw new Error(mensagem);
  }
  return res.status === 204 ? (undefined as T) : ((await res.json()) as T);
}

// Login e cadastro devolvem o mesmo formato: token + dados do usuário
async function autenticar(caminho: string, corpo: Record<string, string>): Promise<Session> {
  let res: Response;
  try {
    res = await fetch(`${API_URL}${caminho}`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(corpo),
    });
  } catch {
    throw new Error("Não foi possível conectar à API. Confira se ela está rodando.");
  }

  if (!res.ok) {
    let mensagem =
      res.status === 401 ? "E-mail ou senha incorretos." : `Erro ${res.status} ao falar com a API.`;
    try {
      const erro = (await res.json()) as { detail?: string; campos?: Record<string, string> };
      // Erro de validação: mostra a mensagem do primeiro campo inválido
      const primeiroCampo = erro.campos ? Object.values(erro.campos)[0] : undefined;
      mensagem = primeiroCampo ?? erro.detail ?? mensagem;
    } catch {
      // resposta sem corpo JSON
    }
    throw new Error(mensagem);
  }

  const dados = (await res.json()) as TokenResponse;
  const session: Session = {
    email: dados.usuario.email,
    nome: dados.usuario.nome,
    token: dados.token,
    expiraEm: dados.expiraEm,
    entrouEm: new Date().toISOString(),
  };
  window.localStorage.setItem(KEY, JSON.stringify(session));
  window.dispatchEvent(new Event(AUTH_EVENT));
  return session;
}

export function signOut() {
  window.localStorage.removeItem(KEY);
  window.dispatchEvent(new Event(AUTH_EVENT));
}

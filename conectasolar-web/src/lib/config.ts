// Endereço da API. Em desenvolvimento, o Vite repassa /api para http://localhost:8081
// (veja server.proxy no vite.config.ts), então o endereço fica vazio e as chamadas
// saem pela mesma origem do site. No build, o padrão é http://localhost:8081.
// Para apontar para outro servidor, defina VITE_API_URL no arquivo .env.
const padrao = import.meta.env.DEV ? "" : "http://localhost:8081";

export const API_URL = ((import.meta.env["VITE_API_URL"] as string | undefined) ?? padrao).replace(
  /\/$/,
  "",
);

// Endereço da API. Em desenvolvimento, a API sobe em http://localhost:8081.
// Para apontar para outro servidor, defina VITE_API_URL no arquivo .env.
export const API_URL = (
  (import.meta.env["VITE_API_URL"] as string | undefined) || "http://localhost:8081"
).replace(/\/$/, "");

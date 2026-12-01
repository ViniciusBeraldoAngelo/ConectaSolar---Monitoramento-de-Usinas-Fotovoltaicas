import { useQuery } from "@tanstack/react-query";
import { listarUsinas } from "./solar-data";

// Por enquanto o app mostra a primeira usina do usuário.
export function useUsinaAtual() {
  return useQuery({
    queryKey: ["usinas"],
    queryFn: listarUsinas,
    select: (usinas) => usinas[0] ?? null,
  });
}

import { QueryClient } from '@tanstack/react-query'
import { ApiError } from './lib/http'

/** Em produção tenta de novo 2 vezes: o Render free pode estar acordando. Erro 4xx não repete. */
export function createQueryClient(retry = 2) {
  return new QueryClient({
    defaultOptions: {
      queries: {
        retry: (count, error) =>
          count < retry &&
          !(error instanceof ApiError && error.status >= 400 && error.status < 500),
        refetchOnWindowFocus: false,
      },
    },
  })
}

import type { z } from 'zod'
import { env } from '../env'
import { SESSION_EXPIRED, clearToken, getToken } from '../features/auth/session'

/** Erro HTTP da API, com os erros por campo do ProblemDetail quando houver. */
export class ApiError extends Error {
  readonly status: number
  readonly fieldErrors: Record<string, string>

  constructor(status: number, message: string, fieldErrors: Record<string, string> = {}) {
    super(message)
    this.status = status
    this.fieldErrors = fieldErrors
  }
}

type Options<T> = {
  method?: 'GET' | 'POST' | 'PUT' | 'DELETE'
  body?: unknown
  schema?: z.ZodType<T>
}

export async function http<T = void>(path: string, options: Options<T> = {}): Promise<T> {
  const token = getToken()
  let response: Response
  try {
    response = await fetch(`${env.apiUrl}${path}`, {
      method: options.method ?? 'GET',
      headers: {
        ...(options.body === undefined ? {} : { 'Content-Type': 'application/json' }),
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
      },
      body: options.body === undefined ? undefined : JSON.stringify(options.body),
    })
  } catch {
    throw new ApiError(0, 'Sem conexão com o servidor. Tente de novo em instantes.')
  }

  if (!response.ok) {
    const problem = await response.json().catch(() => ({}))
    if (response.status === 401 && token) {
      clearToken()
      window.dispatchEvent(new Event(SESSION_EXPIRED))
    }
    throw new ApiError(
      response.status,
      problem.detail ?? 'Algo deu errado. Tente de novo.',
      problem.errors ?? {},
    )
  }

  if (response.status === 204 || !options.schema) return undefined as T
  return options.schema.parse(await response.json())
}

import { z } from 'zod'
import { http } from '../../lib/http'

const authResponseSchema = z.object({
  token: z.string(),
  user: z.object({ id: z.string(), name: z.string(), email: z.string() }),
})

export type LoginInput = { email: string; password: string }
export type RegisterInput = LoginInput & { name: string }

export function login(input: LoginInput) {
  return http('/api/auth/login', { method: 'POST', body: input, schema: authResponseSchema })
}

export function register(input: RegisterInput) {
  return http('/api/auth/register', { method: 'POST', body: input, schema: authResponseSchema })
}

/** Invalida na API todos os tokens do usuário, em todos os aparelhos. */
export function logout() {
  return http('/api/me/logout', { method: 'POST' })
}

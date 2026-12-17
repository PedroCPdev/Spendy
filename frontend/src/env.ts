import { z } from 'zod'

const schema = z.object({
  VITE_API_URL: z.url().default('http://localhost:8080'),
})

const parsed = schema.parse(import.meta.env)

export const env = {
  apiUrl: parsed.VITE_API_URL.replace(/\/$/, ''),
}

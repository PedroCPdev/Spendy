import { z } from 'zod'

/** Valor digitado em português ("1.234,56" ou "1234.56") → número com até 2 casas. */
export function parseAmount(raw: string): number | null {
  const text = raw.trim()
  if (!text) return null
  const normalized = text.includes(',') ? text.replace(/\./g, '').replace(',', '.') : text
  if (!/^\d+(\.\d{1,2})?$/.test(normalized)) return null
  return Number(normalized)
}

export function amountField(options: { allowZero: boolean; label: string }) {
  return z.string().refine(
    (raw) => {
      const value = parseAmount(raw)
      return value !== null && (options.allowZero ? value >= 0 : value > 0)
    },
    {
      message: options.allowZero
        ? `Informe ${options.label} (0 ou mais, até 2 casas decimais)`
        : `Informe ${options.label} maior que zero, com até 2 casas decimais`,
    },
  )
}

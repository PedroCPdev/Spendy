import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { z } from 'zod'
import { http } from '../../lib/http'

const optionId = z.enum([
  'NUBANK_CAIXINHA',
  'NUBANK_TURBO',
  'TESOURO_SELIC',
  'CDB_110',
  'LCI_LCA_90',
  'POUPANCA',
  'CUSTOM',
])

const movementSchema = z.object({
  id: z.string(),
  type: z.enum(['DEPOSIT', 'WITHDRAWAL']),
  amount: z.number(),
  date: z.string(),
})

const savingsSchema = z.object({
  amount: z.number(),
  option: optionId,
  customRate: z.number().nullable(),
  annualRate: z.number().nullable(),
  startMonth: z.string(),
  movements: z.array(movementSchema),
})

const optionSchema = z.object({
  id: optionId,
  label: z.string(),
  description: z.string(),
  annualRate: z.number().nullable(),
})

export type SavingsOptionId = z.infer<typeof optionId>
export type Savings = z.infer<typeof savingsSchema>
export type Movement = z.infer<typeof movementSchema>
export type NewMovement = Omit<Movement, 'id'>
export type SavingsOption = z.infer<typeof optionSchema>

export type SavingsInput = {
  amount: number
  option: SavingsOptionId
  customRate: number | null
}

const keys = {
  savings: ['savings'] as const,
  options: ['savings', 'options'] as const,
}

export function useSavings() {
  return useQuery({
    queryKey: keys.savings,
    queryFn: () => http('/api/savings', { schema: savingsSchema }),
  })
}

/** As taxas só mudam com um deploy da API. */
export function useSavingsOptions() {
  return useQuery({
    queryKey: keys.options,
    queryFn: () => http('/api/savings/options', { schema: z.array(optionSchema) }),
    staleTime: 60 * 60 * 1000,
  })
}

export function useUpdateSavings() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (input: SavingsInput) =>
      http('/api/savings', { method: 'PUT', body: input, schema: savingsSchema }),
    onSuccess: (saved) => queryClient.setQueryData(keys.savings, saved),
  })
}

/** Movimento muda o guardado e o saldo do mês: invalida os dois. */
function useInvalidateMovements() {
  const queryClient = useQueryClient()
  return () =>
    Promise.all(
      [keys.savings, ['summary']].map((queryKey) => queryClient.invalidateQueries({ queryKey })),
    )
}

export function useAddMovement() {
  const invalidate = useInvalidateMovements()
  return useMutation({
    mutationFn: (input: NewMovement) =>
      http('/api/savings/movements', { method: 'POST', body: input, schema: movementSchema }),
    onSuccess: invalidate,
  })
}

export function useDeleteMovement() {
  const invalidate = useInvalidateMovements()
  return useMutation({
    mutationFn: (id: string) => http(`/api/savings/movements/${id}`, { method: 'DELETE' }),
    onSuccess: invalidate,
  })
}

/** 15.3 → "15,30% ao ano"; curto: "15,30% a.a.", cabe no select do painel. */
export function formatRate(rate: number, short = false): string {
  const value = rate.toLocaleString('pt-BR', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
  return `${value}% ${short ? 'a.a.' : 'ao ano'}`
}

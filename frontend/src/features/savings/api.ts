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

const savingsSchema = z.object({
  amount: z.number(),
  monthlyDeposit: z.number(),
  option: optionId,
  customRate: z.number().nullable(),
  annualRate: z.number().nullable(),
  startMonth: z.string(),
})

const optionSchema = z.object({
  id: optionId,
  label: z.string(),
  description: z.string(),
  annualRate: z.number().nullable(),
})

export type SavingsOptionId = z.infer<typeof optionId>
export type Savings = z.infer<typeof savingsSchema>
export type SavingsOption = z.infer<typeof optionSchema>

export type SavingsInput = {
  amount: number
  monthlyDeposit: number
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

/** 15.3 → "15,30% ao ano"; curto: "15,30% a.a.", cabe no select do painel. */
export function formatRate(rate: number, short = false): string {
  const value = rate.toLocaleString('pt-BR', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
  return `${value}% ${short ? 'a.a.' : 'ao ano'}`
}

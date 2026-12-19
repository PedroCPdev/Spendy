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
  boxId: z.string(),
  type: z.enum(['DEPOSIT', 'WITHDRAWAL']),
  amount: z.number(),
  date: z.string(),
})

const boxSchema = z.object({
  id: z.string(),
  name: z.string().nullable(),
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
export type Box = z.infer<typeof boxSchema>
export type Movement = z.infer<typeof movementSchema>
export type NewMovement = Omit<Movement, 'id'>
export type SavingsOption = z.infer<typeof optionSchema>

export type BoxInput = {
  name: string | null
  amount: number
  option: SavingsOptionId
  customRate: number | null
}

const keys = {
  boxes: ['savings', 'boxes'] as const,
  options: ['savings', 'options'] as const,
}

export function useBoxes() {
  return useQuery({
    queryKey: keys.boxes,
    queryFn: () => http('/api/savings/boxes', { schema: z.array(boxSchema) }),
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

/** Caixinha e movimento mudam o guardado e o saldo do mês: invalida os dois. */
function useInvalidateSavings() {
  const queryClient = useQueryClient()
  return () =>
    Promise.all(
      [keys.boxes, ['summary']].map((queryKey) => queryClient.invalidateQueries({ queryKey })),
    )
}

export function useCreateBox() {
  const invalidate = useInvalidateSavings()
  return useMutation({
    mutationFn: (input: BoxInput) =>
      http('/api/savings/boxes', { method: 'POST', body: input, schema: boxSchema }),
    onSuccess: invalidate,
  })
}

export function useUpdateBox() {
  const invalidate = useInvalidateSavings()
  return useMutation({
    mutationFn: ({ id, ...input }: BoxInput & { id: string }) =>
      http(`/api/savings/boxes/${id}`, { method: 'PUT', body: input, schema: boxSchema }),
    onSuccess: invalidate,
  })
}

export function useDeleteBox() {
  const invalidate = useInvalidateSavings()
  return useMutation({
    mutationFn: (id: string) => http(`/api/savings/boxes/${id}`, { method: 'DELETE' }),
    onSuccess: invalidate,
  })
}

export function useAddMovement() {
  const invalidate = useInvalidateSavings()
  return useMutation({
    mutationFn: ({ boxId, ...input }: NewMovement) =>
      http(`/api/savings/boxes/${boxId}/movements`, {
        method: 'POST',
        body: input,
        schema: movementSchema,
      }),
    onSuccess: invalidate,
  })
}

export function useDeleteMovement() {
  const invalidate = useInvalidateSavings()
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

/** Nome da caixinha ou, sem nome, o do investimento. */
export function boxLabel(box: Box, options: SavingsOption[] | undefined): string {
  if (box.name) return box.name
  return options?.find((o) => o.id === box.option)?.label ?? 'Caixinha'
}

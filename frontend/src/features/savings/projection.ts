import { shiftMonth } from '../../lib/money'

export type SavingsPlan = {
  /** Valor que já estava guardado no mês de início. */
  amount: number
  /** Percentual ao ano; nulo conta como zero. */
  annualRate: number | null
  /** YYYY-MM do primeiro salvamento. */
  startMonth: string
  movements: { type: 'DEPOSIT' | 'WITHDRAWAL'; amount: number; date: string }[]
}

export type ProjectedMonth = {
  month: string
  /** Valor inicial (no mês de início) mais aportes menos resgates do mês. */
  moved: number
  interest: number
  balance: number
}

/** Taxa mensal equivalente: (1 + anual)^(1/12) − 1. */
export function monthlyRate(annualRate: number | null): number {
  return Math.pow(1 + (annualRate ?? 0) / 100, 1 / 12) - 1
}

/** Meses de `from` até `to` (negativo se `to` vem antes). */
export function monthsBetween(from: string, to: string): number {
  const [fy, fm] = from.split('-').map(Number)
  const [ty, tm] = to.split('-').map(Number)
  return (ty - fy) * 12 + (tm - fm)
}

/** Entrada de cada mês: valor inicial no mês de início, aportes somam e resgates subtraem. */
function movedByMonth(plan: SavingsPlan): Map<string, number> {
  const moved = new Map<string, number>()
  const add = (month: string, value: number) => moved.set(month, (moved.get(month) ?? 0) + value)
  if (plan.amount > 0) add(plan.startMonth, plan.amount)
  for (const m of plan.movements)
    add(m.date.slice(0, 7), m.type === 'DEPOSIT' ? m.amount : -m.amount)
  return moved
}

/** Primeiro mês com dinheiro (início com valor ou movimento); nulo se não houver nenhum. */
export function firstMonth(plan: SavingsPlan): string | null {
  const months = [...movedByMonth(plan).keys()].sort()
  return months[0] ?? null
}

/** Saldo mês a mês: saldo anterior com rendimento mais o movimentado no mês. */
export function project(plan: SavingsPlan, from: string, count: number): ProjectedMonth[] {
  const first = firstMonth(plan)
  if (!first) return []
  const moved = movedByMonth(plan)
  const rate = monthlyRate(plan.annualRate)
  const start = monthsBetween(first, from) > 0 ? from : first
  const rows: ProjectedMonth[] = []
  let balance = 0
  for (let i = 0; rows.length < count; i++) {
    const month = shiftMonth(first, i)
    const interest = balance * rate
    const inMonth = moved.get(month) ?? 0
    balance = balance + interest + inMonth
    if (monthsBetween(start, month) >= 0) rows.push({ month, moved: inMonth, interest, balance })
  }
  return rows
}

/** Saldo no fim do mês; 0 antes do primeiro mês com dinheiro. */
export function balanceAt(plan: SavingsPlan, month: string): number {
  const first = firstMonth(plan)
  if (!first || monthsBetween(first, month) < 0) return 0
  return project(plan, month, 1)[0].balance
}

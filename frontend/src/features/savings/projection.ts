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

/** `count` meses a partir de `start`; meses antes do primeiro com dinheiro saem zerados. */
function series(plan: SavingsPlan, start: string, count: number): ProjectedMonth[] {
  const first = firstMonth(plan)
  const begin = first && monthsBetween(first, start) > 0 ? first : start
  const moved = movedByMonth(plan)
  const rate = monthlyRate(plan.annualRate)
  const rows: ProjectedMonth[] = []
  let balance = 0
  for (let i = 0; rows.length < count; i++) {
    const month = shiftMonth(begin, i)
    const interest = balance * rate
    const inMonth = moved.get(month) ?? 0
    balance = balance + interest + inMonth
    if (monthsBetween(start, month) >= 0) rows.push({ month, moved: inMonth, interest, balance })
  }
  return rows
}

/** Saldo mês a mês: saldo anterior com rendimento mais o movimentado no mês. */
export function project(plan: SavingsPlan, from: string, count: number): ProjectedMonth[] {
  const first = firstMonth(plan)
  if (!first) return []
  return series(plan, monthsBetween(first, from) > 0 ? from : first, count)
}

/** Saldo no fim do mês; 0 antes do primeiro mês com dinheiro. */
export function balanceAt(plan: SavingsPlan, month: string): number {
  const first = firstMonth(plan)
  if (!first || monthsBetween(first, month) < 0) return 0
  return project(plan, month, 1)[0].balance
}

export type TotalMonth = ProjectedMonth & {
  /** Saldo de cada caixinha no fim do mês, na ordem recebida. */
  boxes: number[]
}

/**
 * Soma das caixinhas mês a mês, alinhadas no mesmo primeiro mês: o escolhido, ou o primeiro mês
 * com dinheiro em qualquer caixinha, se vier depois.
 */
export function projectTotal(plans: SavingsPlan[], from: string, count: number): TotalMonth[] {
  const firsts = plans
    .map(firstMonth)
    .filter((m): m is string => m !== null)
    .sort()
  if (firsts.length === 0) return []
  const start = monthsBetween(firsts[0], from) > 0 ? from : firsts[0]
  const perBox = plans.map((plan) => series(plan, start, count))
  return perBox[0].map((row, i) => {
    const sum = (pick: (r: ProjectedMonth) => number) =>
      perBox.reduce((total, rows) => total + pick(rows[i]), 0)
    return {
      month: row.month,
      moved: sum((r) => r.moved),
      interest: sum((r) => r.interest),
      balance: sum((r) => r.balance),
      boxes: perBox.map((rows) => rows[i].balance),
    }
  })
}

/** Total guardado no fim do mês, somando todas as caixinhas. */
export function totalAt(plans: SavingsPlan[], month: string): number {
  return plans.reduce((total, plan) => total + balanceAt(plan, month), 0)
}

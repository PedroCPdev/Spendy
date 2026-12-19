import { shiftMonth } from '../../lib/money'

export type SavingsPlan = {
  amount: number
  monthlyDeposit: number
  /** Percentual ao ano; nulo conta como zero. */
  annualRate: number | null
  /** YYYY-MM em que o valor foi informado. */
  startMonth: string
}

export type ProjectedMonth = { month: string; interest: number; balance: number }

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

/** Saldo no mês: no início é o valor guardado; depois, saldo anterior com rendimento mais o aporte. */
export function balanceAt(plan: SavingsPlan, month: string): number {
  const rate = monthlyRate(plan.annualRate)
  let balance = plan.amount
  for (let i = 0; i < monthsBetween(plan.startMonth, month); i++) {
    balance = balance * (1 + rate) + plan.monthlyDeposit
  }
  return balance
}

/** `count` meses a partir de `from`, ou do início se `from` for antes dele. */
export function project(plan: SavingsPlan, from: string, count: number): ProjectedMonth[] {
  const first = monthsBetween(plan.startMonth, from) > 0 ? from : plan.startMonth
  const rate = monthlyRate(plan.annualRate)
  let balance = balanceAt(plan, first)
  return Array.from({ length: count }, (_, i) => {
    const month = shiftMonth(first, i)
    if (i === 0) {
      const previous = month === plan.startMonth ? null : balanceAt(plan, shiftMonth(month, -1))
      return { month, interest: previous === null ? 0 : previous * rate, balance }
    }
    const interest = balance * rate
    balance = balance + interest + plan.monthlyDeposit
    return { month, interest, balance }
  })
}

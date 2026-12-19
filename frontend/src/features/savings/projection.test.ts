import { describe, expect, it } from 'vitest'
import { balanceAt, monthlyRate, project } from './projection'

const plan = { amount: 2000, annualRate: 12, startMonth: '2026-12', movements: [] }
const r = monthlyRate(12)
const deposit = (amount: number, date: string) => ({ type: 'DEPOSIT' as const, amount, date })
const withdrawal = (amount: number, date: string) => ({ type: 'WITHDRAWAL' as const, amount, date })

describe('projeção do guardado', () => {
  it('GUA-08: taxa mensal equivalente compõe de volta a taxa anual', () => {
    expect(Math.pow(1 + r, 12)).toBeCloseTo(1.12, 10)
    expect(monthlyRate(null)).toBe(0)
  })

  it('GUA-08: sem movimentos, depois de 12 meses o saldo rendeu a taxa anual', () => {
    expect(balanceAt(plan, '2026-12')).toBe(2000)
    expect(balanceAt(plan, '2027-12')).toBeCloseTo(2240, 6)
  })

  it('GUA-08: aporte do mês entra no saldo do mês; rendimento começa no seguinte', () => {
    const p = { ...plan, movements: [deposit(500, '2026-12-19')] }
    expect(balanceAt(p, '2026-12')).toBe(2500)
    expect(balanceAt(p, '2027-01')).toBeCloseTo(2500 * (1 + r), 6)
  })

  it('GUA-08: resgate subtrai no mês dele', () => {
    const p = { ...plan, movements: [withdrawal(300, '2027-01-10')] }
    expect(balanceAt(p, '2027-01')).toBeCloseTo(2000 * (1 + r) - 300, 6)
  })

  it('GUA-08: antes do primeiro mês com dinheiro o saldo é zero; aporte antigo puxa o início', () => {
    expect(balanceAt(plan, '2026-11')).toBe(0)
    const p = { ...plan, movements: [deposit(100, '2026-10-05')] }
    expect(balanceAt(p, '2026-10')).toBe(100)
    expect(balanceAt(p, '2026-12')).toBeCloseTo(100 * (1 + r) ** 2 + 2000, 6)
  })

  it('GUA-09: 12 meses a partir do mês escolhido, ou do primeiro mês se ele vier depois', () => {
    const p = { ...plan, movements: [deposit(500, '2026-12-19')] }
    const rows = project(p, '2026-03', 12)
    expect(rows).toHaveLength(12)
    expect(rows[0]).toEqual({ month: '2026-12', moved: 2500, interest: 0, balance: 2500 })
    expect(rows[1].interest).toBeCloseTo(2500 * r, 6)
    expect(rows[11].month).toBe('2027-11')

    const later = project(p, '2027-03', 12)
    expect(later[0].month).toBe('2027-03')
    expect(later[0].balance).toBeCloseTo(balanceAt(p, '2027-03'), 6)
  })

  it('GUA-10: sem valor nem movimento não há projeção', () => {
    expect(project({ ...plan, amount: 0 }, '2026-12', 12)).toEqual([])
    expect(balanceAt({ ...plan, amount: 0 }, '2026-12')).toBe(0)
  })
})

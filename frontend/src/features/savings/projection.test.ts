import { describe, expect, it } from 'vitest'
import { balanceAt, monthlyRate, project } from './projection'

const plan = { amount: 1000, monthlyDeposit: 0, annualRate: 12, startMonth: '2026-12' }

describe('projeção do guardado', () => {
  it('GUA-08: taxa mensal equivalente compõe de volta a taxa anual', () => {
    expect(Math.pow(1 + monthlyRate(12), 12)).toBeCloseTo(1.12, 10)
    expect(monthlyRate(null)).toBe(0)
  })

  it('GUA-08: depois de 12 meses sem aporte o saldo rendeu a taxa anual', () => {
    expect(balanceAt(plan, '2026-12')).toBe(1000)
    expect(balanceAt(plan, '2027-12')).toBeCloseTo(1120, 6)
  })

  it('GUA-08: aporte entra no fim de cada mês, depois do rendimento', () => {
    const withDeposit = { ...plan, monthlyDeposit: 100 }
    const r = monthlyRate(12)
    expect(balanceAt(withDeposit, '2027-01')).toBeCloseTo(1000 * (1 + r) + 100, 6)
    expect(balanceAt(withDeposit, '2027-02')).toBeCloseTo((1000 * (1 + r) + 100) * (1 + r) + 100, 6)
  })

  it('GUA-08: meses antes do início mostram o valor guardado', () => {
    expect(balanceAt(plan, '2026-06')).toBe(1000)
  })

  it('GUA-09: 12 meses a partir do mês escolhido, ou do início se ele vier depois', () => {
    const fromStart = project(plan, '2026-03', 12)
    expect(fromStart).toHaveLength(12)
    expect(fromStart[0]).toEqual({ month: '2026-12', interest: 0, balance: 1000 })
    expect(fromStart[11].month).toBe('2027-11')

    const later = project(plan, '2027-03', 12)
    expect(later[0].month).toBe('2027-03')
    expect(later[0].balance).toBeCloseTo(balanceAt(plan, '2027-03'), 6)
    expect(later[0].interest).toBeCloseTo(balanceAt(plan, '2027-02') * monthlyRate(12), 6)
    expect(later[11].balance).toBeCloseTo(balanceAt(plan, '2028-02'), 6)
  })
})

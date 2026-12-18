import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { HttpResponse, http } from 'msw'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { renderApp } from '../../test/render'
import { API, server, transactions } from '../../test/server'

const expense = (id: string, amount: number, date: string) => ({
  ...transactions[0],
  id,
  amount,
  date,
})

async function calendar() {
  return screen.findByRole('region', { name: 'Calendário de gastos' })
}

describe('calendário de gastos do mês', () => {
  // O painel abre no mês atual; fixa dezembro de 2026, o mês dos lançamentos de exemplo.
  beforeEach(() => {
    vi.useFakeTimers({ toFake: ['Date'] })
    vi.setSystemTime(new Date(2026, 11, 18))
  })
  afterEach(() => vi.useRealTimers())

  it('CAL-01: semanas completas de domingo a sábado, com os dias vizinhos apagados', async () => {
    renderApp()
    const section = await calendar()
    expect(section).toHaveTextContent(/Dom\s*Seg\s*Ter\s*Qua\s*Qui\s*Sex\s*Sáb/)
    const days = within(section).getAllByTestId('calendar-day')
    expect(days).toHaveLength(31)
    expect(days[0]).toHaveAttribute('data-date', '2026-12-01')
    expect(days[0]).toHaveTextContent('1')
    // Dezembro de 2026 começa numa terça e termina numa quinta: 29 e 30 de novembro, 1 e 2 de janeiro.
    const outside = within(section).getAllByTestId('calendar-outside')
    expect(outside.map((d) => d.textContent)).toEqual(['29', '30', '1', '2'])
    const cells = within(section).getAllByTestId(/calendar-(day|outside)/)
    expect(cells).toHaveLength(35)
    expect(cells[2]).toBe(days[0])
  })

  it('CAL-02: azul mais escuro para o dia de mais gasto; entradas não pintam', async () => {
    server.use(
      http.get(`${API}/api/transactions`, () =>
        HttpResponse.json([
          expense('a', 400, '2026-12-20'),
          expense('b', 100, '2026-12-10'),
          expense('c', 50, '2026-12-10'),
          { ...transactions[1], amount: 9000 },
        ]),
      ),
    )
    renderApp()
    const section = await calendar()
    const level = (date: string) =>
      within(section)
        .getAllByTestId('calendar-day')
        .find((d) => d.dataset.date === date)!
        .getAttribute('data-level')
    expect(level('2026-12-20')).toBe('4')
    expect(level('2026-12-10')).toBe('2')
    expect(level('2026-12-03')).toBe('0')
    expect(level('2026-12-01')).toBe('0')
    expect(section).toHaveTextContent(/Menos.*Mais/)
  })

  it('CAL-03: mouse sobre o dia mostra quantos lançamentos, o gasto e a data', async () => {
    renderApp()
    const section = await calendar()
    const day = (date: string) =>
      within(section)
        .getAllByTestId('calendar-day')
        .find((d) => d.dataset.date === date)!
    await userEvent.hover(day('2026-12-20'))
    expect(screen.getByRole('tooltip')).toHaveTextContent(
      '1 lançamento · R$ 300,00 gastosDomingo, 20 de dezembro',
    )
    await userEvent.hover(day('2026-12-03'))
    expect(screen.getByRole('tooltip')).toHaveTextContent('1 lançamento · sem gastos')
    await userEvent.hover(day('2026-12-04'))
    expect(screen.getByRole('tooltip')).toHaveTextContent('Nenhum lançamento')
    await userEvent.unhover(day('2026-12-04'))
    expect(screen.queryByRole('tooltip')).toBeNull()
  })

  it('CAL-03: no toque, a dica fica até tocar fora do calendário', async () => {
    renderApp()
    const section = await calendar()
    const day = within(section)
      .getAllByTestId('calendar-day')
      .find((d) => d.dataset.date === '2026-12-20')!
    await userEvent.pointer({ keys: '[TouchA]', target: day })
    expect(screen.getByRole('tooltip')).toHaveTextContent('1 lançamento')
    await userEvent.pointer({
      keys: '[TouchA]',
      target: screen.getByRole('heading', { name: 'Lançamentos' }),
    })
    expect(screen.queryByRole('tooltip')).toBeNull()
  })
})

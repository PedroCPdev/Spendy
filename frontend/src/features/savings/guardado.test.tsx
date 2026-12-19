import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { HttpResponse, http } from 'msw'
import { describe, expect, it, vi } from 'vitest'
import { currentMonth, shiftMonth } from '../../lib/money'
import { renderApp } from '../../test/render'
import { API, savings, server, summary } from '../../test/server'

const month = currentMonth()
const day = (d: number, m = month) => `${m}-${String(d).padStart(2, '0')}`
const plan = { ...savings, amount: 2000, annualRate: 12, startMonth: month }

function withSavings(data: object) {
  server.use(http.get(`${API}/api/savings`, () => HttpResponse.json(data)))
}

const card = (label: string) => screen.getByText(label, { selector: 'dt' }).parentElement!

async function openPanel() {
  renderApp()
  await screen.findByText('Total gasto')
  await userEvent.click(screen.getByRole('button', { name: /Novo/ }))
  await userEvent.click(screen.getByRole('menuitem', { name: /Guardado/ }))
  return screen.findByRole('form', { name: 'Movimentar guardado' })
}

describe('dinheiro guardado', () => {
  it('GUA-06: "Novo › Guardado" abre aporte/resgate, movimentos e a configuração', async () => {
    await openPanel()
    expect(screen.getByRole('tab', { name: 'Guardado' })).toHaveAttribute('aria-selected', 'true')
    expect(screen.getByRole('radio', { name: 'Aporte' })).toHaveAttribute('aria-checked', 'true')
    expect(screen.getByText('Nenhum aporte ou resgate ainda.')).toBeInTheDocument()
    const config = screen.getByRole('form', { name: 'Configuração do guardado' })
    const select = within(config).getByLabelText('Investimento')
    expect(
      within(select).getByRole('option', { name: 'Caixinha Turbo Nubank · 15,30% a.a.' }),
    ).toBeInTheDocument()
    expect(within(config).queryByLabelText('Taxa ao ano (%)')).toBeNull()
  })

  it('GUA-11: registra aporte com valor e data e atualiza guardado e resumo', async () => {
    let body: unknown
    let summaryCalls = 0
    server.use(
      http.post(`${API}/api/savings/movements`, async ({ request }) => {
        body = await request.json()
        return HttpResponse.json({ id: 'm1', ...(body as object) }, { status: 201 })
      }),
      http.get(`${API}/api/summary`, () => {
        summaryCalls++
        return HttpResponse.json(summary)
      }),
    )
    const form = await openPanel()
    const before = summaryCalls
    await userEvent.type(within(form).getByLabelText('Valor (R$)'), '500')
    await userEvent.click(within(form).getByRole('button', { name: 'Registrar aporte' }))
    expect(await within(form).findByText('Aporte de R$ 500,00 registrado.')).toBeInTheDocument()
    expect(body).toEqual({ type: 'DEPOSIT', amount: 500, date: expect.stringMatching(month) })
    expect(summaryCalls).toBeGreaterThan(before)
  })

  it('GUA-11: resgate vai com o tipo WITHDRAWAL', async () => {
    let body: unknown
    server.use(
      http.post(`${API}/api/savings/movements`, async ({ request }) => {
        body = await request.json()
        return HttpResponse.json({ id: 'm1', ...(body as object) }, { status: 201 })
      }),
    )
    const form = await openPanel()
    await userEvent.click(screen.getByRole('radio', { name: 'Resgate' }))
    await userEvent.type(within(form).getByLabelText('Valor (R$)'), '120,50')
    await userEvent.click(within(form).getByRole('button', { name: 'Registrar resgate' }))
    expect(await within(form).findByText('Resgate de R$ 120,50 registrado.')).toBeInTheDocument()
    expect(body).toMatchObject({ type: 'WITHDRAWAL', amount: 120.5 })
  })

  it('GUA-11: valor vazio não envia', async () => {
    const form = await openPanel()
    await userEvent.click(within(form).getByRole('button', { name: 'Registrar aporte' }))
    expect(await within(form).findByText(/Informe o valor maior que zero/)).toBeInTheDocument()
  })

  it('GUA-12: movimentos aparecem na aba e o ✕ exclui', async () => {
    let deleted = ''
    withSavings({
      ...plan,
      movements: [{ id: 'm1', type: 'DEPOSIT', amount: 500, date: day(19) }],
    })
    server.use(
      http.delete(`${API}/api/savings/movements/:id`, ({ params }) => {
        deleted = String(params.id)
        return new HttpResponse(null, { status: 204 })
      }),
    )
    await openPanel()
    const list = await screen.findByRole('list', { name: 'Movimentos do guardado' })
    expect(list).toHaveTextContent('Aporte')
    expect(list).toHaveTextContent('+R$ 500,00')
    await userEvent.click(
      within(list).getByRole('button', { name: /Excluir aporte de R\$\s500,00/ }),
    )
    await vi.waitFor(() => expect(deleted).toBe('m1'))
  })

  it('GUA-07 e GUA-13: cartão soma o aporte do mês e o saldo mostra quanto foi guardado', async () => {
    withSavings({
      ...plan,
      movements: [{ id: 'm1', type: 'DEPOSIT', amount: 500, date: day(19) }],
    })
    server.use(
      http.get(`${API}/api/summary`, () =>
        HttpResponse.json({ ...summary, saved: 500, balance: 2600 }),
      ),
    )
    renderApp()
    await screen.findByText('Total gasto')
    expect(card('Guardado')).toHaveTextContent('R$ 2.500,00')
    expect(card('Guardado')).toHaveTextContent('+R$ 500,00 neste mês')
    expect(card('Saldo')).toHaveTextContent('R$ 2.600,00')
    expect(card('Saldo')).toHaveTextContent('Sobra depois de guardar R$ 500,00')
  })

  it('GUA-07: no mês seguinte o cartão mostra o saldo com rendimento', async () => {
    withSavings(plan)
    renderApp()
    await screen.findByText('Total gasto')
    await userEvent.click(screen.getByRole('button', { name: 'Próximo mês' }))
    await screen.findByText('Total gasto')
    // 2000 × 1,12^(1/12) = 2018,98
    expect(card('Guardado')).toHaveTextContent('R$ 2.018,98')
    expect(card('Guardado')).toHaveTextContent('Com rendimento')
  })

  it('GUA-09: seção lista 12 meses com movimentado, rendimento e saldo, e uma barra por mês', async () => {
    withSavings({
      ...plan,
      movements: [{ id: 'm1', type: 'DEPOSIT', amount: 500, date: day(5, shiftMonth(month, 1)) }],
    })
    renderApp()
    const section = await screen.findByRole('region', { name: 'Guardado' })
    const rows = within(section).getAllByRole('row').slice(1)
    expect(rows).toHaveLength(12)
    expect(rows[0]).toHaveAttribute('aria-current', 'date')
    expect(rows[0]).toHaveTextContent('+R$ 2.000,00+R$ 0,00R$ 2.000,00')
    // 2000 × 1,12^(1/12) + 500 = 2518,98, rendimento 18,98
    expect(rows[1]).toHaveTextContent('+R$ 500,00+R$ 18,98R$ 2.518,98')
    expect(rows[2]).toHaveTextContent('–')
    const heights = within(section)
      .getAllByTestId('savings-bar')
      .map((bar) => parseFloat(bar.getAttribute('height')!))
    expect(heights).toHaveLength(12)
    expect(heights).toEqual([...heights].sort((a, b) => a - b))
    await userEvent.hover(within(section).getAllByTestId('savings-bar')[1])
    expect(within(section).getByTestId('savings-bar-label')).toHaveTextContent('R$ 2.518,98')
  })

  it('GUA-10: sem valor nem movimento a seção pede o valor e não desenha o gráfico', async () => {
    renderApp()
    const section = await screen.findByRole('region', { name: 'Guardado' })
    expect(section).toHaveTextContent('Informe quanto você tem guardado')
    expect(within(section).queryByRole('img')).toBeNull()
    expect(card('Guardado')).toHaveTextContent('R$ 0,00')
  })
})

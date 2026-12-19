import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { HttpResponse, http } from 'msw'
import { describe, expect, it, vi } from 'vitest'
import { currentMonth, shiftMonth } from '../../lib/money'
import { renderApp } from '../../test/render'
import { API, box, server, summary } from '../../test/server'

const month = currentMonth()
const day = (d: number, m = month) => `${m}-${String(d).padStart(2, '0')}`
const movement = (boxId: string, amount: number, date: string, type = 'DEPOSIT') => ({
  id: `m-${boxId}-${date}`,
  boxId,
  type,
  amount,
  date,
})
const turbo = (fields: object = {}) =>
  box({
    id: 'b1',
    name: 'Turbo',
    amount: 5000,
    option: 'NUBANK_TURBO',
    annualRate: 12,
    startMonth: month,
    ...fields,
  })
const nubank = (fields: object = {}) =>
  box({ id: 'b2', amount: 10000, annualRate: 12, startMonth: month, ...fields })

function withBoxes(...items: object[]) {
  server.use(http.get(`${API}/api/savings/boxes`, () => HttpResponse.json(items)))
}

const card = (label: string) => screen.getByText(label, { selector: 'dt' }).parentElement!

async function openPanel() {
  renderApp()
  await screen.findByText('Total gasto')
  await userEvent.click(screen.getByRole('button', { name: /Novo/ }))
  await userEvent.click(screen.getByRole('menuitem', { name: /Guardado/ }))
  await screen.findByRole('heading', { name: 'Caixinhas' })
}

describe('dinheiro guardado em caixinhas', () => {
  it('GUA-06 e GUA-22: sem caixinha, a aba pede uma antes do aporte', async () => {
    await openPanel()
    expect(screen.getByRole('tab', { name: 'Guardado' })).toHaveAttribute('aria-selected', 'true')
    expect(screen.getByText('Nenhuma caixinha ainda.')).toBeInTheDocument()
    expect(screen.getByText('Adicione uma caixinha para registrar aportes.')).toBeInTheDocument()
    expect(screen.queryByRole('form', { name: 'Movimentar guardado' })).toBeNull()
  })

  it('GUA-21: lista cada caixinha com nome, taxa e saldo do mês', async () => {
    withBoxes(turbo(), nubank())
    await openPanel()
    const list = screen.getByRole('list', { name: 'Caixinhas' })
    const items = within(list).getAllByRole('listitem')
    expect(items).toHaveLength(2)
    expect(items[0]).toHaveTextContent('Turbo12,00% ao anoR$ 5.000,00')
    expect(await within(list).findByText('Caixinha Nubank')).toBeInTheDocument()
    expect(items[1]).toHaveTextContent('R$ 10.000,00')
  })

  it('GUA-14: "Adicionar caixinha" cria com nome, valor e investimento', async () => {
    let body: unknown
    server.use(
      http.post(`${API}/api/savings/boxes`, async ({ request }) => {
        body = await request.json()
        return HttpResponse.json(box({ id: 'b9', ...(body as object) }), { status: 201 })
      }),
    )
    await openPanel()
    await userEvent.click(screen.getByRole('button', { name: '+ Adicionar caixinha' }))
    const form = screen.getByRole('form', { name: 'Nova caixinha' })
    const select = within(form).getByLabelText('Investimento')
    expect(
      await within(select).findByRole('option', { name: 'Caixinha Turbo Nubank · 15,30% a.a.' }),
    ).toBeInTheDocument()
    expect(within(form).queryByLabelText('Taxa ao ano (%)')).toBeNull()
    await userEvent.selectOptions(select, 'CUSTOM')
    expect(within(form).getByLabelText('Taxa ao ano (%)')).toBeInTheDocument()
    await userEvent.selectOptions(select, 'NUBANK_TURBO')
    await userEvent.type(within(form).getByLabelText('Nome (opcional)'), 'Turbo')
    await userEvent.type(within(form).getByLabelText('Já tinha guardado (R$)'), '5000')
    await userEvent.click(within(form).getByRole('button', { name: 'Adicionar' }))
    await vi.waitFor(() =>
      expect(body).toEqual({
        name: 'Turbo',
        amount: 5000,
        option: 'NUBANK_TURBO',
        customRate: null,
      }),
    )
    await vi.waitFor(() => expect(screen.queryByRole('form', { name: 'Nova caixinha' })).toBeNull())
  })

  it('GUA-15: ✎ abre a caixinha preenchida e salva com PUT', async () => {
    let body: unknown
    withBoxes(turbo())
    server.use(
      http.put(`${API}/api/savings/boxes/:id`, async ({ request, params }) => {
        body = { id: params.id, ...((await request.json()) as object) }
        return HttpResponse.json(turbo(body as object))
      }),
    )
    await openPanel()
    await userEvent.click(screen.getByRole('button', { name: 'Editar Turbo' }))
    const form = screen.getByRole('form', { name: 'Editar caixinha' })
    const amount = within(form).getByLabelText('Já tinha guardado (R$)')
    expect(amount).toHaveValue('5000')
    await userEvent.clear(amount)
    await userEvent.type(amount, '6000')
    await userEvent.click(within(form).getByRole('button', { name: 'Salvar' }))
    await vi.waitFor(() =>
      expect(body).toMatchObject({ id: 'b1', name: 'Turbo', amount: 6000, option: 'NUBANK_TURBO' }),
    )
  })

  it('GUA-21: ✕ pede confirmação avisando que os movimentos somem e exclui', async () => {
    let deleted = ''
    withBoxes(turbo({ movements: [movement('b1', 500, day(5)), movement('b1', 50, day(6))] }))
    server.use(
      http.delete(`${API}/api/savings/boxes/:id`, ({ params }) => {
        deleted = String(params.id)
        return new HttpResponse(null, { status: 204 })
      }),
    )
    await openPanel()
    await userEvent.click(screen.getByRole('button', { name: 'Excluir Turbo' }))
    const dialog = screen.getByRole('dialog', { name: 'Excluir caixinha' })
    expect(dialog).toHaveTextContent('Os 2 movimentos dela também serão apagados')
    expect(deleted).toBe('')
    await userEvent.click(within(dialog).getByRole('button', { name: 'Excluir' }))
    await vi.waitFor(() => expect(deleted).toBe('b1'))
  })

  it('GUA-18 e GUA-22: aporte escolhe a caixinha e atualiza guardado e resumo', async () => {
    let url = ''
    let body: unknown
    let summaryCalls = 0
    withBoxes(turbo(), nubank())
    server.use(
      http.post(`${API}/api/savings/boxes/:id/movements`, async ({ request, params }) => {
        url = String(params.id)
        body = await request.json()
        return HttpResponse.json(
          { id: 'm1', boxId: params.id, ...(body as object) },
          { status: 201 },
        )
      }),
      http.get(`${API}/api/summary`, () => {
        summaryCalls++
        return HttpResponse.json(summary)
      }),
    )
    await openPanel()
    const form = screen.getByRole('form', { name: 'Movimentar guardado' })
    const before = summaryCalls
    const select = within(form).getByLabelText('Caixinha')
    expect(select).toHaveValue('b1')
    await userEvent.selectOptions(select, 'b2')
    await userEvent.type(within(form).getByLabelText('Valor (R$)'), '500')
    await userEvent.click(within(form).getByRole('button', { name: 'Registrar aporte' }))
    expect(
      await within(form).findByText('Aporte de R$ 500,00 registrado em Caixinha Nubank.'),
    ).toBeInTheDocument()
    expect(url).toBe('b2')
    expect(body).toEqual({ type: 'DEPOSIT', amount: 500, date: expect.stringMatching(month) })
    expect(summaryCalls).toBeGreaterThan(before)
  })

  it('GUA-11: resgate vai com o tipo WITHDRAWAL', async () => {
    let body: unknown
    withBoxes(turbo())
    server.use(
      http.post(`${API}/api/savings/boxes/:id/movements`, async ({ request }) => {
        body = await request.json()
        return HttpResponse.json({ id: 'm1', boxId: 'b1', ...(body as object) }, { status: 201 })
      }),
    )
    await openPanel()
    const form = screen.getByRole('form', { name: 'Movimentar guardado' })
    await userEvent.click(screen.getByRole('radio', { name: 'Resgate' }))
    await userEvent.type(within(form).getByLabelText('Valor (R$)'), '120,50')
    await userEvent.click(within(form).getByRole('button', { name: 'Registrar resgate' }))
    expect(
      await within(form).findByText('Resgate de R$ 120,50 registrado em Turbo.'),
    ).toBeInTheDocument()
    expect(body).toMatchObject({ type: 'WITHDRAWAL', amount: 120.5 })
  })

  it('GUA-11: valor vazio não envia', async () => {
    withBoxes(turbo())
    await openPanel()
    const form = screen.getByRole('form', { name: 'Movimentar guardado' })
    await userEvent.click(within(form).getByRole('button', { name: 'Registrar aporte' }))
    expect(await within(form).findByText(/Informe o valor maior que zero/)).toBeInTheDocument()
  })

  it('GUA-12 e GUA-22: movimentos mostram a caixinha e o ✕ exclui', async () => {
    let deleted = ''
    withBoxes(turbo({ movements: [movement('b1', 500, day(19))] }), nubank())
    server.use(
      http.delete(`${API}/api/savings/movements/:id`, ({ params }) => {
        deleted = String(params.id)
        return new HttpResponse(null, { status: 204 })
      }),
    )
    await openPanel()
    const list = screen.getByRole('list', { name: 'Movimentos do guardado' })
    expect(list).toHaveTextContent('Aporte')
    expect(list).toHaveTextContent('Turbo ·')
    expect(list).toHaveTextContent('+R$ 500,00')
    await userEvent.click(
      within(list).getByRole('button', { name: /Excluir aporte de R\$\s500,00/ }),
    )
    await vi.waitFor(() => expect(deleted).toBe(`m-b1-${day(19)}`))
  })

  it('GUA-07, GUA-13 e GUA-23: cartão soma as caixinhas e o aporte do mês', async () => {
    withBoxes(turbo({ movements: [movement('b1', 500, day(19))] }), nubank())
    server.use(
      http.get(`${API}/api/summary`, () =>
        HttpResponse.json({ ...summary, saved: 500, balance: 2600 }),
      ),
    )
    renderApp()
    await screen.findByText('Total gasto')
    expect(card('Guardado')).toHaveTextContent('R$ 15.500,00')
    expect(card('Guardado')).toHaveTextContent('+R$ 500,00 neste mês')
    expect(card('Saldo')).toHaveTextContent('R$ 2.600,00')
    expect(card('Saldo')).toHaveTextContent('Sobra depois de guardar R$ 500,00')
  })

  it('GUA-07 e GUA-23: no mês seguinte o cartão soma o rendimento das caixinhas', async () => {
    withBoxes(turbo(), nubank())
    renderApp()
    await screen.findByText('Total gasto')
    await userEvent.click(screen.getByRole('button', { name: 'Próximo mês' }))
    await screen.findByText('Total gasto')
    // 15000 × 1,12^(1/12) = 15142,33
    expect(card('Guardado')).toHaveTextContent('R$ 15.142,33')
    expect(card('Guardado')).toHaveTextContent('Com rendimento')
  })

  it('GUA-09 e GUA-24: 12 meses do total em lista e barras empilhadas com legenda por caixinha', async () => {
    withBoxes(turbo({ movements: [movement('b1', 500, day(5, shiftMonth(month, 1)))] }), nubank())
    renderApp()
    const section = await screen.findByRole('region', { name: 'Guardado' })
    expect(section).toHaveTextContent('Total de 2 caixinhas')
    const rows = within(section).getAllByRole('row').slice(1)
    expect(rows).toHaveLength(12)
    expect(rows[0]).toHaveAttribute('aria-current', 'date')
    expect(rows[0]).toHaveTextContent('+R$ 15.000,00+R$ 0,00R$ 15.000,00')
    // 15000 × 1,12^(1/12) + 500 = 15642,33, rendimento 142,33
    expect(rows[1]).toHaveTextContent('+R$ 500,00+R$ 142,33R$ 15.642,33')
    expect(rows[2]).toHaveTextContent('–')
    const bars = within(section).getAllByTestId('savings-bar')
    expect(bars).toHaveLength(12)
    expect(bars[0].querySelectorAll('rect')).toHaveLength(2)
    const heights = bars.map((bar) => parseFloat(bar.getAttribute('data-height')!))
    expect(heights).toEqual([...heights].sort((a, b) => a - b))
    await userEvent.hover(bars[1])
    expect(within(section).getByTestId('savings-bar-label')).toHaveTextContent('R$ 15.642,33')
    const legend = within(section).getByRole('list', { name: 'Caixinhas no mês' })
    // Turbo: 5000 × 1,12^(1/12) + 500 = 5547,44; Nubank: 10000 × 1,12^(1/12) = 10094,89
    expect(legend).toHaveTextContent('TurboR$ 5.547,44')
    expect(legend).toHaveTextContent('Caixinha NubankR$ 10.094,89')
  })

  it('GUA-10: sem caixinha a seção pede o valor e não desenha o gráfico', async () => {
    renderApp()
    const section = await screen.findByRole('region', { name: 'Guardado' })
    expect(section).toHaveTextContent('Informe quanto você tem guardado')
    expect(within(section).queryByRole('img')).toBeNull()
    expect(card('Guardado')).toHaveTextContent('R$ 0,00')
  })
})

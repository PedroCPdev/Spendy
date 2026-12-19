import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { HttpResponse, http } from 'msw'
import { describe, expect, it } from 'vitest'
import { currentMonth } from '../../lib/money'
import { renderApp } from '../../test/render'
import { API, savings, server } from '../../test/server'

const plan = { ...savings, amount: 1000, annualRate: 12, startMonth: currentMonth() }

function withSavings(data: object) {
  server.use(http.get(`${API}/api/savings`, () => HttpResponse.json(data)))
}

const card = () => screen.getByText('Guardado', { selector: 'dt' }).parentElement!

async function openForm() {
  renderApp()
  await screen.findByText('Total gasto')
  await userEvent.click(screen.getByRole('button', { name: /Novo/ }))
  await userEvent.click(screen.getByRole('menuitem', { name: /Guardado/ }))
  return screen.findByRole('form', { name: 'Dinheiro guardado' })
}

describe('dinheiro guardado', () => {
  it('GUA-06: "Novo › Guardado" abre a aba com os investimentos e a taxa de cada um', async () => {
    const form = await openForm()
    expect(screen.getByRole('tab', { name: 'Guardado' })).toHaveAttribute('aria-selected', 'true')
    const select = within(form).getByLabelText('Investimento')
    expect(
      within(select).getByRole('option', { name: 'Caixinha Turbo Nubank · 15,30% a.a.' }),
    ).toBeInTheDocument()
    expect(within(select).getByRole('option', { name: 'Outro' })).toBeInTheDocument()
    expect(within(form).queryByLabelText('Taxa ao ano (%)')).toBeNull()
  })

  it('GUA-06: salva valor, aporte e investimento', async () => {
    let body: unknown
    server.use(
      http.put(`${API}/api/savings`, async ({ request }) => {
        body = await request.json()
        return HttpResponse.json({ ...plan, amount: 2500.5, monthlyDeposit: 200 })
      }),
    )
    const form = await openForm()
    const amount = within(form).getByLabelText('Valor guardado (R$)')
    await userEvent.clear(amount)
    await userEvent.type(amount, '2.500,50')
    await userEvent.type(within(form).getByLabelText('Aporte mensal (R$, opcional)'), '200')
    await userEvent.selectOptions(within(form).getByLabelText('Investimento'), 'NUBANK_TURBO')
    expect(within(form).getByText('115% do CDI, até R$ 5 mil')).toBeInTheDocument()
    await userEvent.click(within(form).getByRole('button', { name: 'Salvar guardado' }))
    expect(await within(form).findByText('Guardado atualizado.')).toBeInTheDocument()
    expect(body).toEqual({
      amount: 2500.5,
      monthlyDeposit: 200,
      option: 'NUBANK_TURBO',
      customRate: null,
    })
  })

  it('GUA-06: "Outro" pede a taxa e não aceita vazio', async () => {
    const form = await openForm()
    await userEvent.selectOptions(within(form).getByLabelText('Investimento'), 'CUSTOM')
    await userEvent.click(within(form).getByRole('button', { name: 'Salvar guardado' }))
    expect(
      await within(form).findByText('Informe a taxa ao ano (entre 0,01 e 100)'),
    ).toBeInTheDocument()
  })

  it('GUA-07: cartão mostra o saldo projetado do mês escolhido', async () => {
    withSavings(plan)
    renderApp()
    await screen.findByText('Total gasto')
    expect(card()).toHaveTextContent('R$ 1.000,00')
    await userEvent.click(screen.getByRole('button', { name: 'Próximo mês' }))
    await screen.findByText('Total gasto')
    // 1000 × 1,12^(1/12) = 1009,49
    expect(card()).toHaveTextContent('R$ 1.009,49')
    await userEvent.click(screen.getByRole('button', { name: 'Mês anterior' }))
    await userEvent.click(screen.getByRole('button', { name: 'Mês anterior' }))
    await screen.findByText('Total gasto')
    expect(card()).toHaveTextContent('R$ 1.000,00')
  })

  it('GUA-09: seção lista 12 meses com rendimento e desenha uma barra crescente por mês', async () => {
    withSavings({ ...plan, monthlyDeposit: 100 })
    renderApp()
    const section = await screen.findByRole('region', { name: 'Guardado' })
    const rows = within(section).getAllByRole('row').slice(1)
    expect(rows).toHaveLength(12)
    expect(rows[0]).toHaveAttribute('aria-current', 'date')
    expect(rows[0]).toHaveTextContent('+R$ 0,00R$ 1.000,00')
    // 1000 × 1,12^(1/12) + 100 = 1109,49, rendimento 9,49
    expect(rows[1]).toHaveTextContent('+R$ 9,49R$ 1.109,49')
    within(section).getByRole('img', { name: 'Gráfico do guardado mês a mês' })
    const heights = within(section)
      .getAllByTestId('savings-bar')
      .map((bar) => parseFloat(bar.getAttribute('height')!))
    expect(heights).toHaveLength(12)
    expect(heights).toEqual([...heights].sort((a, b) => a - b))
    expect(heights[0]).toBeLessThan(heights[11])
    await userEvent.hover(within(section).getAllByTestId('savings-bar')[1])
    expect(within(section).getByTestId('savings-bar-label')).toHaveTextContent('R$ 1.109,49')
    expect(section).toHaveTextContent('Caixinha Nubank · 12,00% ao ano · aporte de R$ 100,00/mês')
  })

  it('GUA-10: sem valor nem aporte a seção pede o valor e não desenha o gráfico', async () => {
    renderApp()
    const section = await screen.findByRole('region', { name: 'Guardado' })
    expect(section).toHaveTextContent('Informe quanto você tem guardado')
    expect(within(section).queryByRole('img')).toBeNull()
    expect(card()).toHaveTextContent('R$ 0,00')
  })
})

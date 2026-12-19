import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { HttpResponse, http } from 'msw'
import { describe, expect, it } from 'vitest'
import { renderApp } from '../../test/render'
import { API, problem, server, summary, transactions, user } from '../../test/server'

async function fillExpense(description: string, amount: string, category: string) {
  const form = await screen.findByRole('form', { name: 'Novo gasto' })
  await userEvent.type(within(form).getByLabelText('Descrição'), description)
  await userEvent.type(within(form).getByLabelText('Valor (R$)'), amount)
  if (category) await userEvent.selectOptions(within(form).getByLabelText('Categoria'), category)
  return form
}

describe('formulários do menu lateral', () => {
  it('TRX-01: adiciona gasto e o painel atualiza sem recarregar', async () => {
    let body: unknown
    let total = summary.totalExpenses
    server.use(
      http.post(`${API}/api/transactions`, async ({ request }) => {
        body = await request.json()
        total += 1234.5
        return HttpResponse.json(
          { ...transactions[0], id: 't9', description: 'Curso', amount: 1234.5 },
          { status: 201 },
        )
      }),
      http.get(`${API}/api/summary`, () => HttpResponse.json({ ...summary, totalExpenses: total })),
    )
    renderApp()

    const form = await fillExpense('Curso', '1.234,50', 'Educação')
    await userEvent.click(within(form).getByRole('button', { name: 'Adicionar gasto' }))

    expect(await screen.findByText('Gasto adicionado.')).toBeInTheDocument()
    expect(body).toMatchObject({
      type: 'EXPENSE',
      categoryId: 'c-educacao',
      description: 'Curso',
      amount: 1234.5,
    })
    expect(await screen.findByText('R$ 1.634,50')).toBeInTheDocument()
  })

  it('TRX-03: valor zero e categoria vazia são barrados antes da API', async () => {
    renderApp()
    const form = await fillExpense('Café', '0', '')
    await userEvent.click(within(form).getByRole('button', { name: 'Adicionar gasto' }))

    expect(
      await within(form).findByText('Informe um valor maior que zero, com até 2 casas decimais'),
    ).toBeInTheDocument()
    expect(within(form).getByText('Escolha a categoria')).toBeInTheDocument()
  })

  it('TRX-03: erro de campo vindo da API aparece no campo', async () => {
    server.use(
      http.post(`${API}/api/transactions`, () =>
        problem(400, 'Dados inválidos', { categoryId: 'Categoria não pertence a este tipo' }),
      ),
    )
    renderApp()
    const form = await fillExpense('Café', '5', 'Comida')
    await userEvent.click(within(form).getByRole('button', { name: 'Adicionar gasto' }))

    expect(await within(form).findByText('Categoria não pertence a este tipo')).toBeInTheDocument()
  })

  it('TRX-02: aba Entrada oferece só categorias de entrada e envia INCOME', async () => {
    let body: unknown
    server.use(
      http.post(`${API}/api/transactions`, async ({ request }) => {
        body = await request.json()
        return HttpResponse.json(transactions[1], { status: 201 })
      }),
    )
    renderApp()
    await userEvent.click(await screen.findByRole('tab', { name: 'Entrada' }))
    const form = screen.getByRole('form', { name: 'Nova entrada' })
    const select = within(form).getByLabelText('Categoria')
    expect(within(select).queryByRole('option', { name: 'Comida' })).toBeNull()

    await userEvent.type(within(form).getByLabelText('Descrição'), 'Site')
    await userEvent.type(within(form).getByLabelText('Valor (R$)'), '500')
    await userEvent.selectOptions(select, 'Freelance')
    await userEvent.click(within(form).getByRole('button', { name: 'Adicionar entrada' }))

    expect(await screen.findByText('Entrada adicionada.')).toBeInTheDocument()
    expect(body).toMatchObject({ type: 'INCOME', categoryId: 'c-freelance', amount: 500 })
  })

  it('SAL-01: salva o salário mensal', async () => {
    let body: unknown
    server.use(
      http.put(`${API}/api/me/salary`, async ({ request }) => {
        body = await request.json()
        return HttpResponse.json({ ...user, salary: 4500.5 })
      }),
    )
    renderApp()
    await userEvent.click(await screen.findByRole('tab', { name: 'Salário' }))
    const input = await screen.findByLabelText('Salário mensal (R$)')
    await userEvent.clear(input)
    await userEvent.type(input, '4500,50')
    await userEvent.click(screen.getByRole('button', { name: 'Salvar salário' }))

    expect(await screen.findByText('Salário atualizado.')).toBeInTheDocument()
    expect(body).toEqual({ salary: 4500.5 })
  })

  it('SAL-02: salário negativo mostra erro no campo', async () => {
    renderApp()
    await userEvent.click(await screen.findByRole('tab', { name: 'Salário' }))
    const input = await screen.findByLabelText('Salário mensal (R$)')
    await userEvent.clear(input)
    await userEvent.type(input, '-10')
    await userEvent.click(screen.getByRole('button', { name: 'Salvar salário' }))

    expect(
      await screen.findByText('Informe o salário (0 ou mais, até 2 casas decimais)'),
    ).toBeInTheDocument()
  })

  it('TRX-07: dropdown "Novo" oferece Gasto, Entrada, Salário, Guardado e Categoria e abre o formulário', async () => {
    renderApp()
    await userEvent.click(await screen.findByRole('button', { name: /Novo/ }))
    const menu = screen.getByRole('menu')
    expect(
      within(menu)
        .getAllByRole('menuitem')
        .map((i) => i.textContent),
    ).toEqual([
      expect.stringContaining('Gasto'),
      expect.stringContaining('Entrada'),
      expect.stringContaining('Salário'),
      expect.stringContaining('Guardado'),
      expect.stringContaining('Categoria'),
    ])

    await userEvent.click(within(menu).getByRole('menuitem', { name: /Salário/ }))
    expect(screen.queryByRole('menu')).toBeNull()
    expect(screen.getByRole('tab', { name: 'Salário' })).toHaveAttribute('aria-selected', 'true')
    expect(screen.getByRole('form', { name: 'Salário mensal' })).toBeInTheDocument()
  })
})

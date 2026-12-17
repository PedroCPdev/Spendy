import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { HttpResponse, http } from 'msw'
import { describe, expect, it } from 'vitest'
import { renderApp } from '../../test/render'
import { API, server, summary, transactions } from '../../test/server'

describe('painel do mês', () => {
  it('SUM-01: mostra salário, entradas, total gasto e saldo', async () => {
    renderApp()
    expect(await screen.findByText('Total de entradas')).toBeInTheDocument()
    expect(screen.getByText('R$ 3.500,00')).toBeInTheDocument()
    expect(screen.getByText('R$ 3.100,00')).toBeInTheDocument()
    expect(screen.getByText('Sobra do mês')).toBeInTheDocument()
  })

  it('SUM-02: categorias do maior para o menor, com porcentagem', async () => {
    renderApp()
    const section = await screen.findByRole('region', { name: 'Gastos por categoria' })
    const items = within(section).getAllByRole('listitem')
    expect(items[0]).toHaveTextContent('Comida')
    expect(items[0]).toHaveTextContent('75%')
    expect(items[1]).toHaveTextContent('Transporte')
  })

  it('SUM-03: saldo negativo fica em vermelho com "Saldo negativo"', async () => {
    server.use(
      http.get(`${API}/api/summary`, () =>
        HttpResponse.json({ ...summary, totalExpenses: 4000, balance: -500 }),
      ),
    )
    renderApp()
    expect(await screen.findByText('Saldo negativo')).toBeInTheDocument()
    expect(screen.getByText('-R$ 500,00')).toHaveClass('text-rose-600')
  })

  it('SUM-03: saldo positivo não fica em vermelho', async () => {
    renderApp()
    expect(await screen.findByText('R$ 3.100,00')).not.toHaveClass('text-rose-600')
    expect(screen.queryByText('Saldo negativo')).toBeNull()
  })

  it('SUM-04: erro da API mostra "Tentar de novo" e recupera', async () => {
    let calls = 0
    server.use(
      http.get(`${API}/api/summary`, () => {
        calls += 1
        return calls === 1 ? new HttpResponse(null, { status: 500 }) : HttpResponse.json(summary)
      }),
    )
    renderApp()

    await userEvent.click(await screen.findByRole('button', { name: 'Tentar de novo' }))
    expect(await screen.findByText('Total gasto')).toBeInTheDocument()
  })

  it('TRX-04: lista lançamentos do mês com categoria e sinal', async () => {
    renderApp()
    const list = await screen.findByRole('region', { name: 'Lançamentos' })
    const rows = within(list).getAllByRole('listitem')
    expect(rows[0]).toHaveTextContent('Mercado')
    expect(rows[0]).toHaveTextContent('Comida')
    expect(rows[0]).toHaveTextContent('− R$ 300,00')
    expect(rows[1]).toHaveTextContent('+ R$ 500,00')
  })

  it('TRX-04: trocar de mês busca o mês anterior', async () => {
    const months: string[] = []
    server.use(
      http.get(`${API}/api/transactions`, ({ request }) => {
        months.push(new URL(request.url).searchParams.get('month') ?? '')
        return HttpResponse.json([])
      }),
    )
    renderApp()
    await screen.findByText('Nenhum lançamento neste mês.')
    await userEvent.click(screen.getByRole('button', { name: 'Mês anterior' }))

    await screen.findByText('Nenhum lançamento neste mês.')
    expect(months).toHaveLength(2)
    expect(months[1] < months[0]).toBe(true)
  })

  it('TRX-06: mês vazio mostra "Nenhum lançamento neste mês"', async () => {
    server.use(
      http.get(`${API}/api/transactions`, () => HttpResponse.json([])),
      http.get(`${API}/api/summary`, () =>
        HttpResponse.json({ ...summary, totalExpenses: 0, byCategory: [] }),
      ),
    )
    renderApp()
    expect(await screen.findByText('Nenhum lançamento neste mês.')).toBeInTheDocument()
    expect(screen.getByText('Nenhum gasto neste mês.')).toBeInTheDocument()
  })

  it('TRX-05: excluir remove o item e recarrega o resumo', async () => {
    let current = [...transactions]
    let summaryCalls = 0
    server.use(
      http.get(`${API}/api/transactions`, () => HttpResponse.json(current)),
      http.get(`${API}/api/summary`, () => {
        summaryCalls += 1
        return HttpResponse.json(summary)
      }),
      http.delete(`${API}/api/transactions/:id`, ({ params }) => {
        current = current.filter((t) => t.id !== params.id)
        return new HttpResponse(null, { status: 204 })
      }),
    )
    renderApp()

    await userEvent.click(await screen.findByRole('button', { name: 'Excluir Mercado' }))
    expect(await screen.findByText('Site')).toBeInTheDocument()
    await expect.poll(() => screen.queryByText('Mercado')).toBeNull()
    expect(summaryCalls).toBe(2)
  })

  it.each([404, 500])('TRX-05: falha %i ao excluir mostra erro e mantém o item', async (status) => {
    server.use(
      http.delete(`${API}/api/transactions/:id`, () =>
        HttpResponse.json({ status, detail: 'erro' }, { status }),
      ),
    )
    renderApp()

    await userEvent.click(await screen.findByRole('button', { name: 'Excluir Mercado' }))
    expect(
      await screen.findByText('Não foi possível excluir o lançamento. Tente de novo.'),
    ).toBeInTheDocument()
    expect(screen.getByText('Mercado')).toBeInTheDocument()
  })
})

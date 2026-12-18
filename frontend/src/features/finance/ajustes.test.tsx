import { screen, within } from '@testing-library/react'
import { HttpResponse, http } from 'msw'
import { describe, expect, it } from 'vitest'
import { renderApp } from '../../test/render'
import { API, server, transactions } from '../../test/server'

describe('ajustes de nome, menu, categorias e lista', () => {
  it('AJU-01: painel mostra o nome Spendy', async () => {
    renderApp()
    expect(await screen.findByText('Spendy')).toBeInTheDocument()
    expect(screen.queryByText('Gastos')).toBeNull()
  })

  it('AJU-01: tela de login mostra o nome Spendy', async () => {
    renderApp({ loggedIn: false })
    expect(await screen.findByRole('heading', { name: 'Spendy' })).toBeInTheDocument()
  })

  it('AJU-02: botão do menu se chama "Novo", sem o +', async () => {
    renderApp()
    const button = await screen.findByRole('button', { name: /Novo/ })
    expect(button).toHaveTextContent(/^Novo ▾$/)
  })

  it('AJU-03: categorias em ordem alfabética, ignorando acentos', async () => {
    renderApp()
    const form = await screen.findByRole('form', { name: 'Novo gasto' })
    const select = within(form).getByLabelText('Categoria')
    await within(select).findByRole('option', { name: 'Comida' })
    const names = within(select)
      .getAllByRole('option')
      .slice(1)
      .map((o) => o.textContent)
    expect(names).toEqual(['Comida', 'Educação', 'Pet', 'Transporte'])
  })

  it('AJU-04: lançamentos agrupados por dia com o dia como subtítulo', async () => {
    const sameDay = { ...transactions[0], id: 't3', description: 'Padaria', amount: 20 }
    server.use(
      http.get(`${API}/api/transactions`, () =>
        HttpResponse.json([transactions[0], sameDay, transactions[1]]),
      ),
    )
    renderApp()
    const list = await screen.findByRole('region', { name: 'Lançamentos' })
    await within(list).findByText('Padaria')

    const groups = within(list).getAllByRole('group')
    expect(groups.map((g) => g.getAttribute('aria-label'))).toEqual([
      'Domingo, 20 de dezembro',
      'Quinta-feira, 3 de dezembro',
    ])
    expect(
      within(groups[0])
        .getAllByRole('listitem')
        .map((li) => li.textContent),
    ).toEqual([expect.stringContaining('Mercado'), expect.stringContaining('Padaria')])
    expect(within(groups[1]).getByRole('listitem')).toHaveTextContent('Site')
    expect(within(list).queryByText('20/12')).toBeNull()
  })
})

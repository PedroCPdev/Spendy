import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { HttpResponse, http } from 'msw'
import { describe, expect, it } from 'vitest'
import { renderApp } from '../../test/render'
import { API, categories, problem, server } from '../../test/server'

async function openCategoryTab() {
  await userEvent.click(await screen.findByRole('tab', { name: 'Categoria' }))
  return screen.getByRole('form', { name: 'Nova categoria' })
}

describe('categorias personalizadas', () => {
  it('CAT-01: cria categoria com cor e ela aparece na seleção do gasto', async () => {
    let current = [...categories]
    let body: unknown
    server.use(
      http.get(`${API}/api/categories`, () => HttpResponse.json(current)),
      http.post(`${API}/api/categories`, async ({ request }) => {
        body = await request.json()
        const created = { id: 'c-academia', custom: true, ...(body as object) }
        current = [...current, created as (typeof current)[number]]
        return HttpResponse.json(created, { status: 201 })
      }),
    )
    renderApp()
    const form = await openCategoryTab()

    await userEvent.type(within(form).getByLabelText('Nome'), 'Academia')
    await userEvent.click(within(form).getByRole('button', { name: 'Cor #8b5cf6' }))
    await userEvent.click(within(form).getByRole('button', { name: 'Criar categoria' }))

    expect(await screen.findByText('Categoria "Academia" criada.')).toBeInTheDocument()
    expect(body).toEqual({ type: 'EXPENSE', name: 'Academia', color: '#8b5cf6' })
    const mine = screen.getByRole('region', { name: 'Minhas categorias' })
    expect(await within(mine).findByText('Academia')).toBeInTheDocument()

    await userEvent.click(screen.getByRole('tab', { name: 'Gasto' }))
    const select = within(screen.getByRole('form', { name: 'Novo gasto' })).getByLabelText(
      'Categoria',
    )
    expect(within(select).getByRole('option', { name: 'Academia' })).toBeInTheDocument()
  })

  it('CAT-02: nome repetido mostra o erro da API no campo', async () => {
    server.use(
      http.post(`${API}/api/categories`, () =>
        problem(400, 'Dados inválidos', { name: 'Já existe uma categoria com esse nome' }),
      ),
    )
    renderApp()
    const form = await openCategoryTab()

    await userEvent.type(within(form).getByLabelText('Nome'), 'Comida')
    await userEvent.click(within(form).getByRole('button', { name: 'Criar categoria' }))

    expect(
      await within(form).findByText('Já existe uma categoria com esse nome'),
    ).toBeInTheDocument()
  })

  it('CAT-03: nome vazio é barrado antes da API', async () => {
    let called = false
    server.use(
      http.post(`${API}/api/categories`, () => {
        called = true
        return HttpResponse.json({}, { status: 201 })
      }),
    )
    renderApp()
    const form = await openCategoryTab()

    await userEvent.click(within(form).getByRole('button', { name: 'Criar categoria' }))

    expect(await within(form).findByText('Informe o nome')).toBeInTheDocument()
    expect(called).toBe(false)
  })

  it('CAT-05: lista e gráfico usam a cor vinda da API', async () => {
    renderApp()
    const section = await screen.findByRole('region', { name: 'Gastos por categoria' })
    const bars = within(section).getAllByTestId('category-bar')
    expect(bars[1]).toHaveStyle({ backgroundColor: '#ff8800' })
  })

  it('CAT-06: seleção de entrada mostra só categorias de entrada', async () => {
    renderApp()
    await userEvent.click(await screen.findByRole('tab', { name: 'Entrada' }))
    const select = within(screen.getByRole('form', { name: 'Nova entrada' })).getByLabelText(
      'Categoria',
    )
    expect(await within(select).findByRole('option', { name: 'Freelance' })).toBeInTheDocument()
    expect(within(select).queryByRole('option', { name: 'Pet' })).toBeNull()
  })

  it('CAT-08: "+ Nova categoria" no gasto e opção do dropdown abrem o formulário', async () => {
    renderApp()
    await userEvent.click(await screen.findByRole('button', { name: '+ Nova categoria' }))
    expect(screen.getByRole('form', { name: 'Nova categoria' })).toBeInTheDocument()

    await userEvent.click(screen.getByRole('tab', { name: 'Gasto' }))
    await userEvent.click(screen.getByRole('button', { name: /Novo/ }))
    await userEvent.click(screen.getByRole('menuitem', { name: /Categoria/ }))
    expect(screen.getByRole('tab', { name: 'Categoria' })).toHaveAttribute('aria-selected', 'true')
  })
})

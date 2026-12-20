import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { HttpResponse, http } from 'msw'
import { describe, expect, it } from 'vitest'
import { renderApp } from '../../test/render'
import { API, categories, problem, server, summary, transactions } from '../../test/server'

type CategoryDto = (typeof categories)[number]

/** Lista de categorias mutável: POST, PUT e DELETE alteram o que o próximo GET devolve. */
function categoryApi() {
  const state = { list: [...categories] as CategoryDto[], bodies: [] as unknown[] }
  server.use(
    http.get(`${API}/api/categories`, () => HttpResponse.json(state.list)),
    http.post(`${API}/api/categories`, async ({ request }) => {
      const body = (await request.json()) as Omit<CategoryDto, 'id' | 'custom'>
      state.bodies.push(body)
      const created = { ...body, id: `c-${body.name.toLowerCase()}`, custom: true }
      state.list = [...state.list, created]
      return HttpResponse.json(created, { status: 201 })
    }),
    http.put(`${API}/api/categories/:id`, async ({ request, params }) => {
      const body = (await request.json()) as { name: string; color: string }
      state.bodies.push(body)
      state.list = state.list.map((c) => (c.id === params.id ? { ...c, ...body } : c))
      return HttpResponse.json(state.list.find((c) => c.id === params.id))
    }),
    http.delete(`${API}/api/categories/:id`, ({ params }) => {
      state.bodies.push({ deleted: params.id })
      state.list = state.list.filter((c) => c.id !== params.id)
      return new HttpResponse(null, { status: 204 })
    }),
  )
  return state
}

async function openCategoryTab() {
  await userEvent.click(await screen.findByRole('tab', { name: 'Categoria' }))
  return screen.getByRole('region', { name: 'Minhas categorias' })
}

describe('editar e excluir categoria', () => {
  it('CAT-09: edita nome e cor numa caixa e a lista atualiza', async () => {
    const api = categoryApi()
    renderApp()
    const mine = await openCategoryTab()

    await userEvent.click(within(mine).getByRole('button', { name: 'Editar Pet' }))
    const dialog = screen.getByRole('dialog', { name: 'Editar categoria' })
    const name = within(dialog).getByLabelText('Nome')
    expect(name).toHaveValue('Pet')
    expect(within(dialog).queryByText('Tipo')).toBeNull()

    await userEvent.clear(name)
    await userEvent.type(name, 'Cachorro')
    await userEvent.click(within(dialog).getByRole('button', { name: 'Cor #9caf78' }))
    await userEvent.click(within(dialog).getByRole('button', { name: 'Salvar alterações' }))

    await waitFor(() => expect(screen.queryByRole('dialog')).toBeNull())
    expect(api.bodies).toEqual([{ name: 'Cachorro', color: '#9caf78' }])
    expect(await within(mine).findByText('Cachorro')).toBeInTheDocument()
  })

  it('CAT-10: nome repetido mostra o erro da API dentro da caixa', async () => {
    server.use(
      http.put(`${API}/api/categories/:id`, () =>
        problem(400, 'Dados inválidos', { name: 'Já existe uma categoria com esse nome' }),
      ),
    )
    renderApp()
    const mine = await openCategoryTab()
    await userEvent.click(within(mine).getByRole('button', { name: 'Editar Pet' }))
    const dialog = screen.getByRole('dialog', { name: 'Editar categoria' })

    await userEvent.click(within(dialog).getByRole('button', { name: 'Salvar alterações' }))

    expect(
      await within(dialog).findByText('Já existe uma categoria com esse nome'),
    ).toBeInTheDocument()
    expect(screen.getByRole('dialog')).toBeInTheDocument()
  })

  it('CAT-11: confirma a exclusão avisando que os lançamentos vão para Outros', async () => {
    const api = categoryApi()
    renderApp()
    const mine = await openCategoryTab()

    await userEvent.click(within(mine).getByRole('button', { name: 'Excluir Pet' }))
    const dialog = screen.getByRole('dialog', { name: 'Excluir categoria' })
    expect(dialog).toHaveTextContent('Os lançamentos dela passam para a categoria "Outros".')
    expect(api.bodies).toEqual([])

    await userEvent.click(within(dialog).getByRole('button', { name: 'Excluir' }))

    await waitFor(() => expect(screen.queryByRole('dialog')).toBeNull())
    expect(api.bodies).toEqual([{ deleted: 'c-pet' }])
    expect(await within(mine).findByText('Você ainda não criou categorias.')).toBeInTheDocument()
  })

  it('CAT-11: falha ao excluir mantém a caixa aberta com o erro', async () => {
    server.use(http.delete(`${API}/api/categories/:id`, () => problem(500, 'Erro')))
    renderApp()
    const mine = await openCategoryTab()
    await userEvent.click(within(mine).getByRole('button', { name: 'Excluir Pet' }))
    const dialog = screen.getByRole('dialog', { name: 'Excluir categoria' })

    await userEvent.click(within(dialog).getByRole('button', { name: 'Excluir' }))

    expect(
      await within(dialog).findByText('Não foi possível excluir a categoria. Tente de novo.'),
    ).toBeInTheDocument()
  })
})

describe('editar lançamento', () => {
  it('TRX-08: edita valor e categoria numa caixa e o painel recarrega', async () => {
    let body: unknown
    let total = summary.totalExpenses
    server.use(
      http.put(`${API}/api/transactions/:id`, async ({ request, params }) => {
        body = { id: params.id, ...((await request.json()) as object) }
        total = 450.9
        return HttpResponse.json({ ...transactions[0], amount: 350.9 })
      }),
      http.get(`${API}/api/summary`, () => HttpResponse.json({ ...summary, totalExpenses: total })),
    )
    renderApp()

    await userEvent.click(await screen.findByRole('button', { name: 'Editar Mercado' }))
    const dialog = screen.getByRole('dialog', { name: 'Editar gasto' })
    expect(within(dialog).getByLabelText('Descrição')).toHaveValue('Mercado')
    expect(within(dialog).getByLabelText('Categoria')).toHaveValue('c-comida')
    const amount = within(dialog).getByLabelText('Valor (R$)')
    expect(amount).toHaveValue('300')

    await userEvent.clear(amount)
    await userEvent.type(amount, '350,90')
    await userEvent.selectOptions(within(dialog).getByLabelText('Categoria'), 'Transporte')
    await userEvent.click(within(dialog).getByRole('button', { name: 'Salvar alterações' }))

    await waitFor(() => expect(screen.queryByRole('dialog')).toBeNull())
    expect(body).toEqual({
      id: 't2',
      type: 'EXPENSE',
      categoryId: 'c-transporte',
      description: 'Mercado',
      amount: 350.9,
      date: '2026-12-20',
      recurring: false,
    })
    expect(await screen.findByText('R$ 450,90')).toBeInTheDocument()
  })

  it('TRX-09: valor zero é barrado e erro da API aparece dentro da caixa', async () => {
    let calls = 0
    server.use(
      http.put(`${API}/api/transactions/:id`, () => {
        calls += 1
        return problem(400, 'Dados inválidos', { categoryId: 'Categoria inválida' })
      }),
    )
    renderApp()
    await userEvent.click(await screen.findByRole('button', { name: 'Editar Site' }))
    const dialog = screen.getByRole('dialog', { name: 'Editar entrada' })
    const amount = within(dialog).getByLabelText('Valor (R$)')

    await userEvent.clear(amount)
    await userEvent.type(amount, '0')
    await userEvent.click(within(dialog).getByRole('button', { name: 'Salvar alterações' }))
    expect(
      await within(dialog).findByText('Informe um valor maior que zero, com até 2 casas decimais'),
    ).toBeInTheDocument()
    expect(calls).toBe(0)

    await userEvent.clear(amount)
    await userEvent.type(amount, '10')
    await userEvent.click(within(dialog).getByRole('button', { name: 'Salvar alterações' }))
    expect(await within(dialog).findByText('Categoria inválida')).toBeInTheDocument()
    expect(calls).toBe(1)
  })
})

describe('criar categoria sem trocar de aba', () => {
  it('CAT-13: "+ Nova categoria" abre caixa, mantém o gasto digitado e seleciona a nova', async () => {
    const api = categoryApi()
    renderApp()
    const form = await screen.findByRole('form', { name: 'Novo gasto' })
    await userEvent.type(within(form).getByLabelText('Descrição'), 'Ração')
    await userEvent.type(within(form).getByLabelText('Valor (R$)'), '89,90')

    await userEvent.click(within(form).getByRole('button', { name: '+ Nova categoria' }))
    const dialog = screen.getByRole('dialog', { name: 'Nova categoria de gasto' })
    expect(within(dialog).queryByText('Tipo')).toBeNull()
    await userEvent.type(within(dialog).getByLabelText('Nome'), 'Veterinário')
    await userEvent.click(within(dialog).getByRole('button', { name: 'Criar categoria' }))

    await waitFor(() => expect(screen.queryByRole('dialog')).toBeNull())
    expect(api.bodies).toEqual([{ type: 'EXPENSE', name: 'Veterinário', color: '#c9707a' }])
    expect(screen.getByRole('tab', { name: 'Gasto' })).toHaveAttribute('aria-selected', 'true')
    expect(within(form).getByLabelText('Descrição')).toHaveValue('Ração')
    expect(within(form).getByLabelText('Valor (R$)')).toHaveValue('89,90')
    await waitFor(() =>
      expect(within(form).getByLabelText('Categoria')).toHaveValue('c-veterinário'),
    )
  })

  it('CAT-14: "Categoria" no dropdown abre a caixa sem trocar a aba', async () => {
    categoryApi()
    renderApp()
    const form = await screen.findByRole('form', { name: 'Novo gasto' })
    await userEvent.type(within(form).getByLabelText('Descrição'), 'Ração')

    await userEvent.click(screen.getByRole('button', { name: /Novo/ }))
    await userEvent.click(screen.getByRole('menuitem', { name: /Categoria/ }))
    const dialog = screen.getByRole('dialog', { name: 'Nova categoria' })
    await userEvent.click(within(dialog).getByLabelText('Entrada'))
    await userEvent.type(within(dialog).getByLabelText('Nome'), 'Bônus')
    await userEvent.click(within(dialog).getByRole('button', { name: 'Criar categoria' }))

    expect(await screen.findByText('Categoria "Bônus" criada.')).toBeInTheDocument()
    expect(screen.queryByRole('dialog')).toBeNull()
    expect(screen.getByRole('tab', { name: 'Gasto' })).toHaveAttribute('aria-selected', 'true')
    expect(within(form).getByLabelText('Descrição')).toHaveValue('Ração')
  })
})

describe('caixas', () => {
  it('UI-01: Esc, Cancelar e clique fora fecham sem salvar', async () => {
    const api = categoryApi()
    renderApp()
    const mine = await openCategoryTab()

    await userEvent.click(within(mine).getByRole('button', { name: 'Editar Pet' }))
    await userEvent.keyboard('{Escape}')
    expect(screen.queryByRole('dialog')).toBeNull()

    await userEvent.click(within(mine).getByRole('button', { name: 'Editar Pet' }))
    await userEvent.click(screen.getByRole('button', { name: 'Cancelar' }))
    expect(screen.queryByRole('dialog')).toBeNull()

    await userEvent.click(within(mine).getByRole('button', { name: 'Excluir Pet' }))
    const overlay = screen.getByRole('dialog').parentElement as HTMLElement
    await userEvent.click(overlay)
    expect(screen.queryByRole('dialog')).toBeNull()
    expect(api.bodies).toEqual([])
  })

  it('UI-01: Esc na caixa de categoria aberta dentro da edição fecha só ela', async () => {
    renderApp()
    await userEvent.click(await screen.findByRole('button', { name: 'Editar Mercado' }))
    const outer = screen.getByRole('dialog', { name: 'Editar gasto' })
    await userEvent.click(within(outer).getByRole('button', { name: '+ Nova categoria' }))
    expect(screen.getByRole('dialog', { name: 'Nova categoria de gasto' })).toBeInTheDocument()

    await userEvent.keyboard('{Escape}')

    expect(screen.queryByRole('dialog', { name: 'Nova categoria de gasto' })).toBeNull()
    expect(screen.getByRole('dialog', { name: 'Editar gasto' })).toBeInTheDocument()
  })
})

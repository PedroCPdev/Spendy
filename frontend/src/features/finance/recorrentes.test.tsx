import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { HttpResponse, http } from 'msw'
import { describe, expect, it } from 'vitest'
import { renderApp } from '../../test/render'
import { API, server, transactions } from '../../test/server'

/** "Mercado" vira recorrente; "Site" continua comum. */
function withRecurring() {
  const list = [
    { ...transactions[0], recurring: true },
    { ...transactions[1], recurring: false },
  ]
  server.use(http.get(`${API}/api/transactions`, () => HttpResponse.json(list)))
}

/** Guarda as URLs de exclusão para conferir o escopo enviado. */
function recordDeletes() {
  const urls: string[] = []
  server.use(
    http.delete(`${API}/api/transactions/:id`, ({ request }) => {
      urls.push(new URL(request.url).pathname + new URL(request.url).search)
      return new HttpResponse(null, { status: 204 })
    }),
  )
  return urls
}

function item(description: string) {
  return screen.getByText(description).closest('li') as HTMLElement
}

describe('lançamentos recorrentes', () => {
  it('REC-12: selo "Recorrente" aparece só no lançamento recorrente', async () => {
    withRecurring()
    renderApp()

    await screen.findByText('Mercado')
    expect(within(item('Mercado')).getByText('Recorrente')).toBeInTheDocument()
    expect(within(item('Site')).queryByText('Recorrente')).toBeNull()
  })

  it('REC-13: gasto criado com "Repetir todo mês" envia recurring true', async () => {
    let body: unknown
    server.use(
      http.post(`${API}/api/transactions`, async ({ request }) => {
        body = await request.json()
        return HttpResponse.json({ ...transactions[0], recurring: true }, { status: 201 })
      }),
    )
    renderApp()

    const form = await screen.findByRole('form', { name: 'Novo gasto' })
    await userEvent.type(within(form).getByLabelText('Descrição'), 'Aluguel')
    await userEvent.type(within(form).getByLabelText('Valor (R$)'), '1000')
    await userEvent.selectOptions(within(form).getByLabelText('Categoria'), 'Comida')
    await userEvent.click(within(form).getByLabelText('Repetir todo mês'))
    await userEvent.click(within(form).getByRole('button', { name: 'Adicionar gasto' }))

    expect(await screen.findByText('Gasto adicionado.')).toBeInTheDocument()
    expect(body).toMatchObject({ description: 'Aluguel', recurring: true })
    expect(within(form).getByLabelText('Repetir todo mês')).not.toBeChecked()
  })

  it('REC-13: formulário de entrada também tem "Repetir todo mês", desmarcado', async () => {
    renderApp()

    await userEvent.click(await screen.findByRole('tab', { name: 'Entrada' }))
    const form = screen.getByRole('form', { name: 'Nova entrada' })
    expect(within(form).getByLabelText('Repetir todo mês')).not.toBeChecked()
  })

  it('REC-13: edição de recorrente vem marcada e desmarcar envia recurring false', async () => {
    withRecurring()
    let body: unknown
    server.use(
      http.put(`${API}/api/transactions/:id`, async ({ request }) => {
        body = await request.json()
        return HttpResponse.json({ ...transactions[0], recurring: false })
      }),
    )
    renderApp()

    await userEvent.click(await screen.findByRole('button', { name: 'Editar Mercado' }))
    const dialog = screen.getByRole('dialog', { name: 'Editar gasto' })
    const box = within(dialog).getByLabelText('Repetir todo mês')
    expect(box).toBeChecked()
    expect(dialog).toHaveTextContent('Mudanças valem para este mês e os próximos.')

    await userEvent.click(box)
    await userEvent.click(within(dialog).getByRole('button', { name: 'Salvar alterações' }))

    await waitFor(() => expect(screen.queryByRole('dialog')).toBeNull())
    expect(body).toMatchObject({ recurring: false })
  })

  it('REC-14: excluir recorrente pergunta o alcance e "Só este mês" envia scope=ONE', async () => {
    withRecurring()
    const urls = recordDeletes()
    renderApp()

    await userEvent.click(await screen.findByRole('button', { name: 'Excluir Mercado' }))
    const dialog = screen.getByRole('dialog', { name: 'Excluir lançamento recorrente' })
    await userEvent.click(within(dialog).getByRole('button', { name: 'Só este mês' }))

    await waitFor(() => expect(urls).toEqual(['/api/transactions/t2?scope=ONE']))
    expect(screen.queryByRole('dialog')).toBeNull()
  })

  it('REC-14: "Este e os próximos" envia scope=FOLLOWING', async () => {
    withRecurring()
    const urls = recordDeletes()
    renderApp()

    await userEvent.click(await screen.findByRole('button', { name: 'Excluir Mercado' }))
    const dialog = screen.getByRole('dialog', { name: 'Excluir lançamento recorrente' })
    await userEvent.click(within(dialog).getByRole('button', { name: 'Este e os próximos' }))

    await waitFor(() => expect(urls).toEqual(['/api/transactions/t2?scope=FOLLOWING']))
  })

  it('REC-14: lançamento comum exclui direto, sem caixa nem escopo', async () => {
    withRecurring()
    const urls = recordDeletes()
    renderApp()

    await userEvent.click(await screen.findByRole('button', { name: 'Excluir Site' }))

    await waitFor(() => expect(urls).toEqual(['/api/transactions/t1']))
    expect(screen.queryByRole('dialog')).toBeNull()
  })
})

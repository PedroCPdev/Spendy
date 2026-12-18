import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { HttpResponse, http } from 'msw'
import { describe, expect, it } from 'vitest'
import { renderApp } from '../../test/render'
import { API, problem, server, user } from '../../test/server'
import { getToken } from './session'

describe('login e cadastro', () => {
  it('AUTH-06: sem token mostra a tela de login', async () => {
    renderApp({ loggedIn: false })
    expect(await screen.findByRole('button', { name: 'Entrar' })).toBeInTheDocument()
  })

  it('AUTH-06: login certo guarda o token e abre o painel', async () => {
    server.use(
      http.post(`${API}/api/auth/login`, () => HttpResponse.json({ token: 'novo-token', user })),
    )
    renderApp({ loggedIn: false })

    await userEvent.type(await screen.findByLabelText('E-mail'), 'pedro@mail.com')
    await userEvent.type(screen.getByLabelText('Senha'), 'senha1234')
    await userEvent.click(screen.getByRole('button', { name: 'Entrar' }))

    expect(await screen.findByText('Total gasto')).toBeInTheDocument()
    expect(getToken()).toBe('novo-token')
  })

  it('AUTH-03: login errado mostra a mensagem da API e não guarda token', async () => {
    server.use(http.post(`${API}/api/auth/login`, () => problem(401, 'E-mail ou senha inválidos')))
    renderApp({ loggedIn: false })

    await userEvent.type(await screen.findByLabelText('E-mail'), 'pedro@mail.com')
    await userEvent.type(screen.getByLabelText('Senha'), 'errada')
    await userEvent.click(screen.getByRole('button', { name: 'Entrar' }))

    expect(await screen.findByText('E-mail ou senha inválidos')).toBeInTheDocument()
    expect(getToken()).toBeNull()
  })

  it('AUTH-02: cadastro com e-mail existente mostra o erro', async () => {
    server.use(http.post(`${API}/api/auth/register`, () => problem(409, 'E-mail já cadastrado')))
    renderApp({ route: '/cadastro', loggedIn: false })

    await userEvent.type(await screen.findByLabelText('Nome'), 'Pedro')
    await userEvent.type(screen.getByLabelText('E-mail'), 'pedro@mail.com')
    await userEvent.type(screen.getByLabelText('Senha'), 'senha1234')
    await userEvent.click(screen.getByRole('button', { name: 'Criar conta' }))

    expect(await screen.findByText('E-mail já cadastrado')).toBeInTheDocument()
  })

  it('AUTH-01: cadastro valida senha curta antes de chamar a API', async () => {
    renderApp({ route: '/cadastro', loggedIn: false })

    await userEvent.type(await screen.findByLabelText('Nome'), 'Pedro')
    await userEvent.type(screen.getByLabelText('E-mail'), 'pedro@mail.com')
    await userEvent.type(screen.getByLabelText('Senha'), '123')
    await userEvent.click(screen.getByRole('button', { name: 'Criar conta' }))

    expect(
      await screen.findByText('A senha precisa ter pelo menos 8 caracteres'),
    ).toBeInTheDocument()
  })

  it('AUTH-06: sair apaga o token e volta ao login', async () => {
    renderApp()
    await userEvent.click(await screen.findByRole('button', { name: 'Sair' }))

    expect(await screen.findByRole('button', { name: 'Entrar' })).toBeInTheDocument()
    expect(getToken()).toBeNull()
  })

  it('SEC-04: sair pede à API para revogar o token atual', async () => {
    let revokedWith: string | null = null
    server.use(
      http.post(`${API}/api/me/logout`, ({ request }) => {
        revokedWith = request.headers.get('Authorization')
        return new HttpResponse(null, { status: 204 })
      }),
    )
    renderApp()
    await userEvent.click(await screen.findByRole('button', { name: 'Sair' }))

    await waitFor(() => expect(revokedWith).toMatch(/^Bearer .+/))
    expect(getToken()).toBeNull()
  })

  it('AUTH-06: token expirado (401) volta ao login', async () => {
    server.use(http.get(`${API}/api/summary`, () => problem(401, 'expirado')))
    renderApp()

    expect(await screen.findByRole('button', { name: 'Entrar' })).toBeInTheDocument()
    expect(getToken()).toBeNull()
  })
})

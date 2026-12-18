import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { renderApp } from '../../test/render'

const panel = () => screen.getByRole('complementary', { name: 'Painel de lançamentos' })

async function openExpense() {
  renderApp()
  await screen.findByText('Total gasto')
  await userEvent.click(screen.getByRole('button', { name: /Novo/ }))
  await userEvent.click(screen.getByRole('menuitem', { name: /Gasto/ }))
  expect(panel()).toHaveClass('fixed')
}

describe('celular', () => {
  it('MOB-01: "+ Novo" abre o painel como folha; o fundo escuro fecha', async () => {
    await openExpense()
    await userEvent.click(screen.getByTestId('sheet-backdrop'))
    expect(panel()).toHaveClass('hidden')
    expect(screen.queryByTestId('sheet-backdrop')).toBeNull()
  })

  it('MOB-01: Esc fecha a folha', async () => {
    await openExpense()
    await userEvent.type(screen.getByLabelText('Descrição'), '{Escape}')
    expect(panel()).toHaveClass('hidden')
  })

  it('MOB-01: no desktop o painel continua como coluna lateral', async () => {
    renderApp()
    await screen.findByText('Total gasto')
    expect(panel()).toHaveClass('lg:static', 'lg:block', 'lg:w-80')
  })

  it('MOB-02: campos usam 16px no celular e 14px a partir de sm', async () => {
    await openExpense()
    expect(screen.getByLabelText('Descrição')).toHaveClass('text-base', 'sm:text-sm')
  })

  it('MOB-03: menu "+ Novo" abre para a direita no celular e para a esquerda no desktop', async () => {
    renderApp()
    await screen.findByText('Total gasto')
    await userEvent.click(screen.getByRole('button', { name: /Novo/ }))
    expect(screen.getByRole('menu')).toHaveClass('left-0', 'sm:right-0', 'sm:left-auto')
  })
})

/// <reference types="node" />
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { HttpResponse, http } from 'msw'
import { describe, expect, it } from 'vitest'
import { renderApp } from '../../test/render'
import { API, server, summary } from '../../test/server'

/** O Vitest não processa CSS (css: false); lê o arquivo direto, a partir de frontend/. */
const css = readFileSync(join(process.cwd(), 'src/index.css'), 'utf8')

describe('gráfico por categoria e animações', () => {
  it('GRA-01: rosca tem uma fatia por categoria, na cor dela e no tamanho do valor', async () => {
    renderApp()
    const section = await screen.findByRole('region', { name: 'Gastos por categoria' })
    within(section).getByRole('img', { name: 'Gráfico de gastos por categoria' })
    const slices = within(section).getAllByTestId('category-slice')
    expect(slices.map((s) => s.getAttribute('stroke'))).toEqual(['#f97316', '#ff8800'])
    const [comida, pet] = slices.map((s) => parseFloat(s.getAttribute('stroke-dasharray')!))
    expect(comida / pet).toBeCloseTo(3)
    expect(parseFloat(slices[1].getAttribute('stroke-dashoffset')!)).toBeCloseTo(-comida)
    expect(section).toHaveTextContent('TotalR$ 400,00')
  })

  it('GRA-01: sem gastos no mês não desenha a rosca', async () => {
    server.use(
      http.get(`${API}/api/summary`, () => HttpResponse.json({ ...summary, byCategory: [] })),
    )
    renderApp()
    expect(await screen.findByText('Nenhum gasto neste mês.')).toBeInTheDocument()
    expect(screen.queryByRole('img', { name: 'Gráfico de gastos por categoria' })).toBeNull()
  })

  it('GRA-02: botões afundam ao clicar e a animação some com movimento reduzido', () => {
    expect(css).toMatch(/button:not\(:disabled\):active\s*{\s*transform: scale\(0\.96\)/)
    expect(css).toMatch(/prefers-reduced-motion: reduce/)
  })

  it('GRA-03: botão Novo tem sombra e o menu abre com animação', async () => {
    renderApp()
    const button = await screen.findByRole('button', { name: /Novo/ })
    expect(button).toHaveClass('shadow-sm', 'active:shadow-none')
    button.click()
    expect(await screen.findByRole('menu')).toHaveClass('animate-pop-in')
  })

  it('GRA-04: mouse sobre a fatia mostra categoria, valor e porcentagem no centro', async () => {
    renderApp()
    const section = await screen.findByRole('region', { name: 'Gastos por categoria' })
    const center = within(section).getByTestId('donut-center')
    const [comida, pet] = within(section).getAllByTestId('category-slice')
    await userEvent.hover(pet)
    expect(center).toHaveTextContent('PetR$ 100,0025%')
    expect(comida).toHaveAttribute('opacity', '0.35')
    await userEvent.unhover(pet)
    expect(center).toHaveTextContent('TotalR$ 400,00')
    expect(comida).toHaveAttribute('opacity', '1')
  })

  it('GRA-04: no toque, a fatia fica marcada até tocar fora da rosca', async () => {
    renderApp()
    const section = await screen.findByRole('region', { name: 'Gastos por categoria' })
    const center = within(section).getByTestId('donut-center')
    const pet = within(section).getAllByTestId('category-slice')[1]
    await userEvent.pointer({ keys: '[TouchA]', target: pet })
    expect(center).toHaveTextContent('PetR$ 100,0025%')
    await userEvent.pointer({ keys: '[TouchA]', target: within(section).getByRole('heading') })
    expect(center).toHaveTextContent('TotalR$ 400,00')
  })

  it('GRA-05: tudo que responde a clique mostra a mãozinha; desabilitado mostra bloqueio', () => {
    expect(css).toMatch(
      /button:not\(:disabled\),\s*select:not\(:disabled\),[^{]*{\s*cursor: pointer/,
    )
    expect(css).toMatch(/:disabled\s*{\s*cursor: not-allowed/)
  })
})

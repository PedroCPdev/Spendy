import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { ThemeToggle } from './ThemeToggle'

const html = () => document.documentElement

function mockSystem(dark: boolean) {
  vi.stubGlobal(
    'matchMedia',
    vi.fn(() => ({ matches: dark })),
  )
}

describe('modo escuro', () => {
  afterEach(() => {
    vi.unstubAllGlobals()
    html().classList.remove('dark')
  })

  it('TEMA-01: botão liga e desliga o modo escuro na página', async () => {
    mockSystem(false)
    render(<ThemeToggle />)
    const button = screen.getByRole('button', { name: 'Modo escuro' })
    expect(button).toHaveAttribute('aria-pressed', 'false')

    await userEvent.click(button)
    expect(html()).toHaveClass('dark')
    expect(button).toHaveAttribute('aria-pressed', 'true')

    await userEvent.click(button)
    expect(html()).not.toHaveClass('dark')
  })

  it('TEMA-02: a escolha fica salva e vale na próxima visita', async () => {
    mockSystem(false)
    const { unmount } = render(<ThemeToggle />)
    await userEvent.click(screen.getByRole('button', { name: 'Modo escuro' }))
    expect(localStorage.getItem('spendy.theme')).toBe('dark')
    unmount()

    render(<ThemeToggle />)
    expect(screen.getByRole('button', { name: 'Modo escuro' })).toHaveAttribute(
      'aria-pressed',
      'true',
    )
  })

  it('TEMA-03: sem escolha salva, segue o tema do sistema', () => {
    mockSystem(true)
    render(<ThemeToggle />)
    expect(screen.getByRole('button', { name: 'Modo escuro' })).toHaveAttribute(
      'aria-pressed',
      'true',
    )
  })
})

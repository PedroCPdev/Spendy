import { QueryClientProvider } from '@tanstack/react-query'
import { render } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { App } from '../App'
import { AuthProvider } from '../features/auth/AuthProvider'
import { saveToken } from '../features/auth/session'
import { createQueryClient } from '../queryClient'

export function renderApp({ route = '/', loggedIn = true } = {}) {
  if (loggedIn) saveToken('token-de-teste')
  return render(
    <QueryClientProvider client={createQueryClient(0)}>
      <MemoryRouter initialEntries={[route]}>
        <AuthProvider>
          <App />
        </AuthProvider>
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

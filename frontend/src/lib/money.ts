const brl = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' })

export function formatMoney(value: number): string {
  return brl.format(value)
}

/** Mês no formato da API: YYYY-MM. */
export function currentMonth(today = new Date()): string {
  return `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, '0')}`
}

export function shiftMonth(month: string, delta: number): string {
  const [year, m] = month.split('-').map(Number)
  return currentMonth(new Date(year, m - 1 + delta, 1))
}

export function monthLabel(month: string): string {
  const [year, m] = month.split('-').map(Number)
  const label = new Date(year, m - 1, 1).toLocaleDateString('pt-BR', {
    month: 'long',
    year: 'numeric',
  })
  return label.charAt(0).toUpperCase() + label.slice(1)
}

export function todayIso(today = new Date()): string {
  return `${currentMonth(today)}-${String(today.getDate()).padStart(2, '0')}`
}

/** "2026-12-05" → "Sábado, 5 de dezembro". */
export function dayLabel(iso: string): string {
  const [year, m, d] = iso.split('-').map(Number)
  const label = new Date(year, m - 1, d).toLocaleDateString('pt-BR', {
    weekday: 'long',
    day: 'numeric',
    month: 'long',
  })
  return label.charAt(0).toUpperCase() + label.slice(1)
}

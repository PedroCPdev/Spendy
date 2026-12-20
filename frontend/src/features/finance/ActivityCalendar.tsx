import { useEffect, useRef, useState } from 'react'
import { dayLabel, formatMoney } from '../../lib/money'
import type { Transaction } from './api'

const LEVELS = ['bg-slate-100', 'bg-blue-200', 'bg-blue-400', 'bg-blue-600', 'bg-blue-800']
/** Número do dia legível sobre cada tom: os azuis pastel levam texto escuro, só o mais forte leva branco. */
const LEVEL_TEXT = [
  'text-slate-700',
  'text-blue-900',
  'text-blue-900',
  'text-blue-900',
  'text-white',
]
const WEEKDAYS = ['Dom', 'Seg', 'Ter', 'Qua', 'Qui', 'Sex', 'Sáb']

type Day = { date: string; day: number; count: number; spent: number; level: number }
type Cell = { kind: 'day'; day: Day } | { kind: 'outside'; key: string; day: number }

/** Dias do mês com quantidade de lançamentos, gasto e tom (0 a 4). */
function buildDays(month: string, items: Transaction[]): Day[] {
  const [year, m] = month.split('-').map(Number)
  const length = new Date(year, m, 0).getDate()
  const days = Array.from({ length }, (_, i) => ({
    date: `${month}-${String(i + 1).padStart(2, '0')}`,
    day: i + 1,
    count: 0,
    spent: 0,
    level: 0,
  }))
  const byDate = new Map(days.map((d) => [d.date, d]))
  for (const t of items) {
    const day = byDate.get(t.date)
    if (!day) continue
    day.count += 1
    if (t.type === 'EXPENSE') day.spent += t.amount
  }
  // Tons relativos ao dia de maior gasto: qualquer gasto já ganha o tom mais claro.
  const max = Math.max(0, ...days.map((d) => d.spent))
  for (const d of days) if (d.spent > 0) d.level = Math.max(1, Math.ceil((d.spent / max) * 4))
  return days
}

/** Completa as semanas de domingo a sábado com os dias do mês anterior e do seguinte. */
function buildCells(month: string, days: Day[]): Cell[] {
  const [year, m] = month.split('-').map(Number)
  const before = new Date(year, m - 1, 1).getDay()
  const previousLength = new Date(year, m - 1, 0).getDate()
  const after = (7 - ((before + days.length) % 7)) % 7
  return [
    ...Array.from({ length: before }, (_, i): Cell => {
      const day = previousLength - before + 1 + i
      return { kind: 'outside', key: `prev-${day}`, day }
    }),
    ...days.map((day): Cell => ({ kind: 'day', day })),
    ...Array.from({ length: after }, (_, i): Cell => ({
      kind: 'outside',
      key: `next-${i + 1}`,
      day: i + 1,
    })),
  ]
}

function countLabel(count: number): string {
  if (count === 0) return 'Nenhum lançamento'
  return count === 1 ? '1 lançamento' : `${count} lançamentos`
}

function detailLabel(day: Day): string {
  if (day.spent > 0) return `${countLabel(day.count)} · ${formatMoney(day.spent)} gastos`
  return day.count > 0 ? `${countLabel(day.count)} · sem gastos` : countLabel(day.count)
}

/** Dica acima do dia; nas colunas da borda, alinha pela borda para não sair do cartão. */
function tooltipAlign(column: number): string {
  if (column === 0) return 'left-0'
  if (column === 6) return 'right-0'
  return 'left-1/2 -translate-x-1/2'
}

/**
 * Calendário do mês: quadrado mais azul conforme o gasto do dia. Mouse, foco ou toque num dia mostra
 * a dica com o número de lançamentos. Como na rosca, o toque manda pointerleave quando o dedo sai da
 * tela; por isso só o mouse limpa ao sair, e no toque a dica some ao tocar fora do calendário.
 */
export function ActivityCalendar({ month, items }: { month: string; items: Transaction[] }) {
  const days = buildDays(month, items)
  const cells = buildCells(month, days)
  const [activeDate, setActiveDate] = useState<string | null>(null)
  const box = useRef<HTMLDivElement>(null)

  useEffect(() => {
    if (!activeDate) return
    const clear = (event: PointerEvent) => {
      if (!box.current?.contains(event.target as Node)) setActiveDate(null)
    }
    document.addEventListener('pointerdown', clear)
    return () => document.removeEventListener('pointerdown', clear)
  }, [activeDate])

  return (
    <section aria-labelledby="calendar" className="rounded-xl border border-slate-200 bg-card p-5">
      <h2 id="calendar" className="text-sm font-semibold text-slate-900">
        Calendário de gastos
      </h2>
      <div ref={box} className="mt-4 grid grid-cols-7 gap-1 sm:gap-1.5">
        {WEEKDAYS.map((label) => (
          <span key={label} aria-hidden="true" className="pb-1 text-center text-xs text-slate-500">
            {label}
          </span>
        ))}
        {cells.map((cell, index) => {
          const column = index % 7
          if (cell.kind === 'outside') {
            return (
              <span
                key={cell.key}
                aria-hidden="true"
                data-testid="calendar-outside"
                className="flex h-9 items-center justify-center rounded-md bg-slate-50 text-xs text-slate-300 sm:h-11"
              >
                {cell.day}
              </span>
            )
          }
          const { day } = cell
          const active = day.date === activeDate
          return (
            <div key={day.date} className="relative">
              <button
                type="button"
                data-testid="calendar-day"
                data-date={day.date}
                data-level={day.level}
                aria-label={`${detailLabel(day)}, ${dayLabel(day.date)}`}
                onPointerEnter={() => setActiveDate(day.date)}
                onPointerLeave={(event) => {
                  if (event.pointerType === 'mouse') setActiveDate(null)
                }}
                onFocus={() => setActiveDate(day.date)}
                onBlur={() => setActiveDate(null)}
                className={`flex h-9 w-full items-center justify-center rounded-md text-xs font-medium tabular-nums transition-shadow sm:h-11 ${LEVELS[day.level]} ${LEVEL_TEXT[day.level]} ${active ? 'ring-2 ring-slate-900/40 ring-offset-1' : ''}`}
              >
                {day.day}
              </button>
              {active && (
                <div
                  role="tooltip"
                  className={`pointer-events-none absolute bottom-full z-10 mb-1.5 animate-fade-in rounded-md bg-slate-900 px-2.5 py-1.5 text-xs whitespace-nowrap text-slate-50 shadow-lg ${tooltipAlign(column)}`}
                >
                  <span className="block font-medium">{detailLabel(day)}</span>
                  <span className="block text-slate-300">{dayLabel(day.date)}</span>
                </div>
              )}
            </div>
          )
        })}
      </div>
      <div className="mt-3 flex items-center justify-end gap-1 text-[11px] text-slate-500">
        <span className="mr-1">Menos</span>
        {LEVELS.map((color) => (
          <span key={color} className={`size-3 rounded-sm ${color}`} />
        ))}
        <span className="ml-1">Mais</span>
      </div>
    </section>
  )
}

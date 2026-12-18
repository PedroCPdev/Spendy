import { useEffect, useRef, useState } from 'react'
import { dayLabel, formatMoney } from '../../lib/money'
import type { Transaction } from './api'

/** Lado do quadrado (28px) mais o espaço entre eles (4px), para posicionar a dica. */
const STEP = 32
const CELL = 28
const LEVELS = ['bg-slate-100', 'bg-blue-200', 'bg-blue-400', 'bg-blue-600', 'bg-blue-800']
const WEEKDAYS = ['', 'Seg', '', 'Qua', '', 'Sex', '']

type Day = { date: string; row: number; col: number; count: number; spent: number; level: number }

/** Monta os dias do mês em colunas de semana (domingo a sábado), como o gráfico do GitHub. */
function buildDays(month: string, items: Transaction[]): Day[] {
  const [year, m] = month.split('-').map(Number)
  const firstWeekday = new Date(year, m - 1, 1).getDay()
  const length = new Date(year, m, 0).getDate()
  const days = Array.from({ length }, (_, i) => {
    const slot = firstWeekday + i
    const date = `${month}-${String(i + 1).padStart(2, '0')}`
    return {
      date,
      row: (slot % 7) + 1,
      col: Math.floor(slot / 7) + 1,
      count: 0,
      spent: 0,
      level: 0,
    }
  })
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

function countLabel(count: number): string {
  if (count === 0) return 'Nenhum lançamento'
  return count === 1 ? '1 lançamento' : `${count} lançamentos`
}

function detailLabel(day: Day): string {
  if (day.spent > 0) return `${countLabel(day.count)} · ${formatMoney(day.spent)} gastos`
  return day.count > 0 ? `${countLabel(day.count)} · sem gastos` : countLabel(day.count)
}

/**
 * Calendário do mês: quadrado mais azul conforme o gasto do dia. Mouse, foco ou toque num dia mostra
 * a dica com o número de lançamentos. Como na rosca, o toque manda pointerleave quando o dedo sai da
 * tela; por isso só o mouse limpa ao sair, e no toque a dica some ao tocar fora do calendário.
 */
export function ActivityCalendar({ month, items }: { month: string; items: Transaction[] }) {
  const days = buildDays(month, items)
  const weeks = days.at(-1)!.col
  const [activeDate, setActiveDate] = useState<string | null>(null)
  const active = days.find((d) => d.date === activeDate)
  const box = useRef<HTMLDivElement>(null)

  useEffect(() => {
    if (!activeDate) return
    const clear = (event: PointerEvent) => {
      if (!box.current?.contains(event.target as Node)) setActiveDate(null)
    }
    document.addEventListener('pointerdown', clear)
    return () => document.removeEventListener('pointerdown', clear)
  }, [activeDate])

  // A dica abre para a direita nas primeiras semanas e para a esquerda nas últimas, para não sair do cartão.
  const opensRight = active ? active.col <= Math.ceil(weeks / 2) : true

  return (
    <section aria-labelledby="calendar" className="rounded-xl border border-slate-200 bg-white p-5">
      <h2 id="calendar" className="text-sm font-semibold text-slate-900">
        Calendário de gastos
      </h2>
      <div className="mt-4 flex flex-wrap items-end justify-between gap-4">
        <div className="flex gap-2">
          <div
            aria-hidden="true"
            className="grid gap-1 text-[11px] leading-7 text-slate-500"
            style={{ gridTemplateRows: `repeat(7, ${CELL}px)` }}
          >
            {WEEKDAYS.map((label, i) => (
              <span key={i}>{label}</span>
            ))}
          </div>
          <div ref={box} className="relative">
            <div
              className="grid gap-1"
              style={{
                gridTemplateRows: `repeat(7, ${CELL}px)`,
                gridTemplateColumns: `repeat(${weeks}, ${CELL}px)`,
              }}
            >
              {days.map((day) => (
                <button
                  key={day.date}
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
                  style={{ gridRow: String(day.row), gridColumn: String(day.col) }}
                  className={`rounded-md ${LEVELS[day.level]} transition-shadow ${day.date === activeDate ? 'ring-2 ring-slate-900/40 ring-offset-1' : ''}`}
                />
              ))}
            </div>
            {active && (
              <div
                role="tooltip"
                className="pointer-events-none absolute z-10 animate-fade-in rounded-md bg-slate-900 px-2.5 py-1.5 text-xs whitespace-nowrap text-white shadow-lg"
                style={{
                  bottom: `calc(100% - ${(active.row - 1) * STEP}px + 6px)`,
                  ...(opensRight
                    ? { left: (active.col - 1) * STEP }
                    : { right: (weeks - active.col) * STEP }),
                }}
              >
                <span className="block font-medium">{detailLabel(active)}</span>
                <span className="block text-slate-300">{dayLabel(active.date)}</span>
              </div>
            )}
          </div>
        </div>
        <div className="flex items-center gap-1 text-[11px] text-slate-500">
          <span className="mr-1">Menos</span>
          {LEVELS.map((color) => (
            <span key={color} className={`size-3 rounded-sm ${color}`} />
          ))}
          <span className="ml-1">Mais</span>
        </div>
      </div>
    </section>
  )
}

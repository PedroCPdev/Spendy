import { useState } from 'react'
import { formatMoney } from '../../lib/money'
import { boxLabel, formatRate } from './api'
import type { Box, SavingsOption } from './api'
import { boxColor } from './colors'
import { projectTotal } from './projection'
import type { TotalMonth } from './projection'

/** "2027-01" → "jan/27". */
function shortMonth(month: string): string {
  const [year, m] = month.split('-').map(Number)
  const name = new Date(year, m - 1, 1).toLocaleDateString('pt-BR', { month: 'short' })
  return `${name.replace('.', '')}/${String(year).slice(2)}`
}

const WIDTH = 600
const HEIGHT = 180

/**
 * Barras empilhadas em SVG esticado (preserveAspectRatio="none") para ocupar a largura no celular:
 * cada barra é o total do mês e cada pedaço uma caixinha, na cor da lista. Os meses ficam em HTML
 * embaixo, para o texto não deformar; no celular, só um mês sim, outro não. A legenda mostra o
 * saldo de cada caixinha no mês tocado (ou no último).
 */
function SavingsBars({
  rows,
  month,
  names,
}: {
  rows: TotalMonth[]
  month: string
  names: string[]
}) {
  const [hovered, setHovered] = useState<number | null>(null)
  const max = Math.max(...rows.map((r) => r.balance), 1)
  const slot = WIDTH / rows.length
  const shown = rows[hovered ?? rows.length - 1]

  return (
    <div className="min-w-0">
      <p data-testid="savings-bar-label" className="text-sm text-slate-500">
        {shortMonth(shown.month)}:{' '}
        <strong className="font-semibold text-slate-900 tabular-nums">
          {formatMoney(shown.balance)}
        </strong>
      </p>
      {names.length > 1 && (
        <ul
          aria-label="Caixinhas no mês"
          className="mt-1 flex flex-wrap gap-x-4 gap-y-1 text-xs text-slate-600"
        >
          {names.map((name, i) => (
            <li key={i} className="flex min-w-0 items-center gap-1.5">
              <span
                className="size-2 shrink-0 rounded-full"
                style={{ backgroundColor: boxColor(i) }}
              />
              <span className="truncate">{name}</span>
              <span className="tabular-nums text-slate-900">{formatMoney(shown.boxes[i])}</span>
            </li>
          ))}
        </ul>
      )}
      <svg
        role="img"
        aria-label="Gráfico do guardado mês a mês"
        viewBox={`0 0 ${WIDTH} ${HEIGHT}`}
        preserveAspectRatio="none"
        className="mt-2 h-40 w-full sm:h-48"
        onMouseLeave={() => setHovered(null)}
      >
        {rows.map((row, i) => {
          const active = row.month === month || hovered === i
          let top = HEIGHT
          return (
            <g
              key={row.month}
              data-testid="savings-bar"
              data-height={(row.balance / max) * (HEIGHT - 4)}
              opacity={active ? 1 : 0.65}
              onMouseEnter={() => setHovered(i)}
              onClick={() => setHovered(i)}
            >
              <title>{`${shortMonth(row.month)}: ${formatMoney(row.balance)}`}</title>
              {row.boxes.map((value, b) => {
                const height = (Math.max(value, 0) / max) * (HEIGHT - 4)
                top -= height
                return (
                  <rect
                    key={b}
                    x={i * slot + slot * 0.15}
                    y={top}
                    width={slot * 0.7}
                    height={height}
                    fill={boxColor(b)}
                  />
                )
              })}
            </g>
          )
        })}
      </svg>
      <div
        aria-hidden="true"
        className="mt-1 grid grid-cols-12 text-center text-[11px] text-slate-500"
      >
        {rows.map((row, i) => (
          <span key={row.month} className={i % 2 ? 'invisible sm:visible' : ''}>
            {shortMonth(row.month)}
          </span>
        ))}
      </div>
    </div>
  )
}

export function SavingsSection({
  boxes,
  options,
  month,
}: {
  boxes: Box[]
  options: SavingsOption[] | undefined
  month: string
}) {
  const rows = projectTotal(boxes, month, 12)
  const names = boxes.map((b) => boxLabel(b, options))
  const single = boxes.length === 1 ? boxes[0] : null

  return (
    <section aria-labelledby="savings" className="rounded-xl border border-slate-200 bg-card p-5">
      <h2 id="savings" className="text-sm font-semibold text-slate-900">
        Guardado
      </h2>
      {rows.length === 0 ? (
        <p className="mt-4 text-sm text-slate-500">
          Informe quanto você tem guardado: adicione uma caixinha em Novo › Guardado.
        </p>
      ) : (
        <>
          <p className="mt-1 text-xs text-slate-500">
            {single
              ? `${names[0]}${single.annualRate !== null ? ` · ${formatRate(single.annualRate)}` : ''}`
              : `Total de ${boxes.length} caixinhas`}
            {' · valores brutos'}
          </p>
          <div className="mt-4 grid grid-cols-1 gap-6 xl:grid-cols-[3fr_2fr]">
            <SavingsBars rows={rows} month={month} names={names} />
            <table className="w-full text-sm">
              <thead>
                <tr className="text-left text-xs text-slate-500">
                  <th className="pb-2 font-medium">Mês</th>
                  <th className="pb-2 text-right font-medium">Movimentado</th>
                  <th className="pb-2 text-right font-medium">Rendimento</th>
                  <th className="pb-2 text-right font-medium">Saldo</th>
                </tr>
              </thead>
              <tbody className="tabular-nums">
                {rows.map((row) => (
                  <tr
                    key={row.month}
                    aria-current={row.month === month ? 'date' : undefined}
                    className={`border-t border-slate-100 ${row.month === month ? 'font-semibold text-slate-900' : 'text-slate-600'}`}
                  >
                    <td className="py-1.5">{shortMonth(row.month)}</td>
                    <td className="py-1.5 text-right">
                      {row.moved === 0
                        ? '–'
                        : `${row.moved > 0 ? '+' : '−'}${formatMoney(Math.abs(row.moved))}`}
                    </td>
                    <td className="py-1.5 text-right text-emerald-600 dark:text-emerald-400">
                      +{formatMoney(row.interest)}
                    </td>
                    <td className="py-1.5 text-right">{formatMoney(row.balance)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </>
      )}
    </section>
  )
}

import { useState } from 'react'
import { formatMoney } from '../../lib/money'
import { formatRate } from './api'
import type { Savings, SavingsOption } from './api'
import { firstMonth, project } from './projection'
import type { ProjectedMonth } from './projection'

/** "2027-01" → "jan/27". */
function shortMonth(month: string): string {
  const [year, m] = month.split('-').map(Number)
  const name = new Date(year, m - 1, 1).toLocaleDateString('pt-BR', { month: 'short' })
  return `${name.replace('.', '')}/${String(year).slice(2)}`
}

const WIDTH = 600
const HEIGHT = 180

/**
 * Barras em SVG esticado (preserveAspectRatio="none") para ocupar a largura no celular;
 * os meses ficam em HTML embaixo, para o texto não deformar. No celular, só um mês sim, outro não.
 */
function SavingsBars({ rows, month }: { rows: ProjectedMonth[]; month: string }) {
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
      <svg
        role="img"
        aria-label="Gráfico do guardado mês a mês"
        viewBox={`0 0 ${WIDTH} ${HEIGHT}`}
        preserveAspectRatio="none"
        className="mt-2 h-40 w-full sm:h-48"
        onMouseLeave={() => setHovered(null)}
      >
        {rows.map((row, i) => {
          const height = (row.balance / max) * (HEIGHT - 4)
          const current = row.month === month
          return (
            <rect
              key={row.month}
              data-testid="savings-bar"
              x={i * slot + slot * 0.15}
              y={HEIGHT - height}
              width={slot * 0.7}
              height={height}
              onMouseEnter={() => setHovered(i)}
              onClick={() => setHovered(i)}
              className={
                current || hovered === i
                  ? 'fill-emerald-600 dark:fill-emerald-400'
                  : 'fill-emerald-400/70 dark:fill-emerald-500/60'
              }
            >
              <title>{`${shortMonth(row.month)}: ${formatMoney(row.balance)}`}</title>
            </rect>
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
  savings,
  options,
  month,
}: {
  savings: Savings
  options: SavingsOption[] | undefined
  month: string
}) {
  const empty = firstMonth(savings) === null
  const label = options?.find((o) => o.id === savings.option)?.label ?? 'Taxa própria'
  const rows = empty ? [] : project(savings, month, 12)

  return (
    <section aria-labelledby="savings" className="rounded-xl border border-slate-200 bg-card p-5">
      <h2 id="savings" className="text-sm font-semibold text-slate-900">
        Guardado
      </h2>
      {empty ? (
        <p className="mt-4 text-sm text-slate-500">
          Informe quanto você tem guardado ou registre um aporte em Novo › Guardado.
        </p>
      ) : (
        <>
          <p className="mt-1 text-xs text-slate-500">
            {label}
            {savings.annualRate !== null && ` · ${formatRate(savings.annualRate)}`}
            {' · valores brutos'}
          </p>
          <div className="mt-4 grid grid-cols-1 gap-6 xl:grid-cols-[3fr_2fr]">
            <SavingsBars rows={rows} month={month} />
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

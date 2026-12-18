import { useEffect, useRef, useState } from 'react'
import { formatMoney } from '../../lib/money'
import type { MonthlySummary } from './api'

const RADIUS = 38
const STROKE = 22
const CIRCUMFERENCE = 2 * Math.PI * RADIUS

/**
 * Rosca com uma fatia por categoria, na cor dela, começando no topo e seguindo no sentido horário.
 * Mouse ou toque numa fatia: ela engrossa, as outras ficam apagadas e o centro troca o total pela
 * categoria, com valor e porcentagem. No toque, o navegador manda pointerleave assim que o dedo sai
 * da tela; por isso só o mouse limpa ao sair, e no celular limpa ao tocar fora da rosca.
 */
export function CategoryDonut({ items }: { items: MonthlySummary['byCategory'] }) {
  const [activeId, setActiveId] = useState<string | null>(null)
  const total = items.reduce((sum, item) => sum + item.total, 0)
  const active = items.find((item) => item.categoryId === activeId)
  const box = useRef<HTMLDivElement>(null)
  let offset = 0

  useEffect(() => {
    if (!activeId) return
    const clear = (event: PointerEvent) => {
      if (!box.current?.contains(event.target as Node)) setActiveId(null)
    }
    document.addEventListener('pointerdown', clear)
    return () => document.removeEventListener('pointerdown', clear)
  }, [activeId])

  return (
    <div
      ref={box}
      className="relative mx-auto size-44 shrink-0"
      onPointerLeave={(event) => {
        if (event.pointerType === 'mouse') setActiveId(null)
      }}
    >
      <svg
        viewBox="0 0 100 100"
        role="img"
        aria-label="Gráfico de gastos por categoria"
        className="size-full -rotate-90 overflow-visible"
      >
        {items.map((item) => {
          const length = total > 0 ? (item.total / total) * CIRCUMFERENCE : 0
          const isActive = item.categoryId === activeId
          const slice = (
            <circle
              key={item.categoryId}
              data-testid="category-slice"
              cx="50"
              cy="50"
              r={RADIUS}
              fill="none"
              stroke={item.color}
              strokeWidth={isActive ? STROKE + 4 : STROKE}
              strokeDasharray={`${length} ${CIRCUMFERENCE - length}`}
              strokeDashoffset={-offset}
              opacity={activeId && !isActive ? 0.35 : 1}
              onPointerEnter={() => setActiveId(item.categoryId)}
              className="cursor-pointer transition-[stroke-dasharray,stroke-dashoffset,stroke-width,opacity] duration-300 ease-out"
            />
          )
          offset += length
          return slice
        })}
      </svg>
      <div
        aria-live="polite"
        data-testid="donut-center"
        className="pointer-events-none absolute inset-0 flex flex-col items-center justify-center px-9 text-center"
      >
        {active ? (
          <>
            <span className="flex max-w-full items-center gap-1 text-xs font-medium text-slate-600">
              <span
                className="size-2 shrink-0 rounded-full"
                style={{ backgroundColor: active.color }}
              />
              <span className="truncate">{active.name}</span>
            </span>
            <span className="text-sm font-semibold tabular-nums text-slate-900">
              {formatMoney(active.total)}
            </span>
            <span className="text-xs tabular-nums text-slate-500">
              {active.percent.toLocaleString('pt-BR')}%
            </span>
          </>
        ) : (
          <>
            <span className="text-xs text-slate-500">Total</span>
            <span className="text-sm font-semibold tabular-nums text-slate-900">
              {formatMoney(total)}
            </span>
          </>
        )}
      </div>
    </div>
  )
}

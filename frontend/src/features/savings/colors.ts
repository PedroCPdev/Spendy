/** Uma cor por caixinha, na ordem de criação; repete depois da sexta. Legíveis no claro e no escuro. */
const COLORS = ['#10b981', '#0ea5e9', '#f59e0b', '#8b5cf6', '#ec4899', '#64748b']

export function boxColor(index: number): string {
  return COLORS[index % COLORS.length]
}

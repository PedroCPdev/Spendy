/** Uma cor por caixinha, na ordem de criação; repete depois da sexta. Tons do xadrez apagado, legíveis no claro e no escuro. */
const COLORS = ['#9caf78', '#7c99bf', '#d6b05c', '#9a76a6', '#c97b98', '#a39486']

export function boxColor(index: number): string {
  return COLORS[index % COLORS.length]
}

# 007 · Resumo

- `index.css`: `.dark` no `<html>` inverte a escala `slate` (50 escuro, 900 claro), troca os tons claros de rose, emerald e indigo por fundos escuros tingidos e liga `color-scheme: dark` para campos nativos.
- Nova cor `card` (`bg-card`) substitui `bg-white` nos cartões, caixas e menus; `text-white` dos botões continua branco.
- Textos rose, emerald e indigo ganham `dark:` com o tom 400. Fundos de sobreposição passam a `bg-black/50`.
- `public/theme.js` aplica o tema antes da primeira pintura; é arquivo externo porque a CSP proíbe script inline.
- `ThemeToggle` salva em `localStorage` (`spendy.theme`).

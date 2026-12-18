// Aplica o tema salvo antes da primeira pintura, para a tela não piscar clara no modo escuro.
// Fica fora do bundle porque a CSP proíbe script inline.
;(function () {
  var saved = null
  try {
    saved = localStorage.getItem('spendy.theme')
  } catch (e) {}
  var dark = saved ? saved === 'dark' : matchMedia('(prefers-color-scheme: dark)').matches
  document.documentElement.classList.toggle('dark', dark)
})()

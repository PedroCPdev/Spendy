-- Tema xadrez apagado: as cores fortes das categorias prontas e das 12 cores sugeridas
-- antigas viram os tons apagados novos. Vale para as categorias do sistema e as de cada
-- usuário; uma cor escolhida livremente no seletor (fora desta lista) fica como está.
update categories c set color = m.nova
from (values
    ('#f97316', '#d4895f'),
    ('#0ea5e9', '#7c99bf'),
    ('#d946ef', '#9a76a6'),
    ('#6366f1', '#9592c7'),
    ('#f43f5e', '#c9707a'),
    ('#ef4444', '#c9707a'),
    ('#d97706', '#d6b05c'),
    ('#f59e0b', '#d6b05c'),
    ('#64748b', '#a39486'),
    ('#14b8a6', '#7fa6a2'),
    ('#a1a1aa', '#b3aaa0'),
    ('#10b981', '#9caf78'),
    ('#059669', '#7a9a72'),
    ('#84cc16', '#c2b866'),
    ('#22c55e', '#8fb08a'),
    ('#4ade80', '#a9c29a'),
    ('#8b5cf6', '#9592c7'),
    ('#ec4899', '#c97b98')
) as m(antiga, nova)
where c.color = m.antiga;

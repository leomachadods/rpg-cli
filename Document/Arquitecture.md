# Arquitetura do RPG CLI

| Módulo | Responsabilidade |
|---|---|
| `domain` | Regras Java de entidades, inventário e combate. Os pacotes de domínio usam o namespace histórico `dete.org.core`. |
| `terminal` | Menu, leitura de teclado e presenters do terminal. O ponto de entrada é `dete.org.Main`. |
| `core` | Aplicação libGDX. Apresenta o menu, a arena, o HUD e as animações. |
| `lwjgl3` | Launcher desktop e empacotamento. |

```text
terminal ────> domain
lwjgl3 ──────> core ────> domain
```

## Turnos

`BattleSession` recebe uma ação por vez e mantém a fase do combate. Ataque,
defesa e uso válido de item encerram o turno do jogador. Abrir ou cancelar a
mochila preserva o turno. Na fase seguinte, o cliente pode executar a ação do
inimigo. O domínio atualiza a recarga por rodada e informa aos presenters os
eventos que ocorreram.

O terminal chama a sessão a partir do seu laço de entrada síncrona.
A arena envia comandos e avança a fase do inimigo após a animação do jogador.
O resultado pode ser exibido com os atributos finais antes de restaurar o
herói para outra luta.

## Renderização

A câmera ortográfica elevada enquadra o herói à esquerda e o inimigo à direita.
O libGDX renderiza a cena em um `FrameBuffer` com profundidade. O shader lê
cor e brilho por célula e usa um atlas de glifos para formar a imagem ASCII.
O HUD é desenhado em seguida com uma fonte monoespaçada separada.
Os shaders, o atlas, a fonte e o áudio ficam em `assets/`.

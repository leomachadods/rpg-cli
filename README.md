# RPG CLI

RPG de combate por turnos com uma arena 3D em ASCII e uma versão de terminal.
Na arena, a câmera ortográfica elevada mostra o herói à esquerda e o inimigo à
direita. O cenário passa pelo filtro ASCII e a interface é desenhada por cima.

### Como executar

Use um **JDK 25 ou superior** e o Gradle Wrapper do repositório.

```bash
./gradlew :lwjgl3:run          # arena gráfica
./gradlew :terminal:run        # jogo no terminal
./gradlew test                # testes de domínio
./gradlew :lwjgl3:desktopImage # aplicativo com runtime Java
```

No Windows, use `gradlew.bat`. O pacote de `desktopImage` fica em
`lwjgl3/build/desktop/` e é gerado para o sistema operacional da build.

### Como jogar na arena

Escolha uma classe com `1` a `5` e aperte `Enter` para lutar. Você também
pode usar o mouse. Durante a luta, use `1` para atacar, `2` para defender e
`3` para abrir a mochila. Selecione um slot com `1` a `8`. Use `0` ou
`Esc` para fechar a mochila e manter seu turno.

No resultado, `Enter` inicia outra luta e `C` volta à escolha de classe.
`F2` alterna a densidade ASCII, `F3` alterna entre ASCII e 3D, `F4` alterna
o realce de bordas, `F5` recarrega o shader e `M` silencia o áudio.

### Como jogar no terminal

Em todas as telas, digite o número da opção e aperte ENTER.

No menu principal:

1. **Start:** começa um combate contra um inimigo sorteado.
2. **Perfil:** mostra os atributos do seu personagem.
3. **Escolha uma Classe:** mostra a lista de classes numerada para você trocar de classe.
4. **Sair:** fecha o jogo.

Durante o combate, a cada rodada você escolhe uma ação:

1. **Atacar:** causa dano ao inimigo. Existe uma chance de acerto crítico,
   em que o dano é multiplicado.
2. **Defender:** reduz em 15% o dano do próximo ataque que você receber.
3. **Usar item:** abre a sua mochila para usar um item (veja o inventário abaixo).

Depois da sua ação, o inimigo age, e o jogo pede ENTER para seguir para a
próxima rodada. Se você digitar uma opção inválida (um número que não existe ou
um texto), perde a vez. A luta termina quando a vida de um dos dois chega a
zero, e no fim os atributos do seu personagem voltam aos da classe.

### Sistemas principais

**Entidades e classes:** o jogador (`Player`) e o inimigo (`Enemy`) têm vida,
dano, multiplicador e uma classe: Human, Wizard, Witch, Warrior ou Berserk. Cada
classe tem seus próprios valores iniciais, um conjunto para o jogador e outro
para o inimigo. Detalhes em [Sistema de entidade](Document/EntitySystem.md).

**Combate:** é por turnos, com uma `BattleSession` compartilhada pela arena e pelo terminal. O inimigo
é novo a cada combate, com classe e nome sorteados, e a cada turno sorteia uma
ação: atacar, defender ou regenerar (se a regeneração estiver em recarga, ele
ataca). A regeneração e o ataque têm 30% de chance de aplicar o multiplicador.

**Inventário:** o jogador carrega uma mochila com **8 slots**. Os inimigos não
têm inventário, só o jogador.

- **Empilhamento:** itens empilháveis (como a poção) dividem o mesmo slot até
  o limite da pilha. Quando a pilha enche, o que sobrou abre um novo slot.
- **Mochila cheia:** se não couber tudo, nada é adicionado. A mochila nunca
  fica preenchida pela metade.
- **Usar itens:** no combate, a opção *Usar item* mostra a mochila numerada,
  com a quantidade de cada pilha. Você escolhe o número do item, ou digita 0 para
  voltar sem perder o turno. Usar um item gasta a sua ação da rodada, e itens
  consumíveis perdem uma unidade a cada uso.
- **Largar itens:** a regra já existe (itens não largáveis são recusados),
  mas o jogo ainda não tem uma opção para largar.

**Itens:** o único item hoje é a **Poção de Vida**, que recupera vida de quem a
usa (como usa a regeneração, tem 30% de chance de ter a cura multiplicada). Você
começa o jogo com 10 poções de cura 80. Cada item tem propriedades (empilhável,
consumível, equipável, item-chave, não largável e negociável), e algumas
combinações são proibidas para evitar itens contraditórios.

Mais regras em [Sistema de inventário](Document/Inventory.md) e
[Sistema de itens](Document/Items.md).

### Arquitetura

- `domain` reúne as regras Java de entidades, inventário e combate.
- `terminal` adapta as regras aos menus e à entrada do terminal.
- `core` usa o domínio para apresentar a arena, o HUD e o inventário no libGDX.
- `lwjgl3` abre a janela desktop e empacota o aplicativo.
- `assets` contém os recursos gráficos carregados pelo aplicativo.

A base `core` e `lwjgl3` foi gerada com o template **Empty** do
[gdx-liftoff 1.14.2.4](https://github.com/libgdx/gdx-liftoff/releases/tag/v1.14.2.4).

### Documentação

- [Arquitetura do projeto](Document/Arquitecture.md): camadas, dependências e a separação entre `core` e `view`
- [Sistema de entidade](Document/EntitySystem.md): atributos, classes e como as entidades são criadas
- [Sistema de inventário](Document/Inventory.md): slots, empilhamento e regras
- [Sistema de itens](Document/Items.md): itens e propriedades
- [Guia de comandos](Document/COMMANDS.md): como buildar e executar o jogo

### Estado atual / próximos passos

**O que funciona hoje:**
- Combate por turnos contra inimigos aleatórios, com as cinco classes.
- Inventário de 8 slots, com empilhamento, e a Poção de Vida.
- Arena gráfica com câmera elevada, renderização ASCII, HUD e animações de combate.

**O que ainda falta:**
- Os itens só aparecem no início do jogo (ainda não há itens deixados pelos inimigos).
- As propriedades *equipável*, *item-chave* e *negociável* existem, mas ainda não têm efeito.
- Largar itens: a regra existe, mas ainda não há uma opção no jogo.
- O combate ainda é um laço que espera a escolha do jogador, o que precisará ser
  adaptado para uma interface gráfica.

**Ideias para os próximos passos:**
- Melhorias do visual na interface gráfica.
- Expansão do sistema de combate.
- Melhorias de inicialização do jogo.
## Executar e empacotar o RPG CLI

Rode os comandos na raiz do projeto, onde fica o `settings.gradle`. O build
usa **JDK 25 ou superior** e baixa o Gradle por meio do Wrapper. No Windows,
troque `./gradlew` por `gradlew.bat`.

| Comando | Resultado |
|---|---|
| `./gradlew :lwjgl3:run` | Abre a arena ASCII. |
| `./gradlew :terminal:run` | Abre o jogo no terminal. |
| `./gradlew test` | Executa os testes do domínio. |
| `./gradlew build` | Compila os módulos, testa o domínio e gera as distribuições. |
| `./gradlew :lwjgl3:desktopImage` | Gera o aplicativo com runtime Java para o sistema da build. |

O aplicativo empacotado fica em `lwjgl3/build/desktop/`. No Linux, execute
`lwjgl3/build/desktop/rpg-cli/bin/rpg-cli`. No Windows, abra
`lwjgl3/build/desktop/rpg-cli/rpg-cli.exe`.

Para rodar o JAR com um JDK ou JRE 25 ou superior, use
`java -jar lwjgl3/build/standalone/rpg-cli-0.4.jar`.

O terminal usa UTF-8. No `cmd` antigo do Windows, execute `chcp 65001` se os
acentos ou emojis aparecerem incorretamente.

# Treino de Violão

App Android para treinar violão que ouve pelo microfone, diz se o acorde soou certo e acompanha você em 15 músicas de domínio público.

Feito em Kotlin e Jetpack Compose. O reconhecimento de som foi escrito do zero e roda no próprio celular: o app não grava nem envia áudio.

| Acorde inteiro | Corda por corda | Afinador |
| :---: | :---: | :---: |
| <img src="docs/images/chord.png" width="250" alt="Tela do acorde Mi menor com o aviso de que ele soou certo"> | <img src="docs/images/string-by-string.png" width="250" alt="Modo corda por corda com todas as cordas do Mi menor certas"> | <img src="docs/images/tuner.png" width="250" alt="Afinador mostrando a corda Si 6 cents acima da nota"> |
| **Lista de músicas** | **Assistir** | **Tocar junto** |
| <img src="docs/images/songs.png" width="250" alt="Lista de músicas separadas por nível"> | <img src="docs/images/song-player.png" width="250" alt="Noite Feliz tocando no modo Assistir, com acordes, tempos e batida"> | <img src="docs/images/play-along.png" width="250" alt="Drunken Sailor no modo Tocar junto, antes de começar"> |

Telas capturadas em um Motorola moto g54 5G.

## Funcionalidades

**Acordes**

- 15 acordes com diagrama do braço, filtros por tipo e botão para ouvir como devem soar.
- **Tocar tudo:** verifica o acorde inteiro e indica a nota que faltou ou sobrou.
- **Corda por corda:** aponta a corda solta, a casa errada ou a corda trocada.
- Progresso salvo no celular: um acorde fica dominado com 5 acertos seguidos em 3 dias diferentes.

**Afinador**

- Ponteiro com a diferença em cents e desenho das cordas, que marca as já afinadas.
- A corda é reconhecida sozinha ou escolhida na tarraxa.

**Músicas**

- 15 músicas em três níveis: fácil, intermediário e avançado.
- Três modos: **Assistir**, **Esperar**, que só avança quando você acerta o acorde, e **Tocar junto**, que dá nota de acordes e de ritmo no fim.
- Acordes por compasso, tempos, batida e aviso do próximo acorde, no ritmo do som.
- Velocidade de 50% a 100%, repetição de trecho, violão e metrônomo que podem ser desligados.
- Recorde por música e aviso dos acordes que ainda faltam dominar.

**Teste do microfone**

- Teste guiado, com 100 tentativas certas e 20 erradas de propósito, para medir o reconhecimento no seu celular.

## Como rodar

Você precisa do Android Studio e de um celular com Android 8.0 ou mais novo. Use um celular de verdade: o app depende do microfone.

```
git clone https://github.com/robsonrodriguesjunior/treino-de-violao.git
```

Abra a pasta no Android Studio, conecte o celular e clique em **Run**.

Para rodar os testes:

```
./gradlew testDebugUnitTest
```

## Como funciona

### Reconhecimento de acordes

1. O app percebe a batida quando o volume sobe em relação ao som anterior e ao ruído do ambiente.
2. Pula o ataque das cordas e analisa cerca de 0,4 segundo de som.
3. Separa esse som nas notas do violão que melhor o explicam, considerando os harmônicos de cada corda.
4. Compara as notas encontradas com as do desenho do acorde.

No modo corda por corda, o app compara o som antes e depois de cada toque. Assim, a corda nova se destaca das que ainda estão soando.

### Afinador

- Aprende o ruído do ambiente e o desconta, para não confundir o zumbido da rede elétrica com uma corda.
- Procura a nota que melhor explica os harmônicos ouvidos e mede cada um pela mudança de fase entre dois trechos do som.
- Marca a corda como afinada quando ela fica a até 3 cents da nota.

### Nota do Tocar junto

- **Acordes:** cada acorde da música conta como certo se ao menos uma batida dele soar certa.
- **Ritmo:** cada batida vale se cair até 0,1 segundo antes ou depois do tempo. Batidas a mais tiram pontos.
- **Atraso:** o app desconta o atraso constante, que pode vir do celular ou de quem toca.

## Organização do código

O código fica em `app/src/main/java/io/github/robsonrjunior/treinodeviolao`:

| Pacote | O que faz |
| --- | --- |
| `music` | Acordes, notas e afinação do violão |
| `audio` | Microfone, FFT, detecção de batidas, de notas e de afinação |
| `recognition` | Compara o som ouvido com o acorde ou a corda esperada |
| `song` | Lê as músicas e define níveis e batidas |
| `playback` | Gera o som do violão e do metrônomo |
| `practice` | Regras do Esperar e nota do Tocar junto |
| `progress` | Salva acordes dominados e recordes |
| `ui` | Telas em Jetpack Compose |

Só `audio`, `playback`, `progress` e `ui` têm partes que dependem do Android. O resto é Kotlin puro, coberto por testes que rodam no computador, sem celular. Além do AndroidX e do Compose, o app não usa outras bibliotecas.

## Como incluir uma música

Crie um arquivo em `app/src/main/assets/songs`. Cada linha de acordes é uma frase, cada acorde vale um compasso, e um hífen divide o compasso ao meio:

```
title: Ode à Alegria
origin: Ludwig van Beethoven, 1824
level: INTERMEDIATE
bpm: 80
pattern: FOUR_FULL

C G Am G
C G Am G-C
```

As batidas disponíveis são `MARCH`, `WALTZ`, `FOUR_SIMPLE` e `FOUR_FULL`. O número no nome do arquivo define a ordem na lista. Use `pickup: true` quando a melodia começa antes do primeiro compasso.

O nível segue estas regras, conferidas pelos testes:

| `level` | Nível | Regra |
| --- | --- | --- |
| `EASY` | Fácil | Até 3 acordes entre Em, D, G, C e Am, um por compasso, batida só para baixo |
| `INTERMEDIATE` | Intermediário | Trocas mais rápidas, mais acordes ou batida com subidas, sem F nem B7 |
| `ADVANCED` | Avançado | Usa F, com pestana, ou B7 |

A origem de cada música está em [CREDITS.md](CREDITS.md).

## Limites conhecidos

- O app percebe quando você bateu, mas não se foi para baixo ou para cima.
- O app sabe quais notas soaram, mas nem sempre em qual corda. Uma corda abafada pode passar despercebida quando a mesma nota soa em outra.
- No B7, a corda 1 fica escondida pelo som da corda 5, então o app quase não percebe se ela falhar.
- O resultado do teste do microfone em um celular ainda não está publicado aqui.

## Próximos passos

- Publicar o resultado medido do reconhecimento.
- Publicar o APK na área de versões.
- Editor de músicas, mudança de tom, capotraste e treino de troca de acordes.

## Licença

Código sob a licença [MIT](LICENSE).

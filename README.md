# Treino de Violão

App Android que ouve o violão pelo microfone e diz se o acorde soou certo.

## O que já funciona

**Acordes**

- 15 acordes com diagrama do braço, filtros por tipo e botão para ouvir como devem soar.
- Verificação do acorde inteiro, com indicação da nota que faltou ou sobrou.
- Modo corda por corda, que aponta a corda solta, a casa errada ou a corda trocada.
- Afinador com ponteiro e desenho das cordas, que marca as já afinadas; a corda é reconhecida sozinha ou escolhida na tarraxa.
- Progresso salvo no celular: um acorde fica dominado com 5 acertos seguidos em 3 dias diferentes.
- Teste guiado do microfone: 100 tentativas certas e 20 erradas de propósito.

**Músicas**

- 15 músicas em domínio público, separadas em fácil, intermediário e avançado.
- Três modos: **Assistir**, **Esperar**, que só avança quando você acerta o acorde, e **Tocar junto**, que dá nota de acordes e de ritmo no fim.
- Recorde por música e aviso dos acordes que ainda faltam dominar.
- Acordes por compasso, tempos, batida e aviso do próximo acorde, no ritmo do som.
- Velocidade de 50% a 100%, repetição de trecho, violão e metrônomo que podem ser desligados.

O som é analisado no próprio celular. O app não grava nem envia áudio.

## Como o reconhecimento funciona

1. O app percebe a batida quando o volume sobe em relação ao som anterior e ao ruído do ambiente.
2. Pula o ataque das cordas e analisa cerca de 0,4 segundo de som.
3. Separa esse som nas notas do violão que melhor o explicam, considerando os harmônicos de cada corda.
4. Compara as notas encontradas com as do desenho do acorde.

No modo corda por corda, o app compara o som antes e depois de cada toque. Assim, a corda nova se destaca das que ainda estão soando.

### Como o afinador mede

- Aprende o ruído do ambiente e o desconta, para não confundir o zumbido da rede elétrica com uma corda.
- Procura a nota que melhor explica os harmônicos ouvidos e mede cada um pela mudança de fase entre dois trechos do som.
- Marca a corda como afinada quando ela fica a até 3 cents da nota.

### Como o Tocar junto dá a nota

- **Acordes:** cada acorde da música conta como certo se ao menos uma batida dele soar certa.
- **Ritmo:** cada batida vale se cair até 0,1 segundo antes ou depois do tempo. Batidas a mais tiram pontos.
- **Atraso:** o app desconta o atraso constante, que pode vir do celular ou de quem toca.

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

## Como abrir

Abra a pasta no Android Studio e rode em um celular com Android 8.0 ou mais novo.

Para rodar os testes:

```
./gradlew testDebugUnitTest
```

## Próximos passos

- Publicar o resultado medido do reconhecimento.
- Publicar o APK na área de versões.
- Editor de músicas, mudança de tom, capotraste e treino de troca de acordes.

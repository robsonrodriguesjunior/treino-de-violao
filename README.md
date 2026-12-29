# Treino de Violão

App Android que ouve o violão pelo microfone e diz se o acorde soou certo.

## O que já funciona

**Acordes**

- 15 acordes com diagrama do braço, filtros por tipo e botão para ouvir como devem soar.
- Verificação do acorde inteiro, com indicação da nota que faltou ou sobrou.
- Modo corda por corda, que aponta a corda solta, a casa errada ou a corda trocada.
- Afinador com escolha automática ou manual da corda.
- Teste guiado do microfone: 100 tentativas certas e 20 erradas de propósito.

**Músicas**

- Três músicas em domínio público: Drunken Sailor, Marcha Soldado e Ode à Alegria.
- Acordes por compasso, tempos, batida e aviso do próximo acorde, no ritmo do som.
- Velocidade de 50% a 100%, repetição de trecho, violão e metrônomo que podem ser desligados.

O som é analisado no próprio celular. O app não grava nem envia áudio.

## Como o reconhecimento funciona

1. O app percebe a batida quando o volume sobe em relação ao som anterior e ao ruído do ambiente.
2. Pula o ataque das cordas e analisa cerca de 0,4 segundo de som.
3. Separa esse som nas notas do violão que melhor o explicam, considerando os harmônicos de cada corda.
4. Compara as notas encontradas com as do desenho do acorde.

No modo corda por corda, o app compara o som antes e depois de cada toque. Assim, a corda nova se destaca das que ainda estão soando.

## Como incluir uma música

Crie um arquivo em `app/src/main/assets/songs`. Cada linha de acordes é uma frase, cada acorde vale um compasso, e um hífen divide o compasso ao meio:

```
title: Ode à Alegria
origin: Ludwig van Beethoven, 1824
bpm: 80
pattern: FOUR_FULL

C G Am G
C G Am G-C
```

As batidas disponíveis são `MARCH`, `WALTZ`, `FOUR_SIMPLE` e `FOUR_FULL`. O número no nome do arquivo define a ordem na lista.

## Limites conhecidos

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
- Progresso por acorde e aviso dos acordes que faltam em cada música.
- Modos "Esperar por mim" e "Tocar junto", que avaliam você durante a música.
- Mais três músicas.

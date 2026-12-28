# Treino de Violão

App Android que ouve o violão pelo microfone e diz se o acorde soou certo.

## O que já funciona

- 15 acordes com diagrama do braço e filtros por tipo.
- Verificação pelo microfone, com indicação da nota que faltou ou sobrou e da corda a conferir.
- Teste guiado do microfone: 100 tentativas certas e 20 erradas de propósito.

O som é analisado no próprio celular. O app não grava nem envia áudio.

## Como o reconhecimento funciona

1. O app percebe a batida quando o volume sobe em relação ao som anterior e ao ruído do ambiente.
2. Pula o ataque das cordas e analisa cerca de 0,4 segundo de som.
3. Separa esse som nas notas do violão que melhor o explicam, considerando os harmônicos de cada corda.
4. Compara as notas encontradas com as do desenho do acorde.

## Limites conhecidos

- O app sabe quais notas soaram, mas nem sempre em qual corda. Uma corda abafada pode passar despercebida quando a mesma nota soa em outra.
- No B7, a corda 1 fica escondida pelo som da corda 5, então o app quase não percebe se ela falhar.
- O reconhecimento ainda não foi medido em um celular de verdade.

## Como abrir

Abra a pasta no Android Studio e rode em um celular com Android 8.0 ou mais novo.

Para rodar os testes:

```
./gradlew testDebugUnitTest
```

## Próximos passos

- Medir o reconhecimento com o teste do microfone.
- Afinador, modo corda por corda e progresso por acorde.
- Página de músicas, com acordes, tempos e batidas.

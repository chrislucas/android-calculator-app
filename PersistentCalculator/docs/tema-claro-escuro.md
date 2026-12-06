# Tema claro e escuro: marco M5 (spec 13)

AVD `Pixel_Tablet_Api_33` (2560 × 1600, 320 dpi, paisagem), GPU do host (`GLES: Android Emulator OpenGL ES Translator (Apple M5)`, Metal), build debug, 2026-12-06.

## Fluidez (R4.6)

10 trocas seguidas pelo botão da barra da calculadora, uma por segundo, depois de `dumpsys gfxinfo <pacote> reset`:

| Medida | Valor |
|---|---|
| Quadros | 527 |
| Janky | 20 (3,80%) |
| p50 / p90 / p95 / p99 | 18 / 20 / 20 / 25 ms |
| GPU p50 / p99 | 14 / 18 ms |
| Slow UI thread | 10 |
| Slow issue draw commands | 10 |
| Missed Vsync | 2 |

Os 20 quadros atrasados são **dois por troca**, no início da animação: um de UI (o app inteiro recompõe com o tema novo) e um de desenho (a foto do tema antigo vira bitmap). Os outros quadros do círculo ficam dentro do prazo; olhando a tela, o círculo abre sem saltos. Para comparar, o M4 (gráfico com 3 funções, zoom) deu 1,15% de jank e p99 de 25 ms.

**Gráfico com 3 funções:** a tela de gráficos não tem botão de tema; ele fica só na barra da calculadora (R3.1). Troquei o tema na calculadora e abri os gráficos com `sin(x)`, `x^2/4` e `tan(x)` nos dois temas: fundo, grade, eixos, rótulos, campos, chips e as cores Okabe-Ito por luminância acompanham o tema.

## Revelação (R4.1)

O círculo nasce no centro do botão e cobre também a área atrás da barra de status. Fora do círculo continua a foto do tema antigo, ícones da barra incluídos.

| Claro → escuro (≈ 180 ms) | Escuro → claro (≈ 180 ms) |
|---|---|
| ![claro para escuro](capturas/13-tema/meio-claro-para-escuro.jpg) | ![escuro para claro](capturas/13-tema/meio-escuro-para-claro.jpg) |

## "Remover animações" (R4.5)

Com `animator_duration_scale` em 0, a captura 100 ms depois do toque já mostra o tema novo inteiro, sem círculo.

## Barras do sistema (R5.1)

Com o sistema no escuro (`cmd uimode night yes`) e o app no claro, os ícones da barra de status ficam escuros, seguindo o tema do app. A barra de tarefas do tablet é do sistema e fica escura.

![app claro com sistema escuro](capturas/13-tema/app-claro-sistema-escuro.jpg)

## Girar durante a animação (R4.4)

Toque no botão e, 150 ms depois, `cmd window user-rotation lock 1`: a Activity é recriada em retrato no tema novo (escuro, alternador `checked=true`), sem resto da foto do tema antigo e com `2+3 = 5` no visor. O Robolectric não cobre esse caso, porque lá a foto falha e a troca acontece sem círculo.

## Estado preservado

Com `2+3` digitado, a troca mantém a expressão e a prévia `5` (o tema não recria a Activity).

## Tema claro

| Calculadora | Histórico |
|---|---|
| ![calculadora](capturas/13-tema/calculadora-claro.jpg) | ![histórico](capturas/13-tema/historico-claro.jpg) |

| Gráficos (claro) | Gráficos (escuro) |
|---|---|
| ![gráficos claro](capturas/13-tema/grafico-claro.jpg) | ![gráficos escuro](capturas/13-tema/grafico-escuro.jpg) |

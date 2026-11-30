# CORDEX — Handoff de implementação (decisões travadas)

**Data:** 2026-11-24  
**Status:** layout decidido; implementação a fazer na cópia de trabalho; ajuste final no dispositivo pendente.  
**Projeto original/Antigravity:** `C:/Users/Rodrigo/.gemini/antigravity/scratch/tone3000-plugin` — **não alterar**.  
**Cópia de trabalho do WorkBuddy:** `C:/Users/Rodrigo/Documents/workbuddyversioncordex` — única pasta a modificar.

Este documento complementa `CORDEX_MASTER_HANDOFF.md`. Ele registra decisões de implementação_RESULTADAS da sessão, não substitui o handoff mestre.

Para a migração completa do tema claro a todas as abas, seguir também `CORDEX_LIGHT_MODE_PLAN.md`, que define camadas de token, componentes, telas, responsividade e critérios de aceite sem conflito com o modo escuro.

---

## 1. Regras invioláveis

- Não alterar DSP/routing validado (`rig_engine.cpp`, `oboe_audio_host.cpp`, JNI) além do estritamente necessário para as features abaixo.
- Não alterar física dos knobs (`RotaryKnob.kt` / `AmpKnob`).
- `maxLines = 1`, `softWrap = false`, números com `fontFeatureSettings = "tnum"`.
- Nenhum malloc, lock, I/O ou exceção no callback de áudio.
- Telemetria real: `dspLoadPercent`, `xRunCount`, `latencyMs` — nunca animação fictícia.
- Build funcional atual preservada no original; toda mudança acontece na cópia.
- **Tema escuro e layout dele congelados:** nenhuma cor, token ou disposição do modo escuro pode ser alterada por esta iniciativa. Todas as mudanças visuais valem somente para `darkTheme = false`.
- **Modo claro é o modo de desenvolvimento:** novas funções e novos layouts nascem no branch claro. Se alguma feature precisar existir no escuro no futuro, isso exige decisão explícita e documento separado — nunca é consequência automática da implementação.
- **Isolamento mecânico:** preferir composables separados para o claro (ex.: `CenasLightScreen`) em vez de alterar o composable usado pelo escuro. Toda mudança em arquivo compartilhado exige verificação explícita do branch escuro.

---

## 2. HUD minimalista (entry-level)

Faixa superior deve mostrar apenas:

`● 48 kHz · DSP 37%`

Regras:

- ponto de estado + taxa + `DSP %`.
- `96 kHz · 2x` quando oversampling ativo.
- `48 kHz AUTO` quando houve fallback.
- **sem** `xRun` numérico, **sem** `240f`, **sem** `ms`, **sem** badges explicativos.
- detalhes ficam na aba `MONITOR` ou configurações.

---

## 3. Tema claro — identidade nova

Problema diagnosticado: `CenasScreen.kt` usa cores escuras fixas (`CenasRootBg`, `CenasContainerBg`, `CenasElevatedBg`, `CenasTextPrimary` etc.) mesmo quando `darkTheme = false`. Isso precisa ser corrigido.

Nova base clara permitida (cores realmente novas, não versões claras das atuais):

| Função | Cor |
|---|---|
| Fundo / chassis | `#F3EEE5` — porcelana |
| Painel / cartão | `#FBF8F1` — papel |
| Texto principal | `#20283A` — tinta índigo |
| Borda / texto secundário | `#6E6458` — grafite |
| Acento ativo | `#B4532A` — cobre |

Sem degradês copiados da paleta atual. O acento cobre substitui o teal no tema claro, mas não é uma versão clara dele.

### Cores funcionais preservadas

`CenasCategory` continua intacta e é a fonte dos cartões:

- `PEDAL` — azul `#0070E0`
- `AMP` — bege `#E8DEC3`
- `HEAD` — âmbar `#F59E0B`
- `CAB_IR` — vermelho `#DC2626`
- `RIG` — verde `#059669`
- `DSP` — ciano `#0891B2`

`StudioRackPalette` fica para LEDs/acessos. Não criar versões “claras” das categorias.

---

## 4. Layout CENAS — retrato

- **grade de 2 colunas de módulos**, compacta;
- mínimo de **6 slots visíveis**;
- tone stack em faixa inferior;
- navegação inferior preservada;
- cabeçalho de cena preservado: seletor, `Cena:`, A/B/C e `Salvar`.

---

## 5. Layout CENAS — paisagem

Estrutura final decidida:

1. **faixa superior única** — HUD + cabeçalho de cena na mesma linha;
2. logo abaixo, conteúdo em **três colunas**:
   - coluna 1 de módulos;
   - coluna 2 de módulos;
   - tone stack ao lado da cena.

Mínimo de **6 slots visíveis** na grade 2×3.

A faixa superior única contém, sem remover nada:

`● CORDEX | 48 kHz · DSP 37% | Cena-base ▾ | Cena: | A | B | C | ● Salvar`

O menu do seletor mantém `+ Nova Cena`, `Renomear Cena Atual` e `Excluir Cena`.

### Tone stack

- ocupa cerca de **30% da largura**;
- contém os 5 knobs: `PRE`, `BASS`, `MID`, `TREB`, `MSTR`;
- contém também os controles rápidos: `GATE`, `OVERSAMPLING 1x/2x`, `+ IR B`;
- **não existe faixa extra** de controles rápidos — isso foi rejeitado;
- o tone stack não pode dominar a tela, mas também não deve ser compactado a ponto de perder legibilidade.

### Ajuste pendente no dispositivo

Na captura atual do mockup ainda sobra espaço na lateral direita. Quando o APK for codado e testado no Poco C71:

- medir a largura real em `dp`;
- redistribuir o espaço excedente;
- priorizar o aumento dos cards de módulo e do tone stack antes de criar qualquer faixa nova;
- manter 6 slots visíveis sem scroll forçado;
- não sacrificar o cabeçalho nem os controles rápidos.

---

## 6. Oversampling

- `1x / 48 kHz` = padrão.
- `2x / 96 kHz` = exceção por slot NAM ativo.
- **sem 1,5x**.
- `4x` apenas offline/configuração.
- Controle na linha de botões rápidos do inspector CENAS, depois de `GATE`.
- Rótulo: `OVERSAMPLING` em duas linhas, valor `1x` ou `2x`.
- Tonestack principal permanece com `PRE/BASS/MID/TREB/MSTR`.
- HUD apenas lê a taxa resultante.

Estados:

- persistentes por cena/slot;
- alternados só por toque;
- se `xRunCount` subir ou DSP load passar do limite: cai para `1x (auto)` e **trava** até toque manual;
- sem oscilação automática.

Algoritmo:

- FIR halfband polifásico a 96 kHz, transição 20–24 kHz;
- perfil palco: 31 taps (K=15, ~40–45 dB, ~0,31 ms);
- perfil estúdio: 63 taps (K=31, ~60 dB, ~0,65 ms);
- custo do resampler ≈1,4–2,9 M MAC/s; o custo real é o NAM em 2×;
- buffers pré-alocados, `prepare()` fora do callback, NEON/FMA, ring com máscara, micro-fade e reset de estado na troca;
- modelo preparado em 96 kHz antes de alternar.

---

## 7. Dual IR Loader — implementação condicionada e travada

Feature só faz sentido se o usuário quiser trocar/blendar gabinete sem pagar um segundo NAM. Se o modelo NAM já traz o gabinete desejado, manter desligado.

IRs reais em `nam IR/`:

- 4 arquivos WAV;
- mono, 24-bit, 48 kHz;
- 24.000 taps = 500 ms;
- ataque em 2–4 amostras (0,04–0,08 ms).

Implementação:

- `NODE_DUAL_IR = 7`, `MAX_CHAIN_NODES` 7 → 8;
- parser WAV 24-bit com sign extension correta;
- não reutilizar o leitor WAV do `third_party` — ele não é compilado no app;
- convolução **híbrida obrigatória**: cabeça FIR direta de 1024 taps para ataque 0 ms + cauda particionada FFT;
- FIR temporal pura de 24k taps é inviável;
- IR única por padrão;
- botão `+ IR B` revela `BLEND`, `MIC A`, `MIC B`;
- ao remover B, blend desaparece e custo volta a uma IR;
- sinal mono duplicado em duas FIR mono = 2 convoluções, não 4;
- pan A→L e B→R depois da convolução é grátis;
- IRs estéreo proibidas na v1;
- ring compartilhado, pré-alocação, atomics, micro-fade;
- se DSP/xRun apertar, IR B cai primeiro e trava até toque manual.

Estimativa: 1 IR ≈3–6% de um core; 2 IRs ≈5–12%. Medir no Poco C71.

---

## 8. Ordem de implementação sugerida

1. Corrigir tema claro e remover cores escuras fixas de `CenasScreen.kt`.
2. Aplicar nova paleta apenas ao chassis/painéis; manter `CenasCategory`.
3. Reestruturar CENAS em retrato: grade 2 colunas + tone stack inferior.
4. Reestruturar CENAS em paisagem: faixa única + grade 2 colunas + tone stack 30%.
5. Verificar 6 slots visíveis no dispositivo e ajustar a lateral direita.
6. Implementar HUD minimalista.
7. Implementar oversampling 1x/2x com a política de fallback.
8. Somente depois, se ainda desejado, implementar Dual IR Loader condicionado.

---

## 9. Modo DSP — decisão travada

Criar `MODO DSP` como **flag de cena**, não como aplicativo separado e não como restrição da cena normal.

- `SceneMode.NORMAL` permanece livre: DSP nela é decisão do usuário.
- `SceneMode.DSP` é uma cena com especificação controlada para subir DSPs pesados com segurança.
- Vale somente no branch claro; modo escuro congelado.

Estrutura da cena DSP:

- 6 slots visíveis no total;
- 2 blocos travados:
  - `AMP`: NAM FULL RIG;
  - `CAB`: visualização do gabinete **embutido no mesmo modelo**, sem convolver e sem segundo NAM;
- 4 slots DSP livres para od/fuzz/distortion/chorus/delay/reverb/compressor;
- sem segundo NAM e sem IR externa na v1.

Duas opções de base, mas em fases diferentes:

1. **FULL RIG — padrão/v1:** um NAM contendo amp + gabinete. Menor custo por etapas. Exige flag `isFullRig` no acervo; modelo amp-only deve ser recusado.
2. **AMP + CAB — futura/opcional:** NAM amp-only + IR externa. Só depois que o convolver existir; custo maior e troca de gabinete permitida.

Atenção semântica: `FULL RIG` descreve o **conteúdo** do modelo; `A1/A2 FULL/LITE/SLIM` descreve o **tamanho da rede**. São eixos diferentes e não devem ser confundidos na UI.

Consequência prática de custo: **conteúdo e tamanho são independentes**. Um `FULL RIG • A2 LITE` é mais barato que um `AMP ONLY • A2 FULL`, porque cada etapa do motor soma trabalho. Por isso a cena DSP **não trava o tamanho da rede** — trava apenas o conteúdo (amp + gabinete juntos). O usuário escolhe livremente entre `A1/A2` e `SLIM/LITE/FULL`.

Regras de seleção no slot `AMP`:

- aceitar qualquer combinação válida de conteúdo × tamanho;
- mostrar custo estimado antes de aplicar — trocar `LITE` por `FULL` pode custar o dobro e estourar o orçamento de 80%;
- se o modelo escolhido for amp-only, manter o slot `CAB` exigindo IR externa; enquanto o convolver não existir, recusar com mensagem explícita (`modelo sem gabinete — indisponível na v1`);
- a troca de modelo base é atômica: o motor prepara o novo modelo antes de comutar; nada de meio-NAM.

Indicador duplo no cartão `AMP` (obrigatório para o usuário entender o custo):

```
AMP        A2 LITE · FULL RIG
CAB        embutido
```

Orçamento:

- aviso dentro do painel DSP quando DSP load se aproxima de 80%;
- mostrar latência estimada somente nesse painel;
- HUD permanece minimalista;
- se xRun aparecer ou passar do limite, cair para ECO e travar até toque manual;
- sem oscilação automática.

---

## 10. Capacidade de slots e nós — implementado (24/11, 22:40)

Alteração pedida por Rodrigo: **seis slots máximos** e `MAX_CHAIN_NODES` de 7 para 8.

Três eixos separados, agora explícitos em `include/engine_types.h`:

| Constante | Valor | Significado |
|---|---:|---|
| `MAX_SLOTS` | 6 | slots NAM/efeito independentes no motor |
| `MAX_CHAIN_NODES` | 8 | máximo de nós escalonados em uma cadeia |
| `NODE_ID_COUNT` | 10 | tamanho do namespace de IDs |

IDs de nó: `0..5` slots, `6` chorus, `7` delay, `8` reverb, `9` compressor. DSP IDs ficam **depois** dos slots para que um slot nunca tenha o mesmo ID de um efeito.

Regras implementadas:

- `setUnifiedChainOrder` **recusa** a atualização inteira se `count > MAX_CHAIN_NODES` ou se algum ID for inválido — não trunca mais em silêncio;
- `setSlotOrder` passou de 4 argumentos fixos para **array**, para não exigir nova assinatura JNI a cada mudança de capacidade;
- telemetria JNI permanece em **13 floats** (`TELEMETRY_VISIBLE_SLOTS = 4`): aumentar `MAX_SLOTS` não desloca os offsets lidos pelo Kotlin, e `MonitorScreen` / modo escuro não foram tocados;
- `resolveNativeNamSlot` passou de `% 4` para `% 6`; `pushSceneToNative` converte todo `slotIndex` para a faixa nativa antes de chamar JNI;
- a UI continua com 8 cartões (`MAX_CHAIN_SLOTS = 8`) por compatibilidade com cenas salvas; os cartões excedentes são dobrados para a faixa 0..5.

### Compressor analógico — implementado

`CompressorEffect` em `include/dsp_effects.h`: feed-forward, sem lookahead, 0 ms de latência.

- DC block + HPF 40 Hz no sidechain (áudio não passa pelo filtro);
- detector de pico com ataque/release assimétricos e **release dependente do programa**;
- soft knee quadrático começando meia knee **abaixo** do threshold;
- make-up + soft clip cúbico na saída;
- `fastLinearToDb` (mantissa/exponent split) e `fastExp2` (construção de expoente IEEE-754 + série de 4ª ordem) — **nenhum `powf`/`log10f` por amostra**;
- bypass estabilizado = zero CPU; reset vindo da thread de controle via `resetRequested_` atômico, sem corrida de dados.

Parâmetros: `THR -40..0 dB`, `RATIO 1..12`, `ATK 0,5..30 ms`, `REL 40..300 ms`, `MAKE 0..18 dB`, `KNEE 0..12 dB`, `MIX 0..1`. Defaults: `-18 / 4 / 3 / 120 / +4 / 6 / 100%`.

Persistência por cena em `RigStorage` (chave `compressor`). A primeira UI (`CompressorLightPanel.kt`, faixa nova com sliders) foi **rejeitada e removida** — ver seção 11.

---

---

## 11. Correção de UI e paleta (24/11, 23:20) — SUPERADA pela seção 12

Rodigo rejeitou a primeira UI do compressor: ela criava uma faixa nova que empurrava a grade, sobrepunha a área de adicionar módulos e usava `Slider` do Material3, fora da linguagem do app. Regras corrigidas:

1. **O tone stack é um container, não um painel por efeito.** Clicar em um módulo troca **somente o conteúdo** do inspetor. Nenhuma faixa nova, nenhum empurrão, nenhuma sobreposição.
2. **Seis knobs, não sliders.** `THR / RATIO / ATK / REL / MAKE / MIX` usam o `AmpKnob` existente — mesma física, mesmo gesto, mesmo formato de valor (`tnum`, `maxLines=1`, `softWrap=false`). Paisagem: 2 linhas de 3 a 32.dp. Retrato: 1 linha de 6 a 36.dp.
3. **Barras/sliders são exclusivos do EQ paramétrico**, quando ele existir. Nenhum outro módulo usa barra.
4. **Três perfis** como ponto de partida, em chips na linha superior do rack (seletores, não controles de valor):

| Perfil | THR | RATIO | ATK | REL | MAKE | KNEE |
|---|---:|---:|---:|---:|---:|---:|
| LIGHT | −24 dB | 2:1 | 12 ms | 220 ms | +2 dB | 10 dB |
| MEDIUM (default) | −18 dB | 4:1 | 3 ms | 120 ms | +4 dB | 6 dB |
| HIGH | −30 dB | 8:1 | 1 ms | 60 ms | +8 dB | 3 dB |

   Ao mexer em qualquer knob, o perfil vira `CUSTOM`. Perfis são só conjuntos de parâmetros — **custo de CPU idêntico**, nenhum nó ou solver novo. Persistidos por cena (`compressor.profile`).
5. **GATE vai para a linha dos chips do COMP** quando o compressor está selecionado; o GATE original da linha de botões rápidos é oculto nesse caso para não duplicar.
6. **Seleção sem moldura colorida.** Os dois `RackModuleCard` passaram a usar borda neutra de 1.dp (cobre a 55% quando selecionado) em vez de 2.dp na cor saturada da categoria. A cor de categoria permanece apenas nas faixas internas — continua funcional.
7. **Paleta nova no app inteiro.** `LightBrushedAluminumPalette` e `StudioRackLightPalette` trocadas por porcelana `#F3EEE5` / papel `#FBF8F1` / tinta `#20283A` / grafite `#6E6458` / cobre `#B4532A`. `CenasScreen.kt` ganhou getters composables: branch escuro mantém **exatamente** as 12 cores carbono originais, branch claro usa os tokens novos — as 170 referências existentes não foram alteradas. Knob passou a face plana no claro (gradiente original só no escuro). HUD virou minimalista: `48 kHz · DSP %`, sem `240f`, sem `ms`, sem xRun. As cores cruas restantes (LEDs, OLED, `CenasCategory`, cores de rota) são funcionais e foram preservadas por decisão.

Implementado em: `StudioRackTheme.kt`, `RotaryKnob.kt`, `MainActivity.kt`, `CenasScreen.kt`, `RigModels.kt`, `RigViewModel.kt`, `RigStorage.kt`, novo `ui/components/CompressorKnobRack.kt`. `CompressorLightPanel.kt` removido.

Ainda pendente (não implementado nesta rodada): oversampling 1x/2x, Dual IR, modo DSP com slots travados, os quatro pedais clássicos (`OD Green`, `Germ Fuzz II`, `Gate Fuzz`, `HW Dist`), EQ paramétrico.

---

## 12. Isolamento mecânico de temas — v0.1 (26/11)

Rodrigo apontou que as mudanças visuais alcançaram o branch escuro validado,
justamente o que devia ficar congelado. Correção aplicada e arquivada em
`releases/v0.1/` (APK + fonte + VERSION.md), sem instalação no dispositivo.

**Regra operacional:** tema e layout se encontram **apenas no ponto de composição**.
Nenhum composable de tela lê `isDarkTheme` internamente.

- **Escuro restaurado ao original:** HUD `48kHz / 240f  DSP %  %.1fms` e gradiente na
  `MainActivity.kt`; `CenasScreen.kt` com 12 cores carbono fixas, borda 2.dp na cor da
  categoria, slot `#0F1217`, lista de DSP sem COMP e inspetores sem ramificações;
  `RotaryKnob.kt` com o corpo usinado original.
- **Claro isolado em arquivos próprios:** `ui/screens/CenasLightScreen.kt` (subpacote
  `...screens.light`, com todos os símbolos privados), `MinimalHudLight.kt`,
  `RotaryKnobLight.kt` e `CompressorKnobRack.kt`. Nenhum deles lê tema.
- **Namespace separado:** o subpacote foi necessário porque `private` de topo de arquivo
  ainda colide com declarações públicas de mesmo nome no pacote pai.
- **`MainActivity.kt`:** escolhe `CenasScreen` (escuro) ou `CenasLightScreen` (claro) por
  `uiState.isDarkTheme`; o escuro não recebe mais os callbacks do compressor.
- **Cores funcionais restauradas:** `StudioRackLightPalette` voltou aos valores originais
  de pedal/head/cab/chorus/delay/reverb; `CenasCategory` segue intacta e é a fonte dos cartões.
- **Globais permanecem globais por decisão explícita:** `MAX_SLOTS=6`, `MAX_CHAIN_NODES=8`,
  compressor como nó 9, parâmetros e perfil persistidos. Não são feature de tema.

Build: `BUILD SUCCESSFUL in 46s`. Nenhum dispositivo recebeu este APK.

---

## 14. Skeuomorphismo do modo claro — v0.4 (26/11)

Rodrigo corrigiu a direção: a v0.2 era só paleta e a v0.3 ainda não era skeuomorphismo
real. Referência gerada em `releases/v0.4/referencia_skeuo.png`: faceplate creme
anodizado com micro-escovado, piping dourado, parafusos fendidos, tweed, knobs de
baquelite preta com ponteiro chicken-head, anéis esmaltados por categoria, toggles
dourados e LED jewel vermelho.

Regras aplicadas **somente no claro**:

- Materiais em `ui/theme/LightMaterials.kt`: faceplate escovado, poço rebaixado,
  trilho dourado, tweed, switch físico, parafuso com fenda e LED jewel.
- Knobs em `RotaryKnobLight.kt`: corpo de baquelite, colarinho dourado, estrias,
  reflexo especular, ponteiro chicken-head com sombra, arco ativo e anel esmaltado
  na cor da categoria. Física e formato de valor inalterados.
- Cartões em `CenasLightScreen.kt`: borda na cor da categoria — PEDAL azul, AMP bege,
  HEAD âmbar, CAB_IR vermelho, RIG verde, DSP ciano. Dourado fica no piping interno.
- Chips de perfil/GATE em `CompressorKnobRack.kt`: switches metálicos com relevo.
- Slot `+` com textura tweed.
- Estrutura, slots, HUD, categorias e branch escuro intactos. Verificado no aparelho
  em retrato e paisagem; build `BUILD SUCCESSFUL`.

---

## 15. Clique do cartão no claro — v0.5 (26/11)

Regressão encontrada no teste: depois do skeuomorphismo, tocar no cartão do módulo
não trocava o tone stack; só funcionava ao tocar em um controle interno. Causa:
o `clickable { onSelect() }` ficou apenas no bloco do nome do modelo. Corrigido com
`clickable` no `Column` raiz dos dois `RackModuleCard` do claro. Validado no aparelho:
toque em `#2 PEDAL` trocou o inspetor para `PRE/BASS/MID/TREB/MSTR`.

## 13. Critérios de aceite

- Modo claro não mostra nenhuma das cores escuras fixas antigas em CENAS.
- Categorias mantêm as cores funcionais originais.
- Retrato e paisagem têm layouts próprios, não um esticado.
- Paisagem mostra 6 slots sem scroll forçado.
- Tone stack em paisagem contém knobs + controles rápidos, sem faixa extra.
- HUD mostra só ponto, taxa e DSP%.
- Oversampling alterna só por toque e nunca oscila sozinho.
- Nenhum xRun aparece em uso normal no Poco C71 após as mudanças.
- Cena DSP aceita qualquer combinação `conteúdo × tamanho de rede`; recusa com mensagem clara modelo amp-only sem `isFullRig` quando o slot `CAB` está bloqueado.
- Trocar o modelo base entre `FULL RIG` e `AMP + CAB` nunca deixa a cena em estado inválido: o slot `CAB` muda de "embutido" para "convolver" sem perder os 4 DSPs.

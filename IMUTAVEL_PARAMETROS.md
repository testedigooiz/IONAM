# IMUTÁVEL PARÂMETROS — CORDEX

**LEIA ANTES DE CADA TASK. Sem exceção.**
Última atualização: 2026-11-29 · estado do app: v0.10

Este documento é a autoridade sobre o que **não se mexe** e sobre **como agir**.
Se ele entrar em conflito com qualquer outro handoff, **ele vence**.
Se algo aqui precisar mudar, Rodrigo diz explicitamente e este arquivo é editado **antes** da task.

---

## 0. REGRAS DE CONDUTA (as que foram quebradas — não repetir)

1. **Só codar com ordem explícita.** Se houver qualquer dúvida, pergunte e **espere**. "Acho que é isso" não é ordem.
2. **"Desenhar" ≠ codar.** Quando Rodrigo pede para desenhar/mostrar, a entrega é um mockup visual (SVG/widget), **nunca** edição de arquivo do app.
3. **Não instalar APK sem ordem explícita.** Compilar é permitido; instalar no aparelho, não.
4. **NUNCA abrir, ler ou copiar do projeto do Antigravity** (`C:/Users/Rodrigo/.gemini/antigravity/scratch/tone3000-plugin`) sem autorização explícita na hora. Nem "só para conferir". A única pasta que se mexe é `C:/Users/Rodrigo/Documents/workbuddyversioncordex`.
5. **Não escolher "a melhor opção".** Fazer exatamente o que foi mandado, mesmo que pareça menos eficiente. Se houver alternativa melhor, **mencionar e esperar**.
6. **Reverter = voltar ao que Rodrigo mostrou**, não ao "original do projeto". Conferir sempre contra a **screenshot de referência** antes de dizer que algo foi restaurado.
7. **Não tocar no que não foi pedido.** Uma task = um escopo. Se outro arquivo precisar mudar, perguntar primeiro.
8. **Ao propor qualquer feature/mudança/spec, mostrar também o mockup da GUI.** Nunca só texto.
9. **Não dizer "pronto" sem verificar.** Build + print no aparelho quando a mudança é visual. Se não deu para verificar, dizer isso explicitamente.
10. **Se quebrou algo, dizer na primeira frase.** Não esconder erro dentro de relatório de sucesso.

---

## 1. PARÂMETROS NUMÉRICOS IMUTÁVEIS

Confirmados em `include/engine_types.h` e `model/RigModels.kt` em 2026-12-04:

| Constante | Valor | Significado |
|---|---:|---|
| `MAX_SLOTS` | **32** | slots NAM/efeito independentes no motor |
| `MAX_CHAIN_NODES` | **40** | máximo de nós escalonados na cadeia |
| `NODE_ID_COUNT` | **38** | namespace de IDs (`0..31` slots, `32 chorus`, `33 delay`, `34 reverb`, `35 compressor`, `36 whammy`, `37 octaver`) |
| `MAX_CHAIN_SLOTS` (Kotlin) | **32** | cartões na UI, por compatibilidade com cenas salvas |
| Telemetria JNI | **13 floats** | `TELEMETRY_VISIBLE_SLOTS = 4` — offsets não podem mudar |
| Taxa de amostragem padrão | **48 kHz** | 96 kHz só por oversampling ativo |
| Buffer / latência | **240 frames / ~5 ms** | `PerformanceMode::LowLatency`, `SharingMode::Exclusive` |

- `setUnifiedChainOrder` **recusa** array com `count > MAX_CHAIN_NODES` ou ID inválido — nunca trunca em silêncio.
- `resolveNativeNamSlot` e `pushSceneToNative` mapeiam `slotIndex` para a faixa nativa com `% 32`.
- ⚠️ `CORDEX_MASTER_HANDOFF.md` diz `MAX_SLOTS=4` / `MAX_CHAIN_NODES=7` — **está DESATUALIZADO**. Os valores acima são os reais.

---

## 2. TEMA ESCURO — CONGELADO

- **Nenhuma cor, token, disposição ou layout do modo escuro pode mudar** sem decisão explícita de Rodrigo em documento separado.
- `CenasScreen.kt` tem **duas funções de card diferentes**, ambas agora no formato de 3 faixas (v0.10): `RackModuleCard` (retrato) e `RackModuleCardLandscape` (paisagem). Não fundir, não apagar nenhuma.
- Tone stack do escuro: **PRE / BASS / MID / TREB / MSTR + GATE + EQ**, nas duas orientações. Já foi perdido uma vez — **nunca mexer**.
- HUD do escuro é o original: `48kHz / 240f  DSP %  %.1fms` com gradiente. A regra do HUD minimalista vale **só para o claro** (v0.1 restaurou o escuro).
- Paletas `DarkSilverOlivePalette` e `StudioRackDarkPalette`: valores intactos.
- `RotaryKnob.kt` / `AmpKnob`: corpo usinado original, física intacta.
- `MainActivity.kt`: é o **único** ponto que decide o tema. Nenhum composable de tela lê `isDarkTheme`.
- **Isolamento mecânico:** preferir composables separados para o claro (`CenasLightScreen.kt`, `MinimalHudLight.kt`, `RotaryKnobLight.kt`, `CompressorKnobRack.kt`) em vez de editar arquivo usado pelo escuro.

---

## 3. TEMA CLARO — É O MODO DE DESENVOLVIMENTO

- Toda feature nova nasce **primeiro e somente** em `darkTheme = false`. Levar ao escuro exige ordem explícita.
- Nova funcionalidade nova no claro = arquivo novo ou composable novo. Nunca alterar o caminho do escuro "por consequência".
- Cores permitidas no claro são **novas**, não versões claras/desaturadas das atuais, nem degradês copiados.
- Base atual do claro (v0.6+): `#EDF0F7` fundo, `#ECEEF5` faixas, `#DEE0E8` botões, `#2D6CDF` acento.
- `LightMaterials.faceplate` = `Brush.verticalGradient(Cream, Ivory, Ivory, IvoryShade)` — **não pintar de amarelo/branco por cima**. Já foi tentado e rejeitado.

### Cores funcionais de hardware — IMUTÁVEIS (`CenasCategory` & Tipos)

| Categoria / Tipo | Corpo Sólido Único | Tinta | Acento / Borda (`Cor X`) |
|---|---|---|---|
| PEDAL (Overdrive / Genérico) | verde `#1E6F3A` | `#FFFFFF` | `#4ADE80` |
| PEDAL (Booster / Clean Boost) | vinho vivido `#B8144E` | `#FFFFFF` | `#F472B6` |
| PEDAL (Distortion Classic) | laranja `#C84A12` | `#FFFFFF` | `#FB923C` |
| PEDAL (Distortion High Gain — Pro Co RAT) | creme marfim `#EAE2CC` | `#14120E` | `#FACC15` |
| PEDAL (Fuzz) | vermelho rubi `#9E1B24` | `#FFFFFF` | `#FB7185` |
| PEDAL (Flanger) | magenta `#7D266B` | `#FFFFFF` | `#E879F9` |
| PEDAL (Pre Amp) | oliva musgo `#5B8728` | `#FFFFFF` | `#A3E635` |
| PEDAL (Noise Gate) | ardósia fria `#526075` | `#FFFFFF` | `#CBD5E1` |
| AMP (Desenho Mestre — Fender Silverface) | aço escovado `#B8C0C8` (rajaduras horizontais metálicas) | `#0D1117` | `#DCE3EA` |
| HEAD (Desenho Mestre — Marshall, incl. High Gain) | dourado escovado `#C29838` (rajaduras horizontais metálicas) | `#12100B` | `#F2CA63` |
| CAB / IR (Desenho Mestre — Madeira & Preto Vintage) | marrom listrado `#4E2C1A` (+ barra preta `#0B0E14`) | `#FAF5EF` | `#C48B5C` |
| RIG | ardósia `#475569` | `#FFFFFF` | `#CBD5E1` |
| DSP (Chorus / Delay / Reverb / Comp) | ciano `#0D7490` / azul `#1D4B8F` / roxo `#5B3B8C` / aço `#4E607A` | `#FFFFFF` | `#22D3EE` / `#60A5FA` / `#A78BFA` / `#94A3B8` |
| DSP (Whammy / Octaver) | índigo `#4338CA` / turquesa `#0D9488` | `#FFFFFF` | `#818CF8` / `#5EEAD4` |

**Proibição absoluta:**
- **Cores fixas de Overdrive, Fuzz e Distorção:** `Overdrive` é **sempre verde** `#1E6F3A` independente do ganho; `Fuzz` é **sempre vermelho** `#9E1B24`; `Distorção Clássica` é **sempre laranja** `#C84A12`; e `Distorção High Gain` usa o card inspirado no **Pro Co Whiteface RAT** (creme `#EAE2CC` com tinta `#14120E` e acento amarelo `#FACC15`, nunca preto puro para não sumir no fundo escuro nem colidir com outros módulos). Ao importar um `.nam`/`.json` sem distinção entre clássico e high gain no JSON (ou em `Pedais`), o usuário deve escolher no prompt antes de finalizar a importação.
- **Uniformidade dos Desenhos Mestres:** Todos os modelos **AMP** usam o mesmo desenho mestre prata escovado (`#B8C0C8` + rajaduras horizontais metálicas + `ComboAmpIcon`) e todos os modelos **HEAD** (inclusive High Gain) usam o mesmo desenho mestre dourado escovado (`#C29838` + rajaduras horizontais metálicas + `HeadAmpIcon`). Nunca customizar cor/forma individual por modelo de Amp/Head e nunca usar azul/ciano no card **AMP**.
- **CAB Mestre com Falantes Dinâmicos via JSON:** Todos os modelos **CAB / IR** mantêm o mesmo corpo marrom listrado `#4E2C1A` com ícone quadrado. A quantidade de falantes no ícone (`1x1`, `1x2`, `2x1` ou `2x2` padrão) só pode ser alterada se essa informação existir dentro dos metadados **JSON** do arquivo `.nam`/`.json` (nunca inferida pelo nome do arquivo).
- **Zero fundos ou textos transparentes/translúcidos** (`opacity-*`, `rgba`, `alpha`, `backdrop-blur`, `.copy(alpha=...)`) em cards, selos/badges, rótulos, botões, modais, etapas ou knobs (ex.: Remover em vermelho sólido `#B91C1C` com texto `#FFFFFF`; Beta Lab em azul sólido `#0369A1` com texto `#FFFFFF`; modais e barras em `#07090D`/`#0B0E14`/`#12151A` 100% opacos).
- **Cor única (`Cor X`) em todo o conjunto:** Se um módulo tem `Cor X`, o cabeçalho do inspetor, os chips ativos e **todas as seções de seus knobs** (`IN`, `BASS`, `MID`, `TREB`, `OUT`, `CAPTURAS`, `GATE`, `DSP`) usam a mesma `Cor X` (`accentBorder`) 100% sólida.

---

## 4. CARD DE MÓDULO — FORMATO IMUTÁVEL CONSOLIDADO

Aplicável em **todas as telas e resoluções** (Web Preview e App Android em modo estritamente paisagem):

1. **Piso Mínimo Inviolável:** Largura de referência `168 px/dp` (grade 3×3 para 9 módulos + `IN` + `OUT` em `820×360`), altura mínima absoluta **`64 px/dp`** (`42 px/dp` de miolo + `22 px/dp` na barra inferior de bypass) e raio `16 px/dp` com borda `1.5 px/dp`. Nunca comprimir abaixo desse piso em viewports baixos (usar rolagem interna apenas no palco da cadeia).
2. **Cabeçalho Interno (Mínimo):** Apenas ícone grip de 6 pontos + `#N` à esquerda e rótulo curto da categoria (`PEDAL`, `AMP`, `HEAD`, `CAB`, `DSP`) à direita. Proibido adicionar `✕`, selos `FULL/SLIM/A1/A2` ou badges extras dentro do card.
3. **Miolo Único + Ícone de Referência Ampliado:** Ícone vetorial ampliado à esquerda (**`30 px/dp`** no compacto/celular e **`38 px`** no desktop; `24 px/22 dp` no cabeçalho do inspetor) ao lado do nome do modelo em até **2 linhas** (`10px`, entrelinha `11.5px`, negrito). Zero segunda linha de subtexto ou status. Cards em bypass (`OFF`) mantêm 100% da cor sólida e listras originais, sinalizando `OFF` apenas na borda `#475569` e na barra inferior de bypass.
4. **Barra Inferior de Bypass (Preto Vintage 100% Sólido `#0B0E14`, borda `#05070A`):** Toda a faixa inferior é tocável para alternar bypass, sem LED separado à esquerda; FootSwitch circular central abriga o LED sólido piscando quando **`ON`** (estático `#334155` quando `OFF`) e texto monoespaçado **`ON` / `OFF`** (`#64748B` quando `OFF`) à direita.

---

## 5. ÁUDIO / DSP — INVIOLÁVEL

- Não alterar DSP/routing validado (`rig_engine.cpp`, `oboe_audio_host.cpp`, JNI) além do estritamente necessário para feature autorizada.
- **Nenhum malloc, lock, I/O ou exceção no callback de áudio.**
- Telemetria é sempre real: `dspLoadPercent`, `xRunCount`, `latencyMs`. Nunca animação fictícia.
- Troca de modelo é **atômica**: motor prepara o novo antes de comutar.
- Buffer pré-alocado, `prepare()` fora do callback, NEON/FMA, ring com máscara, micro-fade e reset de estado na troca.

---

## 6. TIPOGRAFIA / TEXTO

- Números em tela: `fontFamily = FontFamily.Monospace`, `fontFeatureSettings = "tnum"`.
- `maxLines = 1`, `softWrap = false` em rótulos de slot, HUD e telemetria.
- `AmpKnob` (escuro) e `AmpKnobLight` (claro) têm a **mesma física**; mudar só aparência, nunca o gesto ou o formato do valor.

---

## 7. LAYOUT CENAS

- **Retrato:** grade 2 colunas compacta + tone stack inferior + navegação preservada. Mínimo **6 slots visíveis**.
- **Paisagem:** faixa superior **única** (HUD + fase, seletor 200 dp, `Cena:`, `A | B | C`, spacer, `Salvar` com ponto de dirty) + **três colunas** (2 de módulos + tone stack ao lado).
- Tone stack ocupa ~**30% da largura**, contém os 5 knobs **e** `GATE`, `1x/2x`, `+ IR B`. **Sem faixa extra** de controles rápidos — rejeitado.
- HUD do **claro**: só taxa (`48 kHz` / `96 kHz`), `DSP %` e um ponto de estado. Sem xRun numérico, sem `240f`, sem `ms`, sem badges. Detalhes na aba MONITOR.

---

## 8. DECISÕES TRAVADAS

### Oversampling
- `1x / 48 kHz` = padrão. `2x / 96 kHz` = exceção por slot NAM ativo.
- **Sem 1,5x.** `4x` somente offline/configuração.
- Alterna **só por toque**, estado persistente. Se `xRunCount` subir ou DSP passar do limite → cai para `1x (auto)` e **trava** até toque manual. Sem oscilação.
- FIR halfband polifásico a 96 kHz, transição 20–24 kHz. Palco 31 taps, estúdio 63 taps.

### Dual IR (condicionada)
- Só faz sentido para trocar/blendar gabinete sem pagar segundo NAM. Se o modelo já traz o gabinete, é redundante → descartar.
- IR única por padrão; `+ IR B` revela `BLEND`, `MIC A`, `MIC B`; ao remover B, blend desaparece.
- Convolução **híbrida obrigatória**: cabeça FIR direta 1024 taps + cauda particionada FFT. FIR temporal pura de 24k taps é inviável.
- IRs estéreo proibidas na v1. Se DSP/xRun apertar, **IR B cai primeiro** e trava até toque manual.
- `NODE_DUAL_IR = 7` — ⚠️ conflita com `delay = 7` em `NODE_ID_COUNT`. **Não implementar sem resolver essa colisão primeiro.**

### Modo DSP
- É uma **flag de cena** (`SceneMode.DSP`), não aplicativo separado. Vale só no claro.
- 6 slots: `AMP` (NAM FULL RIG) + `CAB` (gabinete embutido, sem convolver) travados + 4 DSP livres.
- Sem segundo NAM e sem IR externa na v1.
- `FULL RIG` descreve **conteúdo**; `A1/A2 · SLIM/LITE/FULL` descreve **tamanho da rede**. Eixos diferentes.
- Aviso de orçamento (80%) só no painel DSP — nunca na HUD.

---

## 9. ESTADO ATUAL

- **v0.10** (2026-11-26): cards do escuro em 3 faixas, retrato e paisagem; tone stack intacto; claro intacto.
- APK: `releases/v0.10/cordex-v0.10-cards-3-faixas.apk` (instalado e verificado no aparelho).
- Build: `cd android && ./gradlew assembleDebug --offline --console=plain`.
- ADB (Git Bash): PATH `/c/Users/Rodrigo/AppData/Local/Android/Sdk/platform-tools` e `MSYS_NO_PATHCONV=1` para `/sdcard`.
- ⚠️ `.gitignore` com `*.xml` e `*.png` sem barra ignora `AndroidManifest.xml`, `res/values/strings.xml`, drawables e mipmaps. **Corrigir antes de `git add .`.**

---

## 10. CHECKLIST — 30 SEGUNDOS ANTES DE CADA TASK

- [ ] Li este arquivo inteiro.
- [ ] Sei exatamente o que Rodrigo mandou — e o que ele **não** mandou.
- [ ] Vou mexer **só** na cópia de trabalho. Não vou abrir o Antigravity.
- [ ] A mudança é visual? Vou mostrar mockup **antes** de codar.
- [ ] Toca o tema escuro, DSP, JNI, knob ou category color? → **parar e perguntar**.
- [ ] Vou instalar no aparelho? → **preciso de ordem explícita**.
- [ ] Depois: build + verificação visual (print) + dizer o que **não** foi tocado.

---

## FONTES

- `CORDEX_MASTER_HANDOFF.md` (visão técnica; seção de capacidade desatualizada)
- `CORDEX_IMPLEMENTATION_HANDOFF.md` (decisões travadas, seções 1–15)
- `CORDEX_LIGHT_MODE_PLAN.md` (migração do claro, isolamento do escuro)
- `releases/v0.10/VERSION.md` e `releases/v0.1/` a `v0.9/` (histórico de aceite/rejeição)
- Valores de capacidade confirmados diretamente em `include/engine_types.h` e `model/RigModels.kt`

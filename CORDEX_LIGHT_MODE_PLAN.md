# CORDEX — Plano histórico do modo claro

> **Arquivo histórico, não é uma especificação vigente.** O plano abaixo registra uma proposta anterior e não descreve necessariamente a implementação atual. Para o estado do produto e a arquitetura atual, consulte [CURRENT_HANDOFF.md](CURRENT_HANDOFF.md) e o código-fonte.

**Data do plano original:** 2026-11-24
**Escopo original:** estender a identidade clara à aplicação sem conflito com o modo escuro.

Este plano é mantido apenas como histórico. Suas decisões e tarefas devem ser verificadas contra a implementação atual antes de qualquer reutilização.

---

## 1. Princípio central

O modo escuro continua **intocável** em valores e composição. O modo claro é **o modo de desenvolvimento**: é nele que novas funções e novos layouts são adicionados, com identidade própria e tokens novos.

Toda feature nova desta fase nasce primeiro — e por enquanto somente — em `darkTheme = false`. Levar uma feature ao escuro exige decisão explícita futura, não migração automática.

Nada de `if (isDark)` espalhado pelas telas. A seleção acontece em **uma camada de tokens**, e as telas consomem tokens semânticos.

```
Modo escuro  ─┐
              ├─> Tokens semânticos ─> componentes ─> telas
Modo claro   ─┘
Categorias funcionais ──────────────> cartões/LEDs (inalteradas)
```

---

## 2. Diagnóstico atual

Ocorrências de `Color(0xFF...)` encontradas na camada UI da cópia:

| Arquivo | Ocorrências | Problema principal |
|---|---:|---|
| `theme/StudioRackTheme.kt` | 64 | Paleta clara atual é cinza-azulada, versão desbotada do escuro |
| `screens/CenasScreen.kt` | 37 | 12 cores escuras privadas fixas, 6 categorias, ícones e cores avulsas |
| `screens/MonitorScreen.kt` | 13 | LEDs/meters com cores cruas em vez de tokens |
| `components/RackComponents.kt` | 12 | Gradientes e textos escuros fixos |
| `screens/AcervoScreen.kt` | 11 | Texto fixo e cores de categoria duplicadas |
| `components/TunerSheet.kt` | 9 | Texto de botão e fundo fixos escuros |
| `components/MetronomeSheet.kt` | 8 | LED e texto fixos |
| `screens/InicioScreen.kt` | 4 | Cores de rota fixas |
| `components/HardwareMeterBar.kt` | 4 | LED de meter cru |
| `components/VariantPickerDialog.kt` | 2 | Texto fixo |
| `components/RotaryKnob.kt` | 1 | Corpo do knob fixo |

Conclusão: não é só CENAS. O modo claro hoje é uma mistura de painel claro com ilhas escuras herdadas do tema escuro.

---

## 3. Nova base clara

| Papel | Valor | Uso |
|---|---|---|
| Porcelana | `#F3EEE5` | fundo / chassis |
| Papel | `#FBF8F1` | painéis, cartões, sheets |
| Tinta | `#20283A` | texto principal |
| Grafite | `#6E6458` | borda, texto secundário, trilha |
| Cobre | `#B4532A` | acento ativo, seleção, LED ativo |

Regras:

- são cores **novas**, não versões claras do cinza-azul atual;
- sem degradês copiados do escuro;
- profundidade vem de borda, chamfer e sombra funcional leve — não de gradiente decorativo;
- `oledBg` pode continuar escuro porque é display/medidor, não chassis.

### Cores funcionais preservadas

`CenasCategory` permanece intacta nos dois temas:

| Categoria | Cor de preenchimento |
|---|---|
| PEDAL | `#0070E0` |
| AMP | `#E8DEC3` |
| HEAD | `#F59E0B` |
| CAB IR | `#DC2626` |
| RIG | `#059669` |
| DSP | `#0891B2` |

`StudioRackPalette` continua responsável por LEDs, meters e acessos. `CenasCategory` continua sendo a única fonte dos cartões de módulo.

---

## 4. Camadas de migração

### Camada A — tokens

Arquivo: `ui/theme/StudioRackTheme.kt`

Ações:

- substituir `LightBrushedAluminumPalette` pela nova paleta clara;
- adicionar tokens semânticos faltantes:
  - `surfacePage`, `surfacePanel`, `surfaceRaised`;
  - `inkPrimary`, `inkSecondary`, `inkMuted`;
  - `outline`, `outlineStrong`;
  - `accentActive`, `accentSubtle`;
  - `oledBg`, `oledBorder`, `oledInk`;
  - `ledActive`, `ledBypass`, `ledWarn`, `ledClip`, `ledStandby`.
- valores do modo escuro permanecem iguais aos atuais.

### Camada B — componentes

Arquivos:

- `RackComponents.kt`
- `RotaryKnob.kt`
- `HardwareMeterBar.kt`
- `TunerSheet.kt`
- `MetronomeSheet.kt`
- `VariantPickerDialog.kt`

Ações:

- trocar texto/branco fixo por `inkPrimary`/`inkSecondary`;
- trocar fundo escuro fixo por `surfacePanel` ou `oledBg`, conforme função;
- trocar LEDs crus por tokens de LED;
- `RotaryKnob`: mudar apenas corpo/trilha; **não mexer na física**;
- `RackComponents`: remover gradientes escuros fixos, usar superfície plana + borda;
- manter `maxLines = 1`, `softWrap = false`, `tnum`.

### Camada C — telas

Arquivos:

- `MainActivity.kt`
- `InicioScreen.kt`
- `CenasScreen.kt`
- `AcervoScreen.kt`
- `MonitorScreen.kt`

Ações:

- `MainActivity`: HUD minimalista já definido; trilho e navegação passam a usar tokens;
- `CenasScreen`: criar `CenasPalette` local escolhida via `CompositionLocal`; no branch escuro, manter exatamente as cores privadas e o layout atuais; no branch claro, usar os novos tokens e o novo layout. Não apagar nem reorganizar nada no branch escuro;
- `AcervoScreen`: manter cores de categoria como função; trocar texto fixo por tokens;
- `MonitorScreen`: OLED continua escuro, moldura e labels passam a tokens claros; LEDs vêm de `StudioRackPalette`;
- `InicioScreen`: cores de rota (BT/ausente/OK) passam a tokens de LED, não cores literais.

### Camada D — isolamento

Regra de ouro: **uma única decisão de tema**.

- `StudioRackTheme(darkTheme)` escolhe as paletas.
- `CompositionLocalProvider` distribui tokens.
- Telas nunca comparam `isDark` para escolher cor de superfície.
- Exceção permitida: categorias funcionais, que usam `CenasCategory` diretamente.

---

## 5. Responsividade por aba

### INICIO

- Retrato: cards empilhados, controles de I/O em blocos largos.
- Paisagem: duas subcolunas — I/O + tuner/metrônomo de um lado, cenas salvas e atalhos do outro.
- Mesma hierarquia: standby, I/O, master, atalhos.

### CENAS

Conforme handoff: retrato 2 colunas + tone stack inferior; paisagem faixa única + 2 colunas de módulos + tone stack ~30%.

Adendo — cena DSP (só no branch claro):

- a cena DSP usa o mesmo esqueleto de CENAS, mudando apenas a regra dos slots;
- `AMP` e `CAB` são dois cartões travados, sem gesto de arrastar/remover;
- `AMP` mostra dois eixos no cartão: conteúdo (`FULL RIG` / `AMP ONLY`) e tamanho de rede (`A1/A2 · SLIM/LITE/FULL`);
- `CAB` mostra `embutido` quando FULL RIG, ou `IR externa` quando o convolver existir;
- os 4 slots DSP seguem livres, com o mesmo comportamento de cartão da cena normal;
- o aviso de orçamento (`DSP 78%` · `+0,3 ms` · `use ECO`) aparece no painel/tone stack, nunca na HUD;
- já que os 2 slots travados não podem ser reorganizados, o espaço liberado vai para os 4 DSPs, não para novas faixas;

### ACERVO

- Retrato: filtros em chip row, lista de grupos com cards largos.
- Paisagem: filtros na lateral esquerda, grade de grupos de 2–3 colunas.
- Badges de categoria continuam funcionais.

### MONITOR

- Retrato: `LazyColumn` com telemetria, master I/O e 4×2 medidores.
- Paisagem: layout compacto sem scroll, telemetry + medidores lado a lado.
- Valores numéricos com `tnum`.

---

## 6. Ordem de execução

1. Congelar paleta clara em `StudioRackTheme.kt`.
2. Criar `CenasPalette` e eliminar cores privadas de `CenasScreen.kt`.
3. Migrar componentes compartilhados (RackComponents, RotaryKnob, MeterBar).
4. Migrar `MainActivity` e o HUD.
5. Migrar `InicioScreen`.
6. Migrar `AcervoScreen`.
7. Migrar `MonitorScreen`.
8. Migrar sheets (Tuner, Metronome, VariantPicker).
9. Ajustar layouts responsivos por aba.
10. Rodar build e testar retrato/paisagem no Poco C71.

---

## 7. Isolamento do modo escuro — CONGELADO

**Regra absoluta de Rodrigo: não mexer no tema escuro nem no layout dele.**

- Não alterar nenhum valor de `DarkSilverOlivePalette`.
- Não alterar nenhum valor de `StudioRackDarkPalette`.
- Não alterar o layout atual de nenhuma tela no modo escuro — incluindo CENAS, que mantém grade, cabeçalho, tone stack e navegação exatamente como estão.
- Não alterar física dos knobs.
- Não alterar DSP, JNI, Oboe ou routing.
- Toda mudança de layout desta iniciativa vale somente para `darkTheme = false`.
- Se parece haver necessidade de mudar algo no escuro, **parar e registrar decisão explícita antes** — não mudar por consequência da migração clara.

### Mecanismo de isolamento

1. `StudioRackTheme(darkTheme)` continua sendo o único ponto de escolha de paleta.
2. Telas com layout novo recebem composables **separados para o claro** — por exemplo `CenasLightScreen` — enquanto o composable atual permanece intacto para o escuro.
3. O roteamento por tema acontece no ponto de composição da tela, nunca dentro dos componentes compartilhados.
4. Componentes compartilhados só ganham parâmetros/tokens novos se o caminho escuro continuar com os valores atuais por padrão.
5. Features novas são habilitadas por branch claro. Não usar flag global que altere comportamento no escuro.
6. Se uma mudança tocar um arquivo usado pelo escuro, ela precisa passar por verificação explícita: compilar, alternar tema e comparar visualmente com o build atual.

Na prática: **duplicar para inovar no claro é preferível a modificar o composable usado pelo escuro.**

---

## 8. Critérios de aceite

- No branch escuro de `CenasScreen.kt`, as cores privadas atuais permanecem exatamente como estão.
- Nenhum texto branco fixo permanece no branch claro dos componentes compartilhados.
- Categorias mantêm as mesmas cores funcionais nos dois temas.
- Alternar tema troca tokens e, onde decidido, o branch de layout; o branch escuro permanece exatamente como hoje.
- As quatro abas usam a mesma base porcelana/papel/tinta/grafite/cobre.
- Retrato e paisagem têm composições próprias, sem esticar.
- HUD permanece minimalista em todas as abas.
- Build compila e não há regressão de DSP/telemetria.

---

## 9. Pendência de dispositivo

Ao testar o APK no Poco C71:

- medir o espaço lateral direito que sobrou no mockup de paisagem;
- redistribuir para cards/tone stack antes de criar novas faixas;
- confirmar 6 slots visíveis em CENAS paisagem;
- confirmar contraste da tinta sobre porcelana sob luz ambiente;
- validar que o cobre não se confunde com LEDs de clip/warn.

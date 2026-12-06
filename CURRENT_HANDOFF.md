# IONAM — Handoff da versão atual

- **Data:** 2026-12-05
- **Versão Android configurada:** `1.0.0` (`versionCode 1`)
- **Repositório:** `testedigooiz/IONAM`
**Escopo:** estado de desenvolvimento em `main`; o pipeline atual produz APKs de depuração.

Este documento substitui os handoffs CORDEX anteriores. O código é a fonte de verdade para valores e comportamento; consulte [TECHNICAL_REFERENCE.md](TECHNICAL_REFERENCE.md) para contratos que devem coincidir entre Kotlin, JNI e C++.

## Descrição do produto

IONAM é um processador de guitarra com aplicação Android nativa e uma versão web. No Android, Kotlin/Jetpack Compose administra as telas e o estado, enquanto um motor C++20 usa Oboe e Neural Amp Modeler Core para processamento local de áudio. A versão web usa React, TypeScript e Web Audio.

## Funcionalidades desta versão

- **Início e áudio:** entrada/saída selecionáveis, controles independentes de mixer IN/OUT, fonte Test Riff, monitor de forma de onda IN/OUT, botão PLAY/STANDBY, modo ECO e acesso ao afinador e metrônomo.
- **Cenas:** cenas salvas, criação/renomeação/exclusão e subcenas A/B/C; cadeia visual com módulos e botão de inserção reposicionáveis por toque; seleção explícita de módulo e inspetor fechável. As categorias são Pedal, Amp + Cab, Amp Head, Cabinet/IR, DSP e Digital Chaos.
- **Módulos:** carregamento de modelos NAM e efeitos DSP; cartões de pedais, amplificadores e gabinetes com ícones; cartão DSP com slot, categoria e nome do efeito; bypass independente.
- **Controles de áudio:** Tone Stack por módulo, EQ e gate; parâmetros DSP para Chorus, Delay, Reverb, Compressor, Whammy e Octaver; telemetria de níveis, carga DSP, latência e xruns.
- **Acervo:** importação de arquivos `.nam` e arquivos compactados suportados, agrupamento de variantes, busca, categorias e favoritos.
- **Ferramentas:** afinador cromático com calibração, transposição e detecção YIN otimizada; metrônomo com BPM, compasso, tap tempo e iniciar/parar.
- **Web:** telas Início, Cenas, Acervo e Monitor, armazenamento local, gerenciamento de cenas, processamento de áudio no navegador e monitor de forma de onda.
- **Digital Chaos:** card informativo para futuros plugins CLAP e outros sons digitais. Não representa uma categoria NAM duplicada e ainda não carrega plugins.
- **Recursos Beta:** o registro de funcionalidades separa itens estáveis, Beta Lab e ferramentas internas; a disponibilidade continua sujeita aos gates existentes no código.

## Trabalho consolidado nesta versão

1. **Capacidade do motor e cadeia:** 32 estados de slot e até 40 nós ordenados por cadeia, com namespace separado para seis nós DSP globais. A interface JNI mantém o contrato de telemetria de 13 floats.
2. **DSP:** suporte de parâmetros e integração entre UI, ViewModel, JNI e motor nativo para Chorus, Delay, Reverb, Compressor, Whammy e Octaver.
3. **Cenas Android:** decomposição da tela em componentes; palco em três faixas, organização por toque, inserção/posicionamento de módulos, seleção explícita e fechamento do inspetor.
4. **Cards e inspeção:** identificação visual de módulos por categoria; o card DSP apresenta o efeito sem ícone e mantém o nome no centro do corpo do card, separado do controle de bypass.
5. **Mixer e monitoramento:** controles e roteamento IN/OUT separados, níveis de entrada/saída e indicadores de telemetria.
6. **Afinador e metrônomo:** layouts compactos alinhados ao preview web, preservando a captura/monitoramento do afinador e o motor de tempo do metrônomo.
7. **Persistência e biblioteca:** cenas, subcenas, parâmetros, acervo e preferências tratados pelas camadas de dados existentes no Android e na web.
8. **Web e integração:** ajustes de UI e cadeia mantêm o preview web alinhado ao fluxo de cenas e às funcionalidades compartilhadas.
9. **Test Riff:** fonte sintética de áudio conectada ao host nativo para testar o processamento sem depender de um sinal de instrumento.
10. **Monitor de onda:** snapshot de 128 amostras de entrada e saída processada, publicado pelo motor nativo com decimação e transportado por uma API JNI separada da telemetria existente; implementação equivalente de leitura no Web Audio.
11. **Afinador e controles:** janelas YIN reduzidas por decimação, filtragem de sinal e suavização; no Android, o knob mantém o valor acumulado durante o arraste e apresenta o número sobreposto enquanto o usuário ajusta.
12. **Taxonomia de equipamentos:** rótulos localizados para Pedal, Amp + Cab, Amp Head e Cabinet; a categoria duplicada Rig Completo foi removida dos seletores. IDs internos de NAM foram preservados para compatibilidade.
13. **Digital Chaos:** placeholder localizado com aviso de recurso futuro para CLAP e sons digitais; não atribui modelos Amp + Cab nem oferece carregamento não suportado.
14. **Distribuição e documentação:** build de teste com avisos de terceiros; README, handoff e referência técnica sincronizados com o código.

## Mapa do código

### Aplicativo Android — `android/app/src/main/java/com/tone3000/nam/`

| Área | Responsabilidade |
|---|---|
| `MainActivity.kt` | Entrada Android, coleta de estado, navegação e composição da aplicação. |
| `viewmodel/RigViewModel.kt` | Casos de uso, estado reativo, controle do motor, cenas, acervo, roteamento e persistência. |
| `model/RigModels.kt` | Tipos de domínio, estado das cenas/slots, DSP, rotas e telemetria. |
| `data/RigStorage.kt` | Leitura/gravação JSON de cenas e biblioteca; importação e metadados. |
| `data/NamGrouping.kt` | Agrupamento e resolução de variantes NAM. |
| `NativeRigBridge.kt` | API Kotlin da ponte JNI e conversão de telemetria. |
| `service/CordexAudioService.kt` | Serviço Android de primeiro plano para manter o processamento de áudio ativo quando permitido. |
| `ui/screens/InicioScreen.kt` | Tela inicial, estado de execução, I/O e atalhos. |
| `ui/screens/CenasScreen.kt` | Composição raiz da área de cenas. |
| `ui/screens/cenas/` | Palco, cadeia, cards, inspetor, cabeçalho, modais e ícones específicos de Cenas. |
| `ui/screens/AcervoScreen.kt` | Navegação, filtros e ações da biblioteca de modelos. |
| `ui/screens/MonitorScreen.kt` | Medidores e telemetria do motor. |
| `dsp/DspModuleRegistry.kt` e `dsp/DspInspectorPanel.kt` | Descritores de parâmetros e controles dos módulos DSP. |
| `ui/components/` | Knobs, medidores, ícones, afinador, metrônomo e componentes reutilizáveis. |
| `ui/theme/` e `ui/i18n/` | Tema visual e textos em português/inglês. |

### Motor nativo — `include/` e `src/`

| Área | Responsabilidade |
|---|---|
| `include/engine_types.h` | Capacidades, estados atômicos de slots, identificadores e telemetria. |
| `include/rig_engine.h`, `src/rig_engine.cpp` | Ordem da cadeia, processamento de slots, efeitos, EQ, gate e medição. |
| `include/oboe_audio_host.h`, `src/oboe_audio_host.cpp` | Ciclo de vida e callbacks dos streams de áudio Android via Oboe. |
| `src/nam_core_model.cpp` | Carregamento e execução dos modelos NAM. |
| `include/dsp_effects.h` | Tipos e processamento dos efeitos DSP nativos. |
| `include/bridge.h`, `src/bridge.cpp` | API estável entre comandos do aplicativo e motor. |
| `src/jni_bridge.cpp` | Conversão e transporte de chamadas/telemetria entre Kotlin e C++. |
| `CMakeLists.txt` | Build nativo C++20, integração NAM Core, Eigen, Oboe e teste smoke. |

### Aplicação web — `src-web/`

| Área | Responsabilidade |
|---|---|
| `App.tsx` e `screens/` | Navegação e telas web Início, Cenas, Acervo e Monitor. |
| `model/rigModels.ts` | Tipos e regras de estado compartilhadas pelo front-end. |
| `data/rigStorage.ts`, `data/namGrouping.ts` | Persistência no navegador, normalização e variantes. |
| `audio/webAudioRigEngine.ts` | Motor de áudio e ferramentas de metrônomo/afinação no navegador. |
| `dsp/` | Registro de efeitos, grafo Web Audio, controles e worklet de pitch. |
| `screens/cenas/` | Cadeia, posicionamento, seleção, inspeção e regras de cenas. |
| `components/`, `feature/`, `i18n/` | Controles reutilizáveis, gates de funcionalidade e localização. |
| `package.json`, `bun.lock`, `vite.config.ts` | Scripts, dependências e build Vite. |

## Build, validação e publicação

- Build Android de teste: `cd android; .\gradlew.bat --no-daemon :app:packageDebugDistribution`.
- APK: `android/app/build/outputs/apk/debug/app-debug.apk`.
- Pacote com avisos: `android/app/build/outputs/distribution/ionam-debug-distribution.zip`.
- Web: `bun run lint`, `bun run test` e `bun run build`.
- CI: `.github/workflows/apk.yml` roda em push para `develop` e `main`, ou manualmente, e publica um artefato debug.

**Limite de distribuição:** não há configuração de assinatura de produção nem workflow de Google Play/GitHub Release neste repositório. O artefato atual é para teste; a branch `main` representa o código promovido, não uma confirmação de APK assinado para loja.

### Validação local em 2026-12-05

- `:app:assembleDebug`: passou; gerou `android/app/build/outputs/apk/debug/app-debug.apk`.
- `npm test`: 13 testes passaram, incluindo casos de afinação com baixo/agudo, offset DC e harmônicos fortes.
- `npm run build`: passou; Vite reportou o aviso não bloqueante de chunk JavaScript acima de 500 kB.
- `git diff --check`: passou.
- APK instalado no aparelho conectado (`com.tone3000.nam`, versão `1.0.0`, `versionCode 1`).
- O type-check via `npm run lint` não foi repetido nesta rodada; o resultado anteriormente registrado antecede as últimas alterações.

## Pendências para quem continuar

- Fazer validação visual no aparelho para alterações de layout; a instalação foi confirmada, mas esta etapa não registrou inspeção visual das telas.
- Confirmar que o artefato de CI contém a mesma revisão publicada na branch.
- Não aumentar ou reordenar a estrutura JNI de telemetria sem atualizar Kotlin, C++ e os testes/conversores correspondentes.
- Antes de uma distribuição de produção, definir chave de assinatura segura, versão/código Android, processo de release e validação em dispositivos reais.

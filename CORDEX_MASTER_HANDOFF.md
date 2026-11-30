# CORDEX Audio Platform — Documento de Handoff Técnico Completo
**Tone3000 Guitar Processor & Neural Amp Modeler Host**
*Versão do Documento: 2.0 (Consolidado e Atualizado)*
*Data de Conclusão: Novembro de 2026*

---

## 1. Visão Geral do Projeto

O **CORDEX** (Tone3000) é uma estação de processamento de áudio digital (DSP) e host de modelos de inteligência artificial de amplificadores e pedais de guitarra baseados em **Neural Amp Modeler (NAM)** e **IRs (Impulse Responses)** em formato WAV, construída especificamente para a plataforma Android com foco em **ultra-baixa latência (< 5ms)**, confiabilidade de palco e ergonomia de uso tanto em **modo Retrato (Portrait)** quanto em **modo Horizontal (Landscape)**.

### Pilares de Engenharia
- **Áudio em Tempo Real:** Motor em **C++20** utilizando **Google Oboe** com backend AAudio/OpenSL ES direto nos buffers de hardware do dispositivo.
- **Processamento Neural:** Execução local de modelos NAM (.nam) com suporte a arquiteturas A1, A2 e modelos SLIM/LITE/FULL em inferência SIMD / NEON.
- **Interface Reativa:** Interface declarativa de alto desempenho construída em **Jetpack Compose**, com desacoplamento arquitetural completo entre orientações e paleta determinística por categoria funcional.

---

## 2. Estrutura Completa de Pastas e Arquivos

Abaixo está o mapeamento exaustivo de todos os diretórios e arquivos que compõem o ecossistema CORDEX:

```
tone3000-plugin/
├── .gitignore                          # Regras de exclusão Git (build, gradle, caches CXX, temporários)
├── CMakeLists.txt                      # Script de build CMake nativo (C++20, Oboe, bibliotecas estáticas)
├── CORDEX_MASTER_HANDOFF.md            # Documentação técnica mestre do projeto
├── test_rig_smoke.cpp                  # Teste de fumaça CLI em C++ para validação do pipeline de áudio
│
├── include/                            # Cabeçalhos públicos do motor C++
│   ├── bridge.h                        # Declarações da API de comunicação C/C++
│   ├── dsp_effects.h                   # Algoritmos de efeitos DSP (Noise Gate, Delay, Reverb, Overdrive)
│   ├── dsp_tonestack.h                 # Modelagem matemática de equalização de 3 bandas (Bass, Mid, Treble)
│   ├── engine_types.h                  # Estruturas de dados fundamentais (SlotState, Buffer, SampleRate)
│   ├── nam_core_model.h                # Definições do carregador e executor de redes neurais NAM
│   ├── nam_slot_interface.h            # Contrato de interface para slots da cadeia modular
│   ├── oboe_audio_host.h               # Classe controladora de streams Oboe (Input/Output callbacks)
│   └── rig_engine.h                    # Orquestrador central da cadeia de sinal e DSP
│
├── src/                                # Implementação do motor nativo C++
│   ├── bridge.cpp                      # Ponto de entrada de comandos entre runtime e motor
│   ├── jni_bridge.cpp                  # Ponte JNI conectando Kotlin/JVM diretamente ao C++
│   ├── nam_core_model.cpp              # Implementação de inferência de modelos neurais (.nam)
│   ├── oboe_audio_host.cpp             # Gerenciamento de ciclo de vida de streams AAudio de ultra-baixa latência
│   └── rig_engine.cpp                  # Processamento sequencial de slots, ToneStack, gating e roteamento
│
├── third_party/                        # Dependências nativas e modelos terceiros
│   ├── oboe/                           # Submódulo / biblioteca Google Oboe C++
│   └── NeuralAmpModelerCore/           # Núcleo open-source do motor de inferência NAM
│
├── test_samples/                       # Arquivos de teste e aferição de latência
│   ├── test_ir.wav                     # Resposta ao impulso de referência para calibração
│   └── sample_model.nam                # Modelo neural de validação interna
│
└── android/                            # Projeto Android (Gradle, Kotlin, Compose)
    ├── build.gradle.kts                # Configurações de compilação raiz do Gradle
    ├── settings.gradle.kts             # Módulos e repositórios do projeto Android
    ├── gradle.properties               # Otimizações de JVM e memória do Gradle Daemon
    ├── gradlew / gradlew.bat           # Gradle Wrapper executável
    └── app/
        ├── build.gradle.kts            # Configurações do módulo :app (Compose, NDK, dependências)
        ├── src/
        │   └── main/
        │       ├── AndroidManifest.xml # Manifesto com permissões RECORD_AUDIO, áudio USB, foreground service
        │       ├── assets/             # Modelos NAM pré-carregados e IRs padrão de fábrica
        │       ├── cpp/                # Vinculação CMake para o módulo Android
        │       │   └── CMakeLists.txt  # Configuração NDK específica do Android
        │       └── java/com/tone3000/nam/
        │           ├── MainActivity.kt # Atividade principal, rail responsivo e navegação
        │           ├── NativeRigBridge.kt # Declaração de métodos nativos externos (`external fun`)
        │           │
        │           ├── data/           # Camada de Dados e Persistência
        │           │   ├── NamGrouping.kt  # Agrupamento inteligente de variações de modelos (.nam)
        │           │   └── RigStorage.kt   # Serialização JSON de cenas, subcenas e configurações
        │           │
        │           ├── model/          # Modelos de Domínio e Estado
        │           │   └── RigModels.kt    # Definições de RigUiState, SlotState, CenasCategory, RigScene
        │           │
        │           ├── service/        # Serviços em Background
        │           │   └── CordexAudioService.kt # Foreground Service mantendo áudio ativo com tela apagada
        │           │
        │           ├── ui/             # Camada Visual (Jetpack Compose)
        │           │   ├── theme/
        │           │   │   └── StudioRackTheme.kt # Tokens de cor, tipografia industrial, fundo carbono
        │           │   │
        │           │   ├── i18n/
        │           │   │   └── CordexStrings.kt   # Internacionalização e constantes de texto (PT-BR)
        │           │   │
        │           │   ├── components/ # Componentes Gráficos Reutilizáveis
        │           │   │   ├── DetentedRotarySwitch.kt # Chave seletora rotativa indexada
        │           │   │   ├── HardwareMeterBar.kt    # VU-Meter com gradiente verde/amarelo/vermelho
        │           │   │   ├── MetronomeSheet.kt      # Metrônomo visual e acústico integrado
        │           │   │   ├── RackComponents.kt      # AmpKnob, divisores, molduras industriais
        │           │   │   ├── RackIcons.kt           # Ícones vetoriais em Canvas (inclui CenasNavIcon)
        │           │   │   ├── RotaryKnob.kt          # Knobs analógicos com arraste vertical contínuo
        │           │   │   ├── TunerSheet.kt          # Afinador cromático estroboscópico de alta precisão
        │           │   │   └── VariantPickerDialog.kt # Modal de seleção rápida entre variações de modelo
        │           │   │
        │           │   └── screens/    # Telas Principais da Aplicação
        │           │       ├── InicioScreen.kt        # Tela inicial com tuner, cena rápida, footswitches
        │           │       ├── CenasScreen.kt         # Rack modular: reordenação, remoção, ToneStack dinâmico
        │           │       ├── AcervoScreen.kt        # Biblioteca de amplificadores, pedais e IRs WAV
        │           │       └── MonitorScreen.kt       # Telemetria: CPU DSP %, buffer frames, I/O routing
        │           │
        │           └── viewmodel/      # Orquestração de Estado Reativo
        │               └── RigViewModel.kt # ViewModel central que conecta a UI aos métodos JNI
```

---

## 3. Detalhamento dos Componentes Principais

### 3.1. Motor Nativo de Áudio (`src/` e `include/`)
1. **`oboe_audio_host.cpp` & `oboe_audio_host.h`:**
   - Inicializa as streams de entrada e saída com `AudioDirection::Input` e `AudioDirection::Output`.
   - Utiliza `PerformanceMode::LowLatency` e `SharingMode::Exclusive` para bypass dos mixers de alta latência do sistema operacional.
   - Gerencia a taxa de amostragem (default 48kHz) e o tamanho de buffer (default 240 frames / ~5.0ms de latência total).
2. **`rig_engine.cpp` & `rig_engine.h`:**
   - Mantém o processamento de até 4 instâncias simultâneas de modelos NAM nativos (`MAX_SLOTS = 4`) mais 3 nós de efeitos DSP (`Chorus`, `Delay`, `Reverb`), totalizando 7 nós nativos (`MAX_CHAIN_NODES = 7`). A UI expõe até 8 slots na cadeia visual mapeados dinamicamente para os nós do motor.
   - Aplica Noise Gate por slot ou master, controle de Pre-Gain e ToneStack completo (Bass, Mid, Treble, Master).
3. **`jni_bridge.cpp` & `NativeRigBridge.kt`:**
   - Ponte direta com zero-copy para passagem de parâmetros de ganho, bypass, hot-swap de modelos em memória e leitura de níveis de pico (RMS/Peak) para os medidores da UI.

---

### 3.2. Arquitetura da Interface da Aba CENAS (`CenasScreen.kt`)

A tela **CENAS** foi construída para atender com rigor às necessidades ergonômicas de palco e estúdio:

#### A. Desacoplamento entre Retrato e Paisagem
- **Modo Retrato (Portrait):**
  - Apresenta a cadeia modular em lista vertical deslizável com cartões completos (`RackModuleCard`).
  - O ToneStack (PRE, BASS, MID, TREB, MSTR) fica fixo no rodapé, permitindo ajuste imediato com uma mão.
- **Modo Horizontal (Landscape):**
  - Utiliza o componente dedicado **`RackModuleCardLandscape`** organizado em grade de 2 colunas no painel esquerdo.
  - O painel direito (250dp fixos) acomoda o inspetor completo, seletor de variação `< >`, botão de favoritos, acesso à lista completa e o rack ergonômico de 5 knobs em duas linhas (Linha A: PRE, BASS, MID; Linha B: TREB, MSTR).

#### B. Ergonomia da Faixa 3 (Setas de Reordenação)
- Altura real de **28dp** com padding vertical equilibrado (2dp).
- Uso dos glifos geométricos sólidos `◀` e `▶` em **11sp** com fundo na cor da categoria e contraste em branco puro.
- Eliminação total de compressão ou cortes visuais em qualquer proporção de tela horizontal.

#### C. Ancoragem do Botão Remover (`✕`)
- O botão `✕` (20dp × 20dp) agora está posicionado diretamente na extremidade direita do cabeçalho do módulo, através de um container com `Modifier.weight(1f)` no título técnico, garantindo alinhamento perfeito com a borda direita do cartão.

#### D. Cabeçalho Compacto com Rótulo de Cena
- O menu de seleção de cena agora possui largura fixa inteligente de **200dp** em modo horizontal (evitando desperdício de espaço).
- O rótulo em monospace **`Cena:`** foi introduzido logo após o dropdown, seguido imediatamente pelos seletores rápidos **`[ A ] [ B ] [ C ]`**.
- O botão **`[ ● Salvar ]`** fica ancorado com precisão no canto superior direito através de um `Spacer(Modifier.weight(1f))`.

#### E. ToneStack com Cor Dinâmica da Categoria
- Os knobs do ToneStack (AmpKnob) e o badge de status agora refletem dinamicamente a cor da categoria do slot atualmente selecionado:
  - **PEDAL:** Azul Vibrante (`#0A84FF`)
  - **HEAD / CABEÇOTE:** Âmbar / Ouro Quente (`#FFB300`)
  - **AMP COMBO:** Bege Vintage (`#C8BFA8`)
  - **CAB IR:** Vermelho Rubro (`#E11D48`)
  - **DSP FX:** Ciano Elétrico (`#06B6D4`)
  - **RIG COMPLETO:** Esmeralda (`#10B981`)

#### F. Ícone de Navegação Próprio para Cenas (`CenasNavIcon`)
- Foi criado um ícone vetorial exclusivo em Canvas (`[▪]─[▪]─[▪]`), representando uma cadeia de sinal modular com blocos conectados, eliminando a confusão visual que existia com o ícone de sliders do módulo DSP.

---

## 4. Instruções de Compilação e Instalação

### Pré-requisitos
- **Android Studio** com SDK API 34/35 e NDK instalado (r25+ ou r27+).
- **Dispositivo Físico** conectado via USB com Depuração USB ativada (ex: Xiaomi Poco C71 / ARM64-v8a).

### Compilação do APK
Execute no PowerShell ou Prompt de Comando:
```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:PATH = "C:\Program Files\Android\Android Studio\jbr\bin;C:\Program Files\Microsoft Visual Studio\18\Insiders\Common7\IDE\CommonExtensions\Microsoft\CMake\Ninja;$env:PATH"
Set-Location "C:\Users\Rodrigo\.gemini\antigravity\scratch\tone3000-plugin\android"
.\gradlew.bat assembleDebug
```

### Instalação no Dispositivo
```powershell
& "C:\Users\Rodrigo\AppData\Local\Android\Sdk\platform-tools\adb.exe" install -r "C:\Users\Rodrigo\.gemini\antigravity\scratch\tone3000-plugin\android\app\build\outputs\apk\debug\app-debug.apk"
```

---

## 5. Publicação no Git

Use um repositório privado do IONAM. Registre o código da versão principal na branch main e o da versão de desenvolvimento na branch develop. As instruções de compilação ficam no README.

---

## 6. Histórico de Decisões e Diretrizes de Continuidade

1. **Intocabilidade do Motor C++:** Nenhuma alteração de interface gráfica deve modificar o `oboe_audio_host.cpp` ou `rig_engine.cpp` para evitar quebras no buffer de tempo real e jitter de clock.
2. **Autonomia dos Layouts:** O modo Retrato (Portrait) e o modo Horizontal (Landscape) devem ser tratados como implementações especializadas e desacopladas no Compose (`RackModuleCard` vs `RackModuleCardLandscape`), garantindo que melhorias em um não interfiram no outro.
3. **Padrão de Tipografia e Medição:** Todos os valores numéricos em tela (dB, kHz, ms, %) devem sempre utilizar fontes monospace e recurso tabular numbers (`tnum`) para evitar oscilações de layout durante as medições de áudio.

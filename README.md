# IONAM

IONAM (CORDEX Audio Platform) é um processador de guitarra para Android e navegador. O aplicativo Android hospeda modelos Neural Amp Modeler (NAM) e efeitos DSP em uma cadeia de sinal; a versão web oferece uma interface de pré-visualização e um motor de áudio baseado em Web Audio.

## Funcionalidades

- **Início:** estado do motor, controles PLAY/STANDBY, modo ECO, entrada e saída de áudio, mixer, fonte Test Riff, monitor de onda IN/OUT e acesso ao afinador e metrônomo.
- **Cenas:** cadeia de módulos NAM/DSP, organização tátil dos cartões, cenas salvas e subcenas A/B/C, Tone Stack, gate, EQ e controles de bypass. As categorias são Pedal, Amp + Cab, Amp Head, Cabinet/IR e DSP; **Digital Chaos** identifica uma área futura para CLAP e outros sons digitais, ainda sem suporte de carregamento.
- **Acervo:** importação e organização de modelos NAM, favoritos, categorias Pedal, Amp + Cab, Amp Head e Cabinet, e seleção entre variantes de um mesmo grupo.
- **Monitor:** telemetria de áudio, incluindo níveis, carga DSP, latência e xruns; a tela Início também mostra as formas de onda da entrada e da saída processada.
- **Efeitos:** Chorus, Delay, Reverb, Compressor, Whammy e Octaver, com parâmetros controlados por módulo.
- **Afinador:** detecção YIN com filtragem e suavização para leitura estável, calibração de referência e transposição.
- **Web:** interface React/TypeScript com telas equivalentes, armazenamento no navegador, processamento por Web Audio e monitor de forma de onda.

O Android inicia em standby e solicita acesso ao microfone para processar áudio. O suporte de baixa latência depende do hardware e da versão do Android.

## Estrutura do repositório

- `android/`: aplicativo Kotlin/Jetpack Compose, estado da aplicação, persistência e integração JNI.
- `src/` e `include/`: motor de áudio nativo C++20, host Oboe, processador NAM, DSP e ponte JNI.
- `src-web/`: interface React/TypeScript, armazenamento local, lógica de cenas e motor Web Audio.
- `third_party/`: código e avisos de licença das dependências nativas.
- `.github/workflows/apk.yml`: build de distribuição de teste para as branches `develop` e `main`.
- [CURRENT_HANDOFF.md](CURRENT_HANDOFF.md): estado da versão, funcionalidades, arquitetura e orientações de continuidade.
- [TECHNICAL_REFERENCE.md](TECHNICAL_REFERENCE.md): capacidades e contratos técnicos que precisam permanecer sincronizados.

## Versão e distribuição

A configuração Android atual declara `versionName 1.0.0` e `versionCode 1`. O workflow do GitHub gera uma distribuição **debug** e publica-a como artefato da execução; não cria uma versão do GitHub Releases nem configura assinatura de produção. O APK e os diretórios de build são ignorados pelo Git.

## Build Android

Requisitos: JDK 17, Android SDK Platform 35, Build Tools 34.0.0, NDK 27.0.12077973 e CMake 3.22.1. O módulo Android compila para `arm64-v8a` e requer Android API 29 ou superior.

No PowerShell:

```powershell
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
Set-Location .\android
.\gradlew.bat --no-daemon :app:packageDebugDistribution
```

O APK de depuração fica em `android/app/build/outputs/apk/debug/app-debug.apk`. O pacote para distribuição de teste fica em `android/app/build/outputs/distribution/ionam-debug-distribution.zip` e inclui os avisos de terceiros.

Para compilar apenas o APK, execute `.\gradlew.bat --no-daemon assembleDebug` dentro de `android`. No Linux/macOS, use `sh ./gradlew --no-daemon :app:packageDebugDistribution`.

## Build e testes web

O repositório mantém `bun.lock`; use Bun para instalar dependências de forma reproduzível:

```sh
bun install --frozen-lockfile
bun run dev
bun run lint
bun run test
bun run build
```

O servidor de desenvolvimento Vite usa a porta 3000. Os testes cobrem a lógica da cadeia de cenas.

## CI

Push para `develop` ou `main`, assim como execução manual, inicia o workflow `APK de teste`. O artefato resultante é nomeado `ionam-<branch>-debug` e contém `ionam-debug-distribution.zip`.

## Licenças de terceiros

Preserve os avisos e licenças distribuídos com as dependências. O pacote de teste reúne os avisos aplicáveis e o código-fonte correspondente do Eigen utilizado pelo aplicativo; consulte `third_party/` e `android/app/distribution-notices/` antes de redistribuir.

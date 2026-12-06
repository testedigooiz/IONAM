# IONAM — Referência técnica

Este documento registra contratos verificáveis do código. As implementações de C++, JNI e Kotlin são a fonte de verdade; mantenha os valores correspondentes sincronizados.

## Motor e cadeia

| Constante/contrato | Valor | Fonte |
|---|---:|---|
| Slots independentes | 32 | `include/engine_types.h`, `RigModels.kt` |
| Nós ordenáveis por cadeia | 40 | `include/engine_types.h` |
| Namespace de IDs | 38 (`0..37`) | `include/engine_types.h` |
| IDs dos nós DSP globais | Chorus 32, Delay 33, Reverb 34, Compressor 35, Whammy 36, Octaver 37 | `include/engine_types.h`, `RigModels.kt` |
| Valores de telemetria entre JNI e Kotlin | 13 floats | `include/bridge.h`, `src/jni_bridge.cpp`, `NativeRigBridge.kt` |
| Medidores de estágio incluídos no contrato visual JNI | 4 slots | `include/bridge.h` |
| Amostras do monitor de onda por canal | 128 | `include/engine_types.h`, `RigEngine`, `NativeRigBridge.kt` |

O namespace dos IDs e a capacidade da cadeia são conceitos distintos. Um identificador não deve ser reutilizado para outro efeito. A telemetria JNI é um contrato empacotado: qualquer alteração exige atualizar os dois lados e todos os offsets consumidos pelo Android.

O monitor de onda usa uma API JNI separada da telemetria de 13 floats. O motor publica 128 amostras mono de entrada e saída, com decimação no callback de áudio; o ViewModel copia o snapshot para a UI. A implementação web coleta snapshots do Web Audio. Manter a leitura fora do caminho crítico de processamento e não alocar buffers no callback nativo.

## Android

| Configuração | Valor atual |
|---|---|
| `applicationId` | `com.tone3000.nam` |
| `versionName` / `versionCode` | `1.0.0` / `1` |
| `minSdk` / `targetSdk` / `compileSdk` | `29` / `35` / `35` |
| ABI configurada | `arm64-v8a` |
| Java/Kotlin target | 17 |
| NDK / CMake | `27.0.12077973` / `3.22.1` |

O workflow gera `debug`; não existe configuração de assinatura de produção neste momento. O arquivo `android/local.properties` é local e não deve ser versionado.

## Dependências e distribuição

- NAM Core, Eigen e nlohmann/json são integrados pelo build CMake.
- Oboe é consumido como dependência Android Prefab.
- `android/app/third-party.gradle` prepara avisos de terceiros e o pacote `ionam-debug-distribution.zip`.
- Preserve licenças e avisos ao redistribuir os artefatos; confira `third_party/` e `android/app/distribution-notices/`.

## Testes e comandos de build

- Web: `bun run lint`, `bun run test`, `bun run build`.
- Android: `.\gradlew.bat --no-daemon :app:packageDebugDistribution` dentro de `android`.
- Teste nativo: o CMake disponibiliza o alvo `test_rig_smoke` e o teste CTest `rig_smoke` fora do Android.

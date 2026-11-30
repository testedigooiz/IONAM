# IONAM — APK de teste

Versão principal, derivada do projeto Antigravity.

Requisitos: JDK 17, Android SDK Platform 36, Build Tools 35.0.0, NDK 27.0.12077973 e CMake 3.22.1. O Android Studio pode instalar esses componentes pelo SDK Manager. O primeiro build precisa de conexão para baixar o Gradle e as dependências Maven.

Abra a pasta android no Android Studio ou defina ANDROID_HOME com o caminho local do SDK. Execute no Windows:

    cd android
    .\gradlew.bat assembleDebug

No Linux ou macOS:

    cd android
    sh ./gradlew assembleDebug

O APK assinado para teste será gerado em android/app/build/outputs/apk/debug/app-debug.apk. Renomeie cada APK ao arquivar para identificar sua versão. As versões usam o mesmo ID do aplicativo, com.tone3000.nam. Instalar uma sobre a outra pode substituir a versão instalada ou ser bloqueado pelo Android quando a assinatura for diferente.

O código nativo necessário do NAM Core, Eigen e nlohmann/json está em third_party. O código de exemplo e o acervo de capturas são dispensáveis para gerar o APK. Para testar a inferência no aparelho, importe uma captura NAM autorizada pelo Acervo.

Para usar CMake e Ninja instalados fora do SDK, configure cmake.dir no android/local.properties e passe -PcordexCmakeVersion=<versão> e, se necessário, -PcordexNinjaPath=<caminho>. O arquivo local.properties deve ficar fora do Git.

## Fontes e licenças de terceiros

Os avisos do NAM Core, AudioDSPTools, Eigen e nlohmann/json ficam em third_party/NeuralAmpModelerCore. O texto da licença Apache 2.0 do Oboe 1.9.3 fica em third_party/Oboe. O build usa o FFT padrão do Eigen, baseado em kissfft. As árvores de testes e benchmarks das dependências ficam fora deste projeto.

Ao distribuir um APK, informe aos destinatários como obter o código correspondente dos componentes cobertos pela MPL 2.0, que está nesta árvore de código. Conserve os avisos e textos de licença junto à distribuição.

Para distribuir o APK de teste com todos os arquivos, na pasta android, execute gradlew.bat :app:packageDebugDistribution (Windows) ou sh ./gradlew :app:packageDebugDistribution (Linux/macOS). Envie android/app/build/outputs/distribution/ionam-debug-distribution.zip. O APK também contém uma cópia do fonte correspondente em assets/third-party/eigen-source.zip.

Para gerar um AAB de publicação, consulte docs/play-store/PUBLICACAO.txt. A política para hospedar está em docs/play-store/privacidade.html.

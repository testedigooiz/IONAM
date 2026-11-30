cmake_minimum_required(VERSION 3.20)
project(tone3000_plugin LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 20)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS OFF)

set(TONE3000_NAM_CORE_DIR "${CMAKE_CURRENT_SOURCE_DIR}/third_party/NeuralAmpModelerCore"
    CACHE PATH "Path to NeuralAmpModelerCore checkout")
set(TONE3000_EIGEN_DIR ""
    CACHE PATH "Optional override path to Eigen headers")
set(TONE3000_NLOHMANN_JSON_DIR ""
    CACHE PATH "Optional override path to nlohmann/json headers")
option(TONE3000_ENABLE_NAM_A2_FAST
    "Enable WaveNet A2_FAST path in NeuralAmpModelerCore when available" ON)

function(tone3000_apply_warnings target_name)
    if (MSVC AND NOT CMAKE_CXX_COMPILER_ID MATCHES "Clang")
        target_compile_options(${target_name} PRIVATE /W4 /WX)
    else()
        target_compile_options(${target_name} PRIVATE -Wall -Wextra -Werror)
    endif()
endfunction()

add_library(tone3000_rig_engine STATIC
    src/rig_engine.cpp
)

target_include_directories(tone3000_rig_engine
    PUBLIC
        ${CMAKE_CURRENT_SOURCE_DIR}/include
)
tone3000_apply_warnings(tone3000_rig_engine)

if (ANDROID)
    add_library(tone3000_bridge SHARED
        src/nam_core_model.cpp
        src/oboe_audio_host.cpp
        src/bridge.cpp
        src/jni_bridge.cpp
    )
else()
    add_library(tone3000_bridge STATIC
        src/nam_core_model.cpp
        src/oboe_audio_host.cpp
        src/bridge.cpp
        src/jni_bridge.cpp
    )
endif()

target_link_libraries(tone3000_bridge
    PUBLIC
        tone3000_rig_engine
)
tone3000_apply_warnings(tone3000_bridge)

# Conditional NeuralAmpModelerCore integration (NAM 0.7.0: SlimmableContainer, WaveNet A1/A2, LSTM)
if (EXISTS "${TONE3000_NAM_CORE_DIR}/NAM/dsp.h")
    message(STATUS "NeuralAmpModelerCore found at ${TONE3000_NAM_CORE_DIR} — enabling HAVE_NAM_CORE=1")

    file(GLOB NAM_CORE_SOURCES CONFIGURE_DEPENDS
        "${TONE3000_NAM_CORE_DIR}/NAM/*.cpp"
        "${TONE3000_NAM_CORE_DIR}/NAM/wavenet/*.cpp"
    )
    # OBJECT library ensures static factory self-registrations (WaveNet, SlimmableContainer, LSTM, etc.)
    # are never stripped by the linker on Windows or Android NDK.
    add_library(nam_core OBJECT ${NAM_CORE_SOURCES})
    if (ANDROID)
        set_target_properties(nam_core PROPERTIES POSITION_INDEPENDENT_CODE ON)
    endif()

    # Resolve Eigen include directory
    set(_EIGEN_INC "")
    if (TONE3000_EIGEN_DIR AND EXISTS "${TONE3000_EIGEN_DIR}")
        set(_EIGEN_INC "${TONE3000_EIGEN_DIR}")
    elseif (EXISTS "${TONE3000_NAM_CORE_DIR}/Dependencies/eigen")
        set(_EIGEN_INC "${TONE3000_NAM_CORE_DIR}/Dependencies/eigen")
    elseif (EXISTS "${CMAKE_CURRENT_SOURCE_DIR}/third_party/eigen")
        set(_EIGEN_INC "${CMAKE_CURRENT_SOURCE_DIR}/third_party/eigen")
    endif()

    # Resolve nlohmann/json include directory
    set(_NLOHMANN_INC "")
    if (TONE3000_NLOHMANN_JSON_DIR AND EXISTS "${TONE3000_NLOHMANN_JSON_DIR}")
        set(_NLOHMANN_INC "${TONE3000_NLOHMANN_JSON_DIR}")
    elseif (EXISTS "${TONE3000_NAM_CORE_DIR}/Dependencies/nlohmann")
        set(_NLOHMANN_INC "${TONE3000_NAM_CORE_DIR}/Dependencies/nlohmann")
    elseif (EXISTS "${CMAKE_CURRENT_SOURCE_DIR}/third_party/nlohmann")
        set(_NLOHMANN_INC "${CMAKE_CURRENT_SOURCE_DIR}/third_party/nlohmann")
    endif()

    target_include_directories(nam_core SYSTEM PUBLIC
        "${TONE3000_NAM_CORE_DIR}"
        "${TONE3000_NAM_CORE_DIR}/NAM"
        ${_EIGEN_INC}
        ${_NLOHMANN_INC}
    )

    target_compile_definitions(nam_core PUBLIC
        EIGEN_NO_DEBUG=1
        NAM_SAMPLE_FLOAT=1
    )
    target_compile_definitions(nam_core PRIVATE NDEBUG)
    if (WIN32)
        target_compile_definitions(nam_core PRIVATE NOMINMAX WIN32_LEAN_AND_MEAN)
    endif()

    # Aggressive release/SIMD optimization for neural inference even in Debug APK builds
    if (NOT MSVC OR CMAKE_CXX_COMPILER_ID MATCHES "Clang")
        target_compile_options(nam_core PRIVATE -O3 -ffast-math -fno-finite-math-only -Wno-unused-parameter)
        if (ANDROID AND ANDROID_ABI STREQUAL "arm64-v8a")
            target_compile_options(nam_core PRIVATE -march=armv8-a+simd)
        endif()
    endif()

    if (TONE3000_ENABLE_NAM_A2_FAST)
        message(STATUS "WaveNet A2_FAST (NAM_ENABLE_A2_FAST) enabled for NeuralAmpModelerCore")
        target_compile_definitions(nam_core PUBLIC NAM_ENABLE_A2_FAST=1 TONE3000_NAM_A2_FAST=1)
        target_compile_definitions(tone3000_bridge PUBLIC TONE3000_NAM_A2_FAST=1)
    endif()

    target_link_libraries(tone3000_bridge PUBLIC nam_core)
    target_compile_definitions(tone3000_bridge PUBLIC HAVE_NAM_CORE=1)
else()
    message(STATUS "NeuralAmpModelerCore not found at ${TONE3000_NAM_CORE_DIR} — using standalone NamCoreModel fallback")
endif()

if (ANDROID)
    target_link_options(tone3000_bridge PRIVATE "-Wl,-z,max-page-size=16384" "-Wl,-z,common-page-size=16384")
    find_library(ANDROID_LOG_LIB log)
    if (ANDROID_LOG_LIB)
        target_link_libraries(tone3000_bridge PRIVATE ${ANDROID_LOG_LIB})
    endif()

    find_package(oboe CONFIG QUIET)
    if (TARGET oboe::oboe)
        target_link_libraries(tone3000_bridge PRIVATE oboe::oboe)
        target_compile_definitions(tone3000_bridge PRIVATE HAVE_OBOE=1)
    elseif (TARGET oboe)
        target_link_libraries(tone3000_bridge PRIVATE oboe)
        target_compile_definitions(tone3000_bridge PRIVATE HAVE_OBOE=1)
    endif()
endif()

if (NOT ANDROID)
    add_executable(test_rig_smoke
        test_rig_smoke.cpp
    )
    target_link_libraries(test_rig_smoke PRIVATE tone3000_bridge)
    if (TARGET nam_core)
        target_link_libraries(test_rig_smoke PRIVATE nam_core)
    endif()
    tone3000_apply_warnings(test_rig_smoke)

    enable_testing()
    add_test(NAME rig_smoke COMMAND test_rig_smoke)
endif()

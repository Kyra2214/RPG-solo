cmake_minimum_required(VERSION 3.22.1)
project(rpgsolo_llm LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# 5.1.2: o llama.cpp fica em ../../../third_party/llama.cpp (versão e hash em LLAMA_CPP_PIN.txt, conferidos por
# tools/verificar_llama_cpp.sh). Sem a pasta, compila só a ponte (RPGSOLO_HAS_LLAMA = 0) e o app cai no TemplateNarrator.
# Com a pasta mas com o pin PENDENTE, a configuração falha de propósito: versão não fixada não entra no build.
set(RPGSOLO_HAS_LLAMA 0)
set(LLAMA_DIR "${CMAKE_CURRENT_LIST_DIR}/../../../third_party/llama.cpp")
set(LLAMA_PIN "${CMAKE_CURRENT_LIST_DIR}/../../../third_party/LLAMA_CPP_PIN.txt")
if(EXISTS "${LLAMA_DIR}/CMakeLists.txt")
    file(STRINGS "${LLAMA_PIN}" LLAMA_PIN_COMMIT REGEX "^commit=")
    if(NOT LLAMA_PIN_COMMIT MATCHES "^commit=[0-9a-f]+$")
        message(FATAL_ERROR "llama.cpp presente, mas LLAMA_CPP_PIN.txt está PENDENTE. Preencha e rode tools/verificar_llama_cpp.sh.")
    endif()
    # Só a biblioteca: nada de testes, exemplos, ferramentas, servidor, interface web, libcurl ou OpenMP.
    # ASSUMINDO: GGML_OPENMP desligado (o exemplo oficial liga só no arm64); o ggml usa o próprio pool de threads.
    set(LLAMA_BUILD_COMMON OFF CACHE BOOL "" FORCE)
    set(LLAMA_BUILD_TESTS OFF CACHE BOOL "" FORCE)
    set(LLAMA_BUILD_TOOLS OFF CACHE BOOL "" FORCE)
    set(LLAMA_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
    set(LLAMA_BUILD_SERVER OFF CACHE BOOL "" FORCE)
    set(LLAMA_BUILD_APP OFF CACHE BOOL "" FORCE)
    set(LLAMA_BUILD_UI OFF CACHE BOOL "" FORCE)
    set(GGML_OPENMP OFF CACHE BOOL "" FORCE)
    set(BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)
    add_subdirectory("${LLAMA_DIR}" "${CMAKE_CURRENT_BINARY_DIR}/llama.cpp")
    set(RPGSOLO_HAS_LLAMA 1)
endif()

add_library(rpgsolo_llm SHARED llm_bridge.cpp)
target_compile_definitions(rpgsolo_llm PRIVATE RPGSOLO_HAS_LLAMA=${RPGSOLO_HAS_LLAMA})
target_compile_options(rpgsolo_llm PRIVATE -Wall -Wextra -fvisibility=hidden)
find_library(log-lib log)
target_link_libraries(rpgsolo_llm ${log-lib})
if(RPGSOLO_HAS_LLAMA)
    target_link_libraries(rpgsolo_llm llama)
endif()

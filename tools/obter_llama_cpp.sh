#!/usr/bin/env bash
# 5.1.2: baixa o llama.cpp na versão fixada em llm-local/third_party/LLAMA_CPP_PIN.txt e confere o resultado.
# Uso: tools/obter_llama_cpp.sh   (precisa de git e de rede; refaz a pasta se ela já existir com outro conteúdo)
set -euo pipefail
raiz="$(cd "$(dirname "$0")/.." && pwd)"
pin="$raiz/llm-local/third_party/LLAMA_CPP_PIN.txt"
dest="$raiz/llm-local/third_party/llama.cpp"
valor() { grep -E "^$1=" "$pin" | head -1 | cut -d= -f2-; }
tag="$(valor tag)"; commit="$(valor commit)"
{ [ -n "$tag" ] && [ "$tag" != "PENDENTE" ] && [ -n "$commit" ] && [ "$commit" != "PENDENTE" ]; } || { echo "pin PENDENTE" >&2; exit 1; }
if [ -f "$dest/CMakeLists.txt" ] && "$raiz/tools/verificar_llama_cpp.sh" >/dev/null 2>&1; then
  echo "llama.cpp já confere com o pin ($commit)"; exit 0
fi
rm -rf "$dest"
git clone --depth 1 --branch "$tag" https://github.com/ggml-org/llama.cpp "$dest"
atual="$(git -C "$dest" rev-parse HEAD)"
[ "$atual" = "$commit" ] || { echo "a tag $tag aponta para $atual, não para $commit" >&2; exit 1; }
"$raiz/tools/verificar_llama_cpp.sh"

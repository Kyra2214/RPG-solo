#!/usr/bin/env bash
# 5.1.2: confere se llm-local/third_party/llama.cpp é exatamente a versão fixada em LLAMA_CPP_PIN.txt.
# Uso: tools/verificar_llama_cpp.sh           (verifica; sai com 1 se divergir ou se o pin estiver PENDENTE)
#      tools/verificar_llama_cpp.sh --gerar   (imprime o tree_sha256 da cópia atual, para preencher o pin)
set -euo pipefail
raiz="$(cd "$(dirname "$0")/.." && pwd)"
pin="$raiz/llm-local/third_party/LLAMA_CPP_PIN.txt"
src="$raiz/llm-local/third_party/llama.cpp"

arvore_sha() {
  (cd "$src" && find . -type f -not -path './.git/*' -print0 | LC_ALL=C sort -z | xargs -0 sha256sum | sha256sum | cut -d' ' -f1)
}

[ -f "$src/CMakeLists.txt" ] || { echo "llama.cpp ausente em $src" >&2; exit 1; }
if [ "${1:-}" = "--gerar" ]; then arvore_sha; exit 0; fi

valor() { grep -E "^$1=" "$pin" | head -1 | cut -d= -f2-; }
commit="$(valor commit)"; esperado="$(valor tree_sha256)"
if [ "$commit" = "PENDENTE" ] || [ "$esperado" = "PENDENTE" ] || [ -z "$commit" ] || [ -z "$esperado" ]; then
  echo "LLAMA_CPP_PIN.txt ainda está PENDENTE" >&2; exit 1
fi
if [ -d "$src/.git" ] || [ -f "$src/.git" ]; then
  atual="$(git -C "$src" rev-parse HEAD)"
  [ "$atual" = "$commit" ] || { echo "commit diverge: $atual != $commit" >&2; exit 1; }
fi
obtido="$(arvore_sha)"
[ "$obtido" = "$esperado" ] || { echo "SHA-256 da árvore diverge: $obtido != $esperado" >&2; exit 1; }
echo "llama.cpp confere com o pin ($commit)"

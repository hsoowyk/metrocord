#!/usr/bin/env bash
# Compila a libdave (DAVE, criptografia de ponta a ponta das chamadas do Discord) e o
# nosso bridge JNI em uma única biblioteca: app/src/main/jniLibs/<abi>/libmetrodave.so
#
# Dependências (código aberto, baixadas em versões fixas):
#   libdave  (MIT, Discord)       https://github.com/discord/libdave
#   mlspp    (BSD-2, Cisco)       https://github.com/cisco/mlspp
#   BoringSSL (ISC/OpenSSL)       https://boringssl.googlesource.com/boringssl
#   nlohmann/json (MIT)           https://github.com/nlohmann/json
#   Opus (BSD-3, Xiph)            https://github.com/xiph/opus
#
# Uso: ANDROID_NDK=/caminho/ndk native/build-dave.sh [abi]   (padrão: arm64-v8a)
set -euo pipefail

ABI="${1:-arm64-v8a}"
API=28
HERE="$(cd "$(dirname "$0")" && pwd)"
ROOT="$(cd "$HERE/.." && pwd)"
NDK="${ANDROID_NDK:-$(ls -d "${ANDROID_HOME:-/opt/android-sdk}"/ndk/* | sort -V | tail -1)}"
CMAKE="${CMAKE:-$(ls -d "${ANDROID_HOME:-/opt/android-sdk}"/cmake/*/bin/cmake 2>/dev/null | sort -V | tail -1)}"
[ -x "$CMAKE" ] || CMAKE=cmake
WORK="${WORK:-$HERE/.build}"
SRC="$WORK/src"; OUT="$WORK/$ABI"; PREFIX="$OUT/prefix"
mkdir -p "$SRC" "$OUT" "$PREFIX"

LIBDAVE_REF=b5463c443df74db75a713c775b09a847621e6d62
MLSPP_REF=1cc50a124a3bc4e143a787ec934280dc70c1034d
BORINGSSL_REF=0.20261105.0
JSON_REF=v3.11.3
OPUS_REF=v1.5.2

fetch() { # nome url ref
  local dir="$SRC/$1"
  if [ ! -d "$dir/.git" ]; then git clone --quiet "$2" "$dir"; fi
  git -C "$dir" fetch --quiet --depth 1 origin "$3" 2>/dev/null || git -C "$dir" fetch --quiet origin
  git -C "$dir" checkout --quiet --force "$3"
}
fetch libdave https://github.com/discord/libdave.git "$LIBDAVE_REF"
fetch mlspp https://github.com/cisco/mlspp.git "$MLSPP_REF"
fetch boringssl https://boringssl.googlesource.com/boringssl "$BORINGSSL_REF"
fetch json https://github.com/nlohmann/json.git "$JSON_REF"
fetch opus https://github.com/xiph/opus.git "$OPUS_REF"

# Como no port do vcpkg da libdave: a libdave não usa estes subprojetos.
sed -i '/add_subdirectory(mls_ds)/d; /add_subdirectory(mls_vectors)/d' "$SRC/mlspp/lib/CMakeLists.txt"

COMMON=(
  -G Ninja
  -DCMAKE_MAKE_PROGRAM="$(dirname "$CMAKE")/ninja"
  -DCMAKE_TOOLCHAIN_FILE="$NDK/build/cmake/android.toolchain.cmake"
  -DANDROID_ABI="$ABI" -DANDROID_PLATFORM="android-$API" -DANDROID_STL=c++_static
  -DCMAKE_BUILD_TYPE=Release -DCMAKE_INSTALL_PREFIX="$PREFIX" -DCMAKE_PREFIX_PATH="$PREFIX"
  -DCMAKE_FIND_ROOT_PATH="$PREFIX" -DCMAKE_POSITION_INDEPENDENT_CODE=ON
  -DCMAKE_C_FLAGS="-ffunction-sections -fdata-sections" -DCMAKE_CXX_FLAGS="-ffunction-sections -fdata-sections"
  -DBUILD_SHARED_LIBS=OFF
)
build() { # nome dir-fonte [opções...]
  local name="$1" src="$2"; shift 2
  echo "== $name ($ABI)"
  "$CMAKE" -S "$src" -B "$OUT/build-$name" "${COMMON[@]}" "$@" > "$OUT/$name.log" 2>&1 || { tail -40 "$OUT/$name.log"; exit 1; }
  "$CMAKE" --build "$OUT/build-$name" -j"$(nproc)" >> "$OUT/$name.log" 2>&1 || { tail -60 "$OUT/$name.log"; exit 1; }
  "$CMAKE" --install "$OUT/build-$name" >> "$OUT/$name.log" 2>&1 || { tail -40 "$OUT/$name.log"; exit 1; }
}

build json "$SRC/json" -DJSON_BuildTests=OFF -DJSON_Install=ON
build opus "$SRC/opus" -DOPUS_BUILD_TESTING=OFF -DOPUS_BUILD_PROGRAMS=OFF -DOPUS_INSTALL_PKG_CONFIG_MODULE=OFF -DOPUS_INSTALL_CMAKE_CONFIG_MODULE=OFF
build boringssl "$SRC/boringssl" -DBUILD_TESTING=OFF
SSL=(-DOPENSSL_ROOT_DIR="$PREFIX" -DOPENSSL_INCLUDE_DIR="$PREFIX/include" -DOPENSSL_CRYPTO_LIBRARY="$PREFIX/lib/libcrypto.a" -DOPENSSL_SSL_LIBRARY="$PREFIX/lib/libssl.a" -DOPENSSL_USE_STATIC_LIBS=ON)
build mlspp "$SRC/mlspp" "${SSL[@]}" -DREQUIRE_BORINGSSL=ON -DDISABLE_GREASE=ON -DMLS_CXX_NAMESPACE=mlspp -DTESTING=OFF
build libdave "$SRC/libdave/cpp" "${SSL[@]}" -DREQUIRE_BORINGSSL=ON -DTESTING=OFF
build metrodave "$HERE/jni" "${SSL[@]}" -DMETRO_PREFIX="$PREFIX"

DEST="$ROOT/app/src/main/jniLibs/$ABI"
mkdir -p "$DEST"
cp "$OUT/build-metrodave/libmetrodave.so" "$DEST/"
"$NDK"/toolchains/llvm/prebuilt/*/bin/llvm-strip --strip-unneeded "$DEST/libmetrodave.so"

# Avisos de licença que acompanham o binário.
LIC="$ROOT/app/src/main/assets/licenses"
mkdir -p "$LIC"
cp "$SRC/libdave/LICENSE" "$LIC/libdave.txt"
cp "$SRC/mlspp/LICENSE" "$LIC/mlspp.txt"
cp "$SRC/boringssl/LICENSE" "$LIC/boringssl.txt"
cp "$SRC/json/LICENSE.MIT" "$LIC/nlohmann-json.txt"
cp "$SRC/opus/COPYING" "$LIC/opus.txt"
ls -la "$DEST/libmetrodave.so"

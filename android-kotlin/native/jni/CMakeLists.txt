cmake_minimum_required(VERSION 3.20)
project(metrodave LANGUAGES C CXX)
set(CMAKE_CXX_STANDARD 17)
# Tudo estático numa única .so; só os símbolos JNI ficam visíveis.
add_library(metrodave SHARED metrodave.cpp)
target_include_directories(metrodave PRIVATE ${METRO_PREFIX}/include)
target_compile_definitions(metrodave PRIVATE DAVE_STATIC)
set_target_properties(metrodave PROPERTIES CXX_VISIBILITY_PRESET hidden)
target_link_libraries(metrodave PRIVATE
  ${METRO_PREFIX}/lib/libdave.a
  ${METRO_PREFIX}/lib/libmlspp.a
  ${METRO_PREFIX}/lib/libbytes.a
  ${METRO_PREFIX}/lib/libtls_syntax.a
  ${METRO_PREFIX}/lib/libhpke.a
  ${METRO_PREFIX}/lib/libssl.a
  ${METRO_PREFIX}/lib/libcrypto.a
  ${METRO_PREFIX}/lib/libopus.a
  log)
target_link_options(metrodave PRIVATE -Wl,--gc-sections -Wl,--exclude-libs,ALL -Wl,-z,max-page-size=16384)

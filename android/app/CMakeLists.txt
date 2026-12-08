cmake_minimum_required(VERSION 3.4.1)

project(melonDS-android-frontend)

# APKs keep the existing debug signing/package, but the emulator must not run
# with clang's unoptimized default. Apply this before adding the core libraries.
if(CMAKE_BUILD_TYPE STREQUAL "Debug")
    add_compile_options(-O2)
endif()

set(PLAYDOCK_APP_DIR "${CMAKE_CURRENT_SOURCE_DIR}")
option(PLAYDOCK_NDS "Build the Nintendo DS core" ON)
option(PLAYDOCK_GAMEBOY "Build the Game Boy bridge" ON)

if(PLAYDOCK_NDS)
    add_subdirectory(src/coreNds/cpp)
endif()
if(PLAYDOCK_GAMEBOY)
    add_subdirectory(src/coreGameBoy/cpp)
endif()

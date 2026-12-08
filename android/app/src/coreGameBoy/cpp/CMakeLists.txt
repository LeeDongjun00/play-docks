add_library(playdock_mgba SHARED IMPORTED)
set_target_properties(playdock_mgba PROPERTIES IMPORTED_LOCATION
        "${PLAYDOCK_APP_DIR}/../../.build/mgba-arm64/libplaydock_mgba.so")
add_library(playdock_gameboy SHARED GameBoy.cpp)
target_link_libraries(playdock_gameboy PRIVATE playdock_mgba)

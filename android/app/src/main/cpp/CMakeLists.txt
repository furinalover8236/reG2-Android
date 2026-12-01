cmake_minimum_required(VERSION 3.22)
project(reg2_android C CXX)

if(NOT GTA2_SDL_DIR)
    message(FATAL_ERROR "Pass -DGTA2_SDL_DIR=/path/to/SDL3-3.4.18")
endif()

set(SDL_SHARED ON CACHE BOOL "" FORCE)
set(SDL_STATIC OFF CACHE BOOL "" FORCE)
set(SDL_TEST OFF CACHE BOOL "" FORCE)
add_subdirectory("${GTA2_SDL_DIR}" SDL3)
add_subdirectory("${CMAKE_CURRENT_LIST_DIR}/../../../../../port" port)

// Android's launcher imports the data; the native side only enters its private, writable folder.
#include "setup.hpp"

#include <SDL3/SDL.h>
#include <filesystem>

bool port_PrepareGameFolder(bool)
{
    char* pref = SDL_GetPrefPath("", "reG2");
    if (!pref)
    {
        SDL_Log("No Android internal storage folder: %s", SDL_GetError());
        return false;
    }
    const std::filesystem::path dir(pref);
    SDL_free(pref);
    std::error_code ec;
    std::filesystem::create_directories(dir, ec);
    std::filesystem::current_path(dir, ec);
    if (ec)
    {
        SDL_Log("Cannot enter the game folder: %s", ec.message().c_str());
        return false;
    }
    SDL_Log("Game folder (Android internal storage): %s", dir.c_str());
    std::filesystem::create_directories("player", ec);
    std::filesystem::create_directories("test", ec);
    return true;
}

void port_SetWindowIcon(SDL_Window*)
{
}

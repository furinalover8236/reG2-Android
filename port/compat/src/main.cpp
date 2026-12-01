// Entry point: the log, the game folder as working directory and the setup when it has no game
// data, SDL start-up, then the game's WinMain.
#include "port_platform.hpp"
#include "../../setup/setup.hpp"
#include "reg2_version.h"
#include <SDL3/SDL_main.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <string>

void port_RegisterRenderer();

static bool IsSetupArg(const char* arg)
{
    return strcmp(arg, "--setup") == 0;
}

// The game folder, and the setup if it has no game data (--setup: the setup screens anyway, to
// replace the data or add the music). Before the game's global constructors, which read the
// registry and data files.
static void EnterGameFolder(int argc, char** argv)
{
    // Before the setup's windows and the game's: on Linux the id matches the packages' desktop file.
    SDL_SetAppMetadata("reG2", GTA2_VERSION, GTA2_APP_ID);
    port_StartLog(argc, argv);
    bool forceSetup = false;
    for (int i = 1; i < argc; i++)
    {
        forceSetup |= IsSetupArg(argv[i]);
    }
    if (!port_PrepareGameFolder(forceSetup))
    {
        port_LogExit(0);
        exit(0);
    }
}

// Android shared-library constructors take no arguments.
__attribute__((constructor(101))) static void EnterGameFolderAtStart()
{
    EnterGameFolder(0, NULL);
}

int main(int argc, char** argv)
{
    // SDL's resizable window otherwise re-enables portrait after the activity has requested landscape.
    SDL_SetHint(SDL_HINT_ORIENTATIONS, "LandscapeLeft LandscapeRight");
    // Wine drops SDL_* variables before a Windows program sees them.
    if (const char* driver = getenv("GTA2_AUDIO_DRIVER"))
    {
        SDL_SetHint(SDL_HINT_AUDIO_DRIVER, driver);
    }
    if (const char* file = getenv("GTA2_AUDIO_FILE"))
    {
        SDL_SetHint(SDL_HINT_AUDIO_DISK_OUTPUT_FILE, file);
    }
    std::string cmdLine;
    for (int i = 1; i < argc; i++)
    {
        if (!IsSetupArg(argv[i]))
        {
            cmdLine += (cmdLine.empty() ? "" : " ");
            cmdLine += argv[i];
        }
    }

    if (!SDL_Init(SDL_INIT_VIDEO | SDL_INIT_GAMEPAD | SDL_INIT_EVENTS))
    {
        SDL_Log("SDL_Init: %s", SDL_GetError());
        port_LogExit(1);
        return 1;
    }
    const int sdl = SDL_GetVersion();
    SDL_Log("SDL %d.%d.%d, video driver %s", SDL_VERSIONNUM_MAJOR(sdl), SDL_VERSIONNUM_MINOR(sdl), SDL_VERSIONNUM_MICRO(sdl),
            SDL_GetCurrentVideoDriver());
    port_RegisterRenderer();
    port_InitTestInput();

    const int result = WinMain(reinterpret_cast<HINSTANCE>(1), NULL, &cmdLine[0], SW_SHOWNORMAL);
    port_LogExit(result);
    SDL_Quit();
    return result;
}

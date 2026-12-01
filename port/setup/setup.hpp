#pragma once

// The Android launcher imports data before the native game starts. This enters its private, writable
// folder before global constructors read it. False: quit.
bool port_PrepareGameFolder(bool forceSetup);

struct SDL_Window;

// Android has no additional window icon setup.
void port_SetWindowIcon(SDL_Window* pWindow);

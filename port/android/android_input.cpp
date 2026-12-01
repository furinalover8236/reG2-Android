// The Android touch overlay drives the port's existing gamepad support through a virtual joystick.
#include "Game.hpp"
#include "Ped.hpp"
#include "Player.hpp"
#include "../src/pause_menu.hpp"
#include <SDL3/SDL.h>
#include <jni.h>
#include <atomic>

bool port_GameRunning();
bool port_FrontendActive();
int port_TwinStick();

namespace
{
SDL_Joystick* sTouchPad;
std::atomic<jint> sTouchState{0};

// Bits: 1 frontend, 2 game, 4 pause, 8 vehicle, 16 twin-stick on foot.
jint ReadTouchState()
{
    jint state = port_FrontendActive() ? 1 : 0;
    if (port_GameRunning() && gGame_0x40)
    {
        state |= 2;
        state |= PortPauseMenu::IsOpen() ? 4 : 0;
        const Player* pPlayer = gGame_0x40->mLocalPlayer;
        state |= pPlayer && pPlayer->mPlayerPed && pPlayer->mPlayerPed->mCar ? 8 : 0;
        state |= port_TwinStick() == 1 ? 16 : 0;
    }
    return state;
}
} // namespace

// Called on the game's thread; Android's UI thread reads only the atomic snapshot.
void port_AndroidUpdateTouchState()
{
    sTouchState.store(ReadTouchState(), std::memory_order_relaxed);
}

extern "C" {

JNIEXPORT jint JNICALL Java_io_github_furinalover8236_reg2_GameActivity_nativeTouchState(JNIEnv*, jobject)
{
    return sTouchState.load(std::memory_order_relaxed);
}

JNIEXPORT void JNICALL Java_io_github_furinalover8236_reg2_GameActivity_nativeTouchPad(
    JNIEnv*, jobject, jint buttons, jint lx, jint ly, jint rx, jint ry, jint lt, jint rt)
{
    if (!SDL_WasInit(SDL_INIT_GAMEPAD))
    {
        return;
    }
    if (!sTouchPad)
    {
        SDL_VirtualJoystickDesc desc;
        SDL_INIT_INTERFACE(&desc);
        desc.type = SDL_JOYSTICK_TYPE_GAMEPAD;
        desc.naxes = SDL_GAMEPAD_AXIS_COUNT;
        desc.nbuttons = SDL_GAMEPAD_BUTTON_COUNT;
        desc.name = "Android touch controls";
        const SDL_JoystickID id = SDL_AttachVirtualJoystick(&desc);
        sTouchPad = id ? SDL_OpenJoystick(id) : NULL;
        if (!sTouchPad)
        {
            SDL_Log("Cannot attach touch gamepad: %s", SDL_GetError());
            return;
        }
    }
    for (int i = 0; i < SDL_GAMEPAD_BUTTON_COUNT; i++)
    {
        SDL_SetJoystickVirtualButton(sTouchPad, i, (buttons >> i) & 1);
    }
    // Virtual triggers use the full signed range; -32768 is released.
    const int axes[SDL_GAMEPAD_AXIS_COUNT] = {lx, ly, rx, ry, lt * 2 - 32768, rt * 2 - 32768};
    for (int i = 0; i < SDL_GAMEPAD_AXIS_COUNT; i++)
    {
        SDL_SetJoystickVirtualAxis(sTouchPad, i, (Sint16)SDL_clamp(axes[i], -32768, 32767));
    }
}

} // extern "C"

// Android uses the SDL 2D mixer in miles.cpp and exposes no Miles 3D providers.
#include "types.hpp"
#include "3rdParty/mss.h"
#include "miles3d.hpp"
#include <string.h>

bool Miles3D_Render(float*, int)
{
    return false;
}

void Miles3D_SetMasterVolume(S32)
{
}

DXDEC S32 AILCALL AIL_enumerate_3D_providers(HPROENUM FAR*, HPROVIDER FAR*, C8 FAR* FAR*)
{
    return 0;
}

DXDEC M3DRESULT AILCALL AIL_open_3D_provider(HPROVIDER)
{
    return M3D_NOT_ENABLED;
}

DXDEC void AILCALL AIL_close_3D_provider(HPROVIDER)
{
}

DXDEC void AILCALL AIL_3D_provider_attribute(HPROVIDER, C8 FAR*, void FAR* val)
{
    const s32 value = -1;
    memcpy(val, &value, sizeof(value));
}

DXDEC void AILCALL AIL_set_3D_provider_preference(HPROVIDER, C8 FAR*, void FAR*)
{
}

DXDEC H3DSAMPLE AILCALL AIL_allocate_3D_sample_handle(HPROVIDER)
{
    return NULL;
}

DXDEC void AILCALL AIL_release_3D_sample_handle(H3DSAMPLE)
{
}

DXDEC void AILCALL AIL_start_3D_sample(H3DSAMPLE)
{
}

DXDEC void AILCALL AIL_end_3D_sample(H3DSAMPLE)
{
}

DXDEC S32 AILCALL AIL_set_3D_sample_info(H3DSAMPLE, AILSOUNDINFO FAR*)
{
    return 0;
}

DXDEC void AILCALL AIL_set_3D_sample_volume(H3DSAMPLE, S32)
{
}

DXDEC void AILCALL AIL_set_3D_sample_playback_rate(H3DSAMPLE, S32)
{
}

DXDEC void AILCALL AIL_set_3D_sample_loop_count(H3DSAMPLE, U32)
{
}

DXDEC void AILCALL AIL_set_3D_sample_loop_block(H3DSAMPLE, S32, S32)
{
}

DXDEC U32 AILCALL AIL_3D_sample_status(H3DSAMPLE)
{
    return SMP_DONE;
}

DXDEC void AILCALL AIL_3D_sample_float_distances(H3DSAMPLE, F32 FAR*, F32 FAR*, F32 FAR*, F32 FAR*)
{
}

DXDEC void AILCALL AIL_set_3D_position(H3DPOBJECT, F32, F32, F32)
{
}

DXDEC void AILCALL AIL_set_3D_sample_float_distances(H3DSAMPLE, F32, F32, F32, F32)
{
}

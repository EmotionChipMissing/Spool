#include "moi_plugin.h"

static void init(SDL_Window *window) {
    (void)window;
    // Moi consumes finger input directly. Interleaved synthetic mouse events
    // prevent the scroll tracker from sampling the latest drag position.
    SDL_SetHint(SDL_HINT_TOUCH_MOUSE_EVENTS, "0");
    // Moi's loop delivers one input at a time, then presents immediately.
    // Avoid an empty poll between bursts that paints the previous position.
    SDL_SetHint(SDL_HINT_POLL_SENTINEL, "0");
}

const MoiPluginV2 moi_spool_device_plugin = { .init = init };

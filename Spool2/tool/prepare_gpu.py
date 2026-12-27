"""Prepare an isolated, pinned Moi release tree for Spool's hardware-only builds."""
import argparse
import hashlib
from pathlib import Path
import shutil

HOST = Path("platforms/shared/runtime/main.c")
HOST_SHA256 = "d8808017bac22c58838587375fefd259ce01ccf1579b2548ea7efa6af3fb6ec2"

# Canvas exposes SDL's backend name after startup. Only the host can prevent
# fallback during renderer creation and device loss, before the next frame.
POLICY = r"""
static bool spool_hardware(const char *adapter) {
    // SDL 3.4 exposes names but no common physical-device type. Reject
    // missing device identification and known software ICDs / WARP.
    static const char *cpu[] = {"llvmpipe", "lavapipe", "softpipe", "swiftshader",
        "software", "basic render", "basic display", "warp", "swrast", "gdi generic",
        "virgl (llvmpipe", "mesa offscreen", "microsoft remote display"};
    if (!adapter || !*adapter) return false;
    for (size_t i = 0; i < SDL_arraysize(cpu); ++i)
        if (SDL_strcasestr(adapter, cpu[i])) return false;
    return true;
}
static SDL_Renderer *spool_no_gpu(void) {
    SDL_LogError(SDL_LOG_CATEGORY_RENDER, "Spool requires a hardware GPU. No supported adapter was available.");
    if (!smoke) SDL_ShowSimpleMessageBox(SDL_MESSAGEBOX_ERROR, "Spool",
        "Spool requires hardware graphics acceleration. Check your GPU driver and restart Spool.", NULL);
    SDL_SetError("Spool requires a hardware GPU");
    return NULL;
}
"""

SELECT = r"""
        if (ren) {
            SDL_GPUDevice *device = SDL_GetGPURendererDevice(ren);
            SDL_PropertiesID info = device ? SDL_GetGPUDeviceProperties(device) : 0;
            const char *adapter = SDL_GetStringProperty(info, SDL_PROP_GPU_DEVICE_NAME_STRING, NULL);
            const char *driver = SDL_GetStringProperty(info, SDL_PROP_GPU_DEVICE_DRIVER_NAME_STRING, NULL);
            if (spool_hardware(adapter) && (!driver || !*driver || spool_hardware(driver))) {
                SDL_Log("Spool hardware GPU: %s (%s)", adapter, SDL_GetGPUDeviceDriver(device));
                return ren;
            }
            SDL_Log("Spool rejected GPU device: %s", adapter ? adapter : "unknown");
            SDL_DestroyRenderer(ren);
            ren = NULL;
        }
    }
#ifdef MOI_LINUX
    // WSL and some Linux drivers expose hardware OpenGL without Vulkan.
    // Request OpenGL explicitly. Never ask SDL to choose a default backend.
    ren = SDL_CreateRenderer(window, "opengl");
    if (ren) {
        typedef const GLubyte *(*GetString)(GLenum);
        GetString gl_string = (GetString)SDL_GL_GetProcAddress("glGetString");
        const char *adapter = gl_string && SDL_GL_GetCurrentContext()
            ? (const char *)gl_string(GL_RENDERER) : NULL;
        if (!SDL_strcmp(SDL_GetRendererName(ren), "opengl") && spool_hardware(adapter)) {
            SDL_Log("Spool hardware GPU: %s (OpenGL)", adapter);
            return ren;
        }
        SDL_Log("Spool rejected OpenGL device: %s", adapter ? adapter : "unknown");
        SDL_DestroyRenderer(ren);
    }
#endif
    return spool_no_gpu();
}
"""


def patch(text):
    if hashlib.sha256(text.encode()).hexdigest() != HOST_SHA256:
        raise ValueError("Unexpected Moi host. Recheck GPU support before updating the patch.")
    pos = text.index("static SDL_Renderer *create_renderer(")
    text = text[:pos] + POLICY + text[pos:]
    pos = text.index('        SDL_Log("moi: using default renderer on Android emulator");')
    end = text.index("\n    }", pos)
    text = text[:pos] + "        return spool_no_gpu();" + text[end:]
    pos = text.index("        if (ren) {", text.index("static SDL_Renderer *create_renderer("))
    end = text.index("\n#ifdef MOI_LINUX", pos)
    text = text[:pos] + SELECT + text[end:]
    pos = text.index('    const char *choice = SDL_GetHint("MOI_RENDERER");')
    end = text.index("\n    if (renderer", pos)
    text = text[:pos] + '    renderer = window ? create_renderer("gpu") : NULL;' + text[end:]
    text = text.replace('renderer = create_renderer("software");', 'renderer = create_renderer("gpu");')
    if 'SDL_SOFTWARE_RENDERER' in text or text.count('create_renderer("gpu")') != 2:
        raise ValueError("GPU startup and recovery must be paired")
    return text


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("moi_source", type=Path)
    parser.add_argument("destination", type=Path)
    args = parser.parse_args()
    source = args.moi_source.resolve(strict=True)
    target = args.destination.resolve()
    if source == target or source in target.parents or target.exists():
        parser.error("Choose a fresh path outside the original SDK")
    if (source / "VERSION").read_text().strip() != "2.12.0":
        parser.error("Expected Moi 2.12.0")
    result = patch((source / HOST).read_text(encoding="utf-8"))
    shutil.copytree(source, target, ignore=shutil.ignore_patterns(
        "build", ".git", ".gradle", ".cxx", "local.properties", ".env*", "*.keystore", "*.jks"))
    with (target / HOST).open("w", encoding="utf-8", newline="\n") as out:
        out.write(result)
    print("Prepared isolated Moi 2.12.0 GPU host in", target)


if __name__ == "__main__":
    main()

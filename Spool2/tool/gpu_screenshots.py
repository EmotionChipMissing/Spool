"""Use a GPU texture in Moi 2.12's isolated screenshot test host only."""
import sys
from pathlib import Path

sdk = Path(sys.argv[1])
if 'spool_hardware(' not in (sdk / 'platforms/shared/runtime/main.c').read_text(encoding="utf-8"):
    raise SystemExit('Use the isolated prepare_gpu.py output')
cli = sdk / 'tools/cli/test.ss'
source = cli.read_text(encoding='utf-8')
start = source.index('      (putenv "SDL_VIDEODRIVER" "dummy")')
end = source.index('      (printf "Screenshot results', start)
cli.write_text(source[:start] + '      (putenv "MOI_RENDERER" "gpu")\n' + source[end:], encoding='utf-8')
canvas = sdk / 'platforms/shared/rendering/canvas.c'
source = canvas.read_text(encoding='utf-8')
start = source.index('    int actual_w, actual_h;', source.index('static int moi_test_frame('))
end = source.index('    width = (float)(w / dpi);', start)
source = source[:start] + """
    // GPU swapchains are not resized synchronously on hidden windows.
    static SDL_Texture *test_target;
    if (!SDL_SetRenderTarget(renderer, NULL)) return 0;
    SDL_DestroyTexture(test_target);
    test_target = SDL_CreateTexture(renderer, SDL_PIXELFORMAT_RGBA32, SDL_TEXTUREACCESS_TARGET, w, h);
    if (!test_target || !SDL_SetRenderTarget(renderer, test_target) ||
        !SDL_SetRenderLogicalPresentation(renderer, 0, 0, SDL_LOGICAL_PRESENTATION_DISABLED) ||
        !SDL_SetRenderScale(renderer, (float)dpi, (float)dpi) ||
        !SDL_SetRenderDrawColor(renderer, 0, 0, 0, 0) || !SDL_RenderClear(renderer)) return 0;
""" + source[end:]
canvas.write_text(source, encoding="utf-8")

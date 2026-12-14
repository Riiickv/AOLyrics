#include <jni.h>
#include <math.h>
#include <stdbool.h>
#include <stdint.h>
#include <stdlib.h>
#include <string.h>

#define CELL 8.f
#define STEP 6.f
#define ZONE 17.f
#define WIDE 1.45f
#define MARK 32.f
#define RISE 5.f
#define DARK 16.f
#define SHOVE 40.f

static float sines[2048], bells[1025];
static bool ready;

static inline float wave(float x) { return sines[(int) (x * 325.9493f) & 2047]; }
static inline float bell(float x) { return x >= 8.f ? 0.f : bells[(int) (x * 128.f)]; }
static inline float lo(float a, float b) { return a < b ? a : b; }
static inline float hi(float a, float b) { return a > b ? a : b; }
static inline float in(float x, float a, float b) { return lo(hi(x, a), b); }
static inline int least(int a, int b) { return a < b ? a : b; }
static inline int most(int a, int b) { return a > b ? a : b; }

typedef struct { float l, t, r, b, round, power; } Thing;

static float *across[8], *down[8], *air, *rowAt;
static uint8_t *near, *reached, *around;
static int *beside;
static int wideBells, tallBells, squares, airs, rowsKept;

static void room(int wb, int tb, int sq, int ai, int ro) {
    if (wb > wideBells) { wideBells = wb; for (int k = 0; k < 8; k++) across[k] = realloc(across[k], wb * sizeof(float)); }
    if (tb > tallBells) { tallBells = tb; for (int k = 0; k < 8; k++) down[k] = realloc(down[k], tb * sizeof(float)); }
    if (sq > squares) { squares = sq; near = realloc(near, sq); reached = realloc(reached, sq); around = realloc(around, sq); beside = realloc(beside, sq * sizeof(int)); }
    if (ai > airs) { airs = ai; air = realloc(air, ai * sizeof(float)); }
    if (ro > rowsKept) { rowsKept = ro; rowAt = realloc(rowAt, ro * sizeof(float)); }
}

static jint weave(JNIEnv *env, jobject self, jfloatArray numbers, jfloatArray wallsIn, jint walls, jfloatArray textsIn, jint texts, jint columns, jint rows, jint pale, jobjectArray lots, jfloatArray spotsOut, jintArray tintsOut) {
    if (!ready) {
        for (int i = 0; i < 2048; i++) sines[i] = sinf((float) i / 2048.f * 2.f * (float) M_PI);
        for (int i = 0; i < 1025; i++) bells[i] = expf((float) -i / 128.f);
        ready = true;
    }
    float c[64];
    (*env)->GetFloatArrayRegion(env, numbers, 0, 64, c);
    const float *at = c;
#define N (*at++)
    const float w = N, height = N, unit = N, time = N, flow = N;
    const float foot = N, bend = N, beat = N, high = N, edge = N, pool = N, power = N, raise = N, head = N, voice = N, dots = N;
    const float clearing = N, floor_ = N, middle = N, reach = N, need = N, slim = N, centre = N;
    const float voiceX = N, voiceY = N, headX = N, headY = N;
    float spot[6], amp[3], broad[3], base[6];
    for (int k = 0; k < 6; k++) spot[k] = N;
    for (int k = 0; k < 3; k++) amp[k] = N;
    for (int k = 0; k < 3; k++) broad[k] = N;
    for (int k = 0; k < 6; k++) base[k] = N;
    const float aura = N;
    const float halo = N, hx0 = N, hy0 = N, hx1 = N, hy1 = N;
#undef N
    const float auraX = voiceX + voiceY > 1.f ? voiceX : w * .5f, auraY = voiceX + voiceY > 1.f ? voiceY : height * .45f;
    const int n = columns * rows;
    const float block = DARK * unit, cell = CELL * unit, row = cell * .5f, tall = rows * row, zone = ZONE * unit;
    const int wideIn = (int) (w / block) + 2, tallIn = (int) (hi(foot, 0.f) / block) + 2;
    const int wideAir = wideIn + 3, tallAir = tallIn + 3;
    const int wb = (int) (w / STEP) + 2, tb = (int) (height / STEP) + 2;
    room(wb, tb, wideIn * tallIn, wideAir * tallAir * 3, rows);

    Thing *wall = NULL, *text = NULL;
    Thing few[96];
    if (walls > 64) walls = 64;
    if (texts > 32) texts = 32;
    wall = few; text = few + 64;
    (*env)->GetFloatArrayRegion(env, wallsIn, 0, walls * 6, (float *) wall);
    (*env)->GetFloatArrayRegion(env, textsIn, 0, texts * 6, (float *) text);

    for (int side = 0; side < 2; side++) for (int k = 0; k < 8; k++) {
        float mid, half;
        if (k < 3) { mid = spot[k * 2 + side]; half = w * .46f * WIDE * broad[k]; }
        else if (k < 6) { mid = side ? foot + 12 * unit : base[(k - 3) * 2]; half = side ? base[(k - 3) * 2 + 1] * WIDE : w * .40f * WIDE; }
        else if (k == 6) { mid = side ? headY : headX; half = w * (side ? .12f : .55f) * WIDE; }
        else { mid = side ? voiceY : voiceX; half = (side ? 70 * unit : w * .55f) * WIDE; }
        const float a = k < 3 && !side ? amp[k] : 1.f;
        float *out = side ? down[k] : across[k];
        const int m = side ? tb : wb;
        for (int q = 0; q < m; q++) { const float u = (q * STEP - mid) / half; out[q] = a * expf(-u * u); }
    }
    const float depth = 1.f / (w * .11f * WIDE * .8f * (1.f + .3f * beat));
    const float extra = hi(need - slim, 0.f);

#define LIGHT(x, y) \
    const int ix = least(most((int) ((x) / STEP), 0), wb - 1), iy = least(most((int) ((y) / STEP), 0), tb - 1); \
    const float ex = lo(x, w - (x)), ey = lo(y, foot - (y)); \
    const float inside = hi(ex < bend && ey < bend ? bend - sqrtf((bend - ex) * (bend - ex) + (bend - ey) * (bend - ey)) : lo(ex, ey), 0.f) * depth; \
    const float rim = edge * bell(.9f * inside * inside); \
    float l0 = (pool * .85f * across[3][ix] * down[3][iy] + rim * (.02f + .95f * across[0][ix] * down[0][iy])) * power; \
    float l1 = (pool * .85f * across[4][ix] * down[4][iy] + rim * (.02f + .95f * across[1][ix] * down[1][iy])) * power; \
    float l2 = (pool * .85f * across[5][ix] * down[5][iy] + rim * (.02f + .95f * across[2][ix] * down[2][iy])) * power; \
    if (raise > 0.f) { const float back = raise * .6f * bell((foot - (y)) / (46.f * unit)) * power; l0 += back * (1.f - (x) / w); l1 += back * (x) / w; } \
    if (head > 0.f) { const float t = head * .34f * across[6][ix] * down[6][iy]; l0 += t * .75f; l1 += t * .35f; } \
    if (voice > .02f) { const float t = voice * .5f * across[7][ix] * down[7][iy] * lo((l0 + l1 + l2) * 3.f, 1.f); l0 += t * .6f; l1 += t * .4f; } \
    if (aura > 0.f) { const float ux = ((x) - auraX) / (w * .5f), uy = ((y) - auraY) / (170.f * unit); const float t = aura * 1.1f * bell(2.f * (ux * ux + uy * uy)) * power; l0 += t * amp[0]; l1 += t * amp[1]; l2 += t * amp[2]; } \
    if (halo > 0.f) { const float qx = hi(hi(hx0 - (x), (x) - hx1), 0.f), qy = hi(hi(hy0 - (y), (y) - hy1), 0.f); const float t = halo * .8f * (1.f + .8f * beat) * bell((qx * qx + qy * qy) / (6000.f * unit * unit * (1.f + .6f * beat))); l0 += t * .5f; l1 += t * .3f; l2 += t * .2f; }

#define SEEN .075f
    for (int j = 0; j < tallIn; j++) for (int k = 0; k < wideIn; k++) {
        const float x = lo(k * block, w), y = lo(j * block, foot);
        const float t = (y - middle) / reach;
        const bool taken = clearing > .95f && y < floor_ && fabsf(x - centre) < slim + extra * bell(t * t);
        bool any = false;
        if (!taken) { LIGHT(x, y) any = l0 + l1 + l2 > SEEN * .95f; }
        near[j * wideIn + k] = any;
    }
    for (int j = 0; j < tallIn; j++) for (int k = 0; k < wideIn; k++) {
        uint8_t any = 0, some = 0;
        const int a0 = most(k - 3, 0), a1 = least(k + 4, wideIn - 1), s0 = most(k - 1, 0), s1 = least(k + 2, wideIn - 1);
        for (int b = most(j - 3, 0); b <= least(j + 4, tallIn - 1); b++) {
            const uint8_t *p = near + b * wideIn;
            for (int a = a0; a <= a1; a++) any |= p[a];
            if (b >= j - 1 && b <= j + 2) for (int a = s0; a <= s1; a++) some |= p[a];
        }
        around[j * wideIn + k] = any;
        reached[j * wideIn + k] = some;
    }
    const bool few32 = walls <= 32;
    for (int q = 0; q < wideIn * tallIn; q++) beside[q] = few32 ? 0 : -1;
    if (few32) for (int b = 0; b < walls; b++) {
        const Thing *r = wall + b;
        const float far = zone + SHOVE * unit;
        const int j1 = least((int) ((r->b + far) / block), tallIn - 1), k1 = least((int) ((r->r + far) / block), wideIn - 1);
        for (int j = (int) (hi(r->t - far, 0.f) / block); j <= j1; j++) for (int k = (int) (hi(r->l - far, 0.f) / block); k <= k1; k++) beside[j * wideIn + k] |= (int) (1u << b);
    }
    for (int j = 0; j < tallAir; j++) {
        const float v = (j - 1) * DARK;
        const float w0 = wave(v * .012f - flow * .11f), w1 = wave(v * .009f + flow * .13f);
        for (int k = 0; k < wideAir; k++) {
            const float u = (k - 1) * DARK;
            float *p = air + (j * wideAir + k) * 3;
            p[0] = .6f * wave(u * .016f + flow * .24f + 1.7f * w0) + .4f * wave(v * .020f - flow * .2f + 1.2f * wave(u * .009f + flow * .14f));
            p[1] = 11.f * wave(v * .021f + flow * .31f + 1.3f * wave(u * .011f - flow * .17f));
            p[2] = 9.f * wave(u * .024f - flow * .27f + 1.3f * w1);
        }
    }
    const float climb = flow * RISE * unit;
    for (int q = 0; q < rows; q++) { float y = fmodf(q * row - climb, tall); if (y < 0) y += tall; rowAt[q] = y - 4 * row; }

    float *lot[10];
    jfloatArray lotOf[10];
    for (int k = 0; k < 10; k++) { lotOf[k] = (*env)->GetObjectArrayElement(env, lots, k); if ((*env)->GetArrayLength(env, lotOf[k]) < n) return 0; }
    if ((*env)->GetArrayLength(env, spotsOut) < n * 6 || (*env)->GetArrayLength(env, tintsOut) < n * 3) return 0;
    for (int k = 0; k < 10; k++) lot[k] = (*env)->GetPrimitiveArrayCritical(env, lotOf[k], NULL);
    float *spots = (*env)->GetPrimitiveArrayCritical(env, spotsOut, NULL);
    int32_t *tints = (*env)->GetPrimitiveArrayCritical(env, tintsOut, NULL);
    const float *restrict give = lot[0], *restrict phase = lot[1], *restrict bulk = lot[2], *restrict keen = lot[3], *restrict offX = lot[4], *restrict offY = lot[5], *restrict dx = lot[6], *restrict dy = lot[7];
    float *restrict px = lot[8], *restrict py = lot[9];
    const float deepest = foot + 3 * block, close = 10.f * unit, fade = 32.f * unit, tight = 13.f * unit;
    const float perBlock = 1.f / block, perPatch = 1.f / (w * w * .09f);
    int count = 0;
    for (int i = 0; i < n; i++) {
        const int q = i / columns;
        float y = rowAt[q] + offY[i] * unit;
        float x = (i - q * columns - 1 + (q & 1) * .5f) * cell + offX[i] * unit;
        const int here = least((int) (hi(y, 0.f) * perBlock), tallIn - 1) * wideIn + (int) (in(x, 0.f, w) * perBlock);
        const float gone = fabsf(dx[i]) + fabsf(dy[i]);
        if (y > deepest || (gone < 24.f && !(gone > 2.f || beside[here] ? around[here] : reached[here]))) { px[i] = x; py[i] = y; continue; }
        const float gu = in(x * perBlock + 1.f, 0.f, wideAir - 1.001f), gv = in(y * perBlock + 1.f, 0.f, tallAir - 1.001f);
        const int gi = (int) gu, gj = (int) gv;
        const float su = gu - gi, sv = gv - gj;
        const float *p0 = air + (gj * wideAir + gi) * 3, *p1 = p0 + wideAir * 3;
        const float m1 = su * (1.f - sv), m2 = (1.f - su) * sv, m3 = su * sv, m0 = 1.f - m1 - m2 - m3;
        const float f = p0[0] * m0 + p0[3] * m1 + p1[0] * m2 + p1[3] * m3;
        const float f0 = in((f + .5f + .5f * beat) / 1.1f, 0.f, 1.f);
        float patch = f0 * f0 * (3 - 2 * f0);
        if (voice > .02f) {
            const float ox = (x - voiceX) / (w * .62f), oy = (y - voiceY) / (80.f * unit);
            patch = hi(patch, lo(voice * 1.1f * bell(ox * ox + oy * oy), 1.f));
        }
        if (patch < .02f && gone == 0.f) { px[i] = x; py[i] = y; continue; }
        x += (p0[1] * m0 + p0[4] * m1 + p1[1] * m2 + p1[4] * m3 + wave(time * (.5f + .5f * keen[i]) + phase[i]) * 1.6f + dx[i]) * unit;
        y += (p0[2] * m0 + p0[5] * m1 + p1[2] * m2 + p1[5] * m3 + wave(time * (.4f + .5f * bulk[i]) + phase[i] * 1.7f) * 1.6f + dy[i]) * unit;
        for (int k = 0; k < 3; k++) {
            const float ox = x - base[k * 2], oy = y - foot, d = ox * ox + oy * oy, d2 = d * perPatch;
            if (d2 < 4.f) { const float m = pool * (9.f + 12.f * beat * give[i]) * unit * bell(d2) / sqrtf(d + 1.f); x += ox * m; y += oy * m; }
        }
        float free_ = 1.f;
        const uint32_t by = walls ? (uint32_t) beside[least((int) (hi(y, 0.f) * perBlock), tallIn - 1) * wideIn + (int) (in(x, 0.f, w) * perBlock)] : 0;
        if (by) for (int k = 0; k < walls; k++) {
            if (few32 && !(by >> k & 1)) continue;
            const Thing *r = wall + k;
            if (x < r->l - zone || x > r->r + zone || y < r->t - zone || y > r->b + zone) continue;
            const float ox = x - (r->l + r->r) / 2, oy = y - (r->t + r->b) / 2, hw = (r->r - r->l) / 2, hh = (r->b - r->t) / 2;
            const float round = lo(r->round, lo(hw, hh));
            const float qx = fabsf(ox) - (hw - round), qy = fabsf(oy) - (hh - round);
            float nx, ny, far;
            if (qx > 0 && qy > 0) { const float m = hi(sqrtf(qx * qx + qy * qy), .01f); far = m - round; nx = qx / m; ny = qy / m; }
            else if (qx > qy) { far = qx - round; nx = 1; ny = 0; }
            else { far = qy - round; nx = 0; ny = 1; }
            if (far >= zone) continue;
            if (far <= -zone) { free_ *= 1.f - r->power; if (free_ < .02f) break; continue; }
            const float gap = (3.f + 2.f * bulk[i]) * unit;
            const float go = (gap + (far + zone) / (2 * zone) * (zone - gap) - far) * r->power;
            x += (ox < 0 ? -nx : nx) * go;
            y += (oy < 0 ? -ny : ny) * go;
            free_ *= 1.f - r->power * (1.f - lo((far + zone) / zone, 1.f));
        }
        if (by && free_ > .02f) {
            float squeezed = 0.f;
            for (int k = 0; k < walls; k++) {
                if (few32 && !(by >> k & 1)) continue;
                const Thing *r = wall + k;
                if (r->power <= .5f || x < r->l - tight || x > r->r + tight || y < r->t - tight || y > r->b + tight) continue;
                const float hw = (r->r - r->l) / 2, hh = (r->b - r->t) / 2, round = lo(r->round, lo(hw, hh));
                const float qx = fabsf(x - (r->l + r->r) / 2) - (hw - round), qy = fabsf(y - (r->t + r->b) / 2) - (hh - round);
                const float far = (qx > 0 && qy > 0 ? sqrtf(qx * qx + qy * qy) : hi(qx, qy)) - round;
                if (far < 0) { free_ = 0; break; }
                squeezed += hi(1.f - far / tight, 0.f);
            }
            free_ *= in((1.f - squeezed) / .22f, 0.f, 1.f);
        }
        px[i] = x;
        py[i] = y;
        if (free_ < .02f || x < -cell || x > w + cell || y < -cell || y >= foot) continue;
        float small = 1.f;
        if (clearing > 0.f) {
            const float t = (y - middle) / reach;
            const float ox = hi(fabsf(x - centre) - slim - extra * bell(t * t), 0.f), oy = hi(y - floor_, 0.f);
            const float g = lo(sqrtf(ox * ox + oy * oy) / (fade * (1.1f + 1.3f * keen[i] + .5f * wave(phase[i] * 5.f))), 1.f);
            small = 1.f - clearing * (1.f - g * g * (3 - 2 * g));
        }
        if (small > .03f) for (int k = 0; k < texts; k++) {
            const Thing *r = text + k;
            const float ox = hi(hi(r->l - x, x - r->r), 0.f), oy = hi(hi(r->t - y, y - r->b), 0.f);
            if (ox > close + fade || oy > close + fade) continue;
            const float g = in((sqrtf(ox * ox + oy * oy) - close) / fade, 0.f, 1.f);
            small *= 1.f - r->power * (1.f - g * g * (3 - 2 * g));
        }
        if (small < .06f) continue;
        LIGHT(x, y)
        const float sum = l0 + l1 + l2;
        if (sum < SEEN) continue;
        const float lit = 1.f - bell(sum);
        const float t0 = in((lit - .04f) / .86f, 0.f, 1.f), glow = t0 * t0 * (3 - 2 * t0);
        float much = hi(patch, .75f * lo(gone / 12.f, 1.f)) * (.35f * lo(1.f, glow * 3.f) + .65f * glow);
        much *= 1.f + keen[i] * (1.3f * high + .25f * wave(time * 1.3f + phase[i] * 3.f));
        if (much < .025f) continue;
        much = lo(much, 1.f);
        const float alpha = in(free_ * dots * (.3f + .42f * much) * (1.f - .35f * lit * lit) * lo((much - .02f) / .1f, 1.f), 0.f, 1.f);
        const float rad = unit * (1.65f + .5f * beat * give[i]) * small * sqrtf(much) * bulk[i] * MARK / (MARK - 6.f);
        float *s = spots + count * 6;
        s[0] = x - rad; s[1] = y - rad; s[2] = x + 3 * rad; s[3] = y - rad; s[4] = x - rad; s[5] = y + 3 * rad;
        int32_t *e = tints + count * 3;
        e[0] = e[1] = e[2] = (int32_t) ((uint32_t) (alpha * 255.f) << 24 | (uint32_t) pale);
        count++;
    }
    (*env)->ReleasePrimitiveArrayCritical(env, tintsOut, tints, 0);
    (*env)->ReleasePrimitiveArrayCritical(env, spotsOut, spots, 0);
    for (int k = 9; k >= 0; k--) (*env)->ReleasePrimitiveArrayCritical(env, lotOf[k], lot[k], k < 8 ? JNI_ABORT : 0);
    return count;
}

JNIEXPORT jint JNI_OnLoad(JavaVM *vm, void *unused) {
    JNIEnv *env;
    if ((*vm)->GetEnv(vm, (void **) &env, JNI_VERSION_1_6) != JNI_OK) return -1;
    const JNINativeMethod method = {"weave", "([F[FI[FIIII[[F[F[I)I", (void *) weave};
    const jclass field = (*env)->FindClass(env, "com/riiick/aolyrics/ui/Weave");
    return field && (*env)->RegisterNatives(env, field, &method, 1) == JNI_OK ? JNI_VERSION_1_6 : -1;
}

// GravEngine.h - Gravitational Wave Engine: GravSynth (inst 13) + GravFX (fx 28) + 420 presets + telemetry
#pragma once
#include "Instruments.h"
#include "Effects.h"
#include <atomic>
#include <cstdio>

namespace mdaw {

struct GravFrame {
    float phase = 0.f;       // [0..1] orbital / chirp phase
    float stage = 0.f;       // 0=IDLE, 1=INSPIRAL, 2=MERGER, 3=RINGDOWN
    float hPlus = 0.f;       // [-1..1] + polarization strain
    float hCross = 0.f;      // [-1..1] x polarization strain
    float radius = 1.f;      // [0..1] binary separation r/r0
    float angle = 0.f;       // [0..2pi] orbital angle
    float flash = 0.f;       // [0..1] merger event horizon flash
    float level = 0.f;       // [0..1] output peak
};

struct GravScope {
    static constexpr int N = 64;
    GravFrame ring[N];
    std::atomic<int> wp{0};
    void push(const GravFrame& f) {
        int i = wp.load(std::memory_order_relaxed) & (N - 1);
        ring[i] = f;
        wp.store(i + 1, std::memory_order_release);
    }
    GravFrame latest() const {
        int i = (wp.load(std::memory_order_acquire) - 1) & (N - 1);
        return ring[i];
    }
};

constexpr int GRAV_PRESET_TOTAL = 420;
constexpr int GRAV_SYNTH_PRESETS = 370; // Banks 0..5 (70+70+70+60+60+40)
constexpr int GRAV_FX_PRESETS = 50;     // Bank 6 (370..419)

inline int gravPresetBank(int idx) {
    if (idx < 70) return 0;   // Binary Mergers (70)
    if (idx < 140) return 1;  // Event Horizon Bass (70)
    if (idx < 210) return 2;  // Cosmic Drones & Pads (70)
    if (idx < 270) return 3;  // Spacetime Leads & Plucks (60)
    if (idx < 330) return 4;  // Relativistic FX & Risers (60)
    if (idx < 370) return 5;  // Gravitational Percussion (40)
    return 6;                 // GravFX Processors (50)
}

inline void gravPresetName(int idx, char* buf, int cap) {
    idx = std::max(0, std::min(GRAV_PRESET_TOTAL - 1, idx));
    static const char* kSig[14] = {
        "GW150914 First Chirp", "GW170817 Neutron Collision", "GW190521 Intermediate BH", "Sagittarius A* Core",
        "Gargantua Horizon 808", "Singularity Sub Drop", "Kerr Extremal Spin", "Event Horizon Reese",
        "Interstellar Void Drone", "Accretion Disk Pad", "Photon Ring Bell", "Quasinormal Lead",
        "LIGO Plus Interferometer", "Triggered Merger Warp"
    };
    if (idx < 10) { std::snprintf(buf, cap, "%s", kSig[idx]); return; }
    if (idx == 210) { std::snprintf(buf, cap, "%s", kSig[10]); return; }
    if (idx == 211) { std::snprintf(buf, cap, "%s", kSig[11]); return; }
    if (idx == 370) { std::snprintf(buf, cap, "%s", kSig[12]); return; }
    if (idx == 371) { std::snprintf(buf, cap, "%s", kSig[13]); return; }
    static const char* kBankTag[7] = { "Merger", "HorizonBass", "CosmicDrone", "SpacetimeLead", "RelativisticFX", "GravPerc", "GravFX" };
    static const int kOff[7] = { 0, 70, 140, 210, 270, 330, 370 };
    int b = gravPresetBank(idx);
    std::snprintf(buf, cap, "%s %02d", kBankTag[b], (idx - kOff[b]) + 1);
}

inline void gravFillSynthPreset(int idx, float p[16]) {
    idx = std::max(0, std::min(GRAV_SYNTH_PRESETS - 1, idx));
    int bank = gravPresetBank(idx);
    uint32_t h = (uint32_t)(idx + 1) * 2654435761u;
    auto u = [&](int shift) { return ((h >> shift) & 255u) / 255.f; };
    float t = (idx % 70) / 69.f;
    // p: [0]ChirpMass [1]KerrSpin [2]Ringdown [3]SpaceDrone [4]MergerSub [5]HorizonDrive [6]QnmFilter [7]QnmBell
    //    [8]Reso [9]ChirpDepth [10]Atk [11]Dec [12]Sus [13]Rel [14]StereoOrbit [15]OutGain
    switch (bank) {
        case 0: // Binary Mergers (70): classic inspiral -> merger -> ringdown chirps
            p[0] = 0.25f + 0.65f * t; p[1] = 0.35f + 0.6f * u(8); p[2] = 0.35f + 0.45f * u(16);
            p[3] = 0.15f + 0.35f * u(4); p[4] = 0.45f + 0.45f * u(12); p[5] = 0.25f + 0.5f * t;
            p[6] = 0.55f + 0.4f * u(20); p[7] = 0.25f + 0.45f * u(2); p[8] = 0.2f + 0.35f * u(6);
            p[9] = 0.55f + 0.4f * t; p[10] = 0.01f + 0.08f * u(10); p[11] = 0.45f + 0.35f * u(14);
            p[12] = 0.35f + 0.4f * u(18); p[13] = 0.35f + 0.35f * u(22); p[14] = 0.5f + 0.45f * u(3); p[15] = 0.72f;
            break;
        case 1: // Event Horizon Bass (70): heavy gravitational 808s & sub basses
            p[0] = 0.12f + 0.28f * t; p[1] = 0.2f + 0.45f * u(8); p[2] = 0.45f + 0.4f * u(16);
            p[3] = 0.08f + 0.22f * u(4); p[4] = 0.75f + 0.25f * u(12); p[5] = 0.45f + 0.45f * t;
            p[6] = 0.32f + 0.38f * u(20); p[7] = 0.1f + 0.25f * u(2); p[8] = 0.25f + 0.4f * u(6);
            p[9] = 0.35f + 0.45f * t; p[10] = 0.005f + 0.02f * u(10); p[11] = 0.5f + 0.35f * u(14);
            p[12] = 0.55f + 0.35f * u(18); p[13] = 0.3f + 0.3f * u(22); p[14] = 0.2f + 0.35f * u(3); p[15] = 0.76f;
            break;
        case 2: // Cosmic Drones & Pads (70): deep space ambient pads & evolving drones
            p[0] = 0.65f + 0.32f * t; p[1] = 0.5f + 0.48f * u(8); p[2] = 0.75f + 0.23f * u(16);
            p[3] = 0.68f + 0.3f * t; p[4] = 0.3f + 0.35f * u(12); p[5] = 0.15f + 0.35f * u(24);
            p[6] = 0.45f + 0.45f * u(20); p[7] = 0.35f + 0.45f * u(2); p[8] = 0.18f + 0.3f * u(6);
            p[9] = 0.25f + 0.35f * u(1); p[10] = 0.25f + 0.45f * t; p[11] = 0.6f + 0.3f * u(14);
            p[12] = 0.8f + 0.18f * u(18); p[13] = 0.65f + 0.3f * u(22); p[14] = 0.7f + 0.28f * u(3); p[15] = 0.68f;
            break;
        case 3: // Spacetime Leads & Plucks (60): melodic leads, plucks & QNM bells
            p[0] = 0.08f + 0.25f * u(5); p[1] = 0.55f + 0.42f * t; p[2] = 0.3f + 0.45f * u(16);
            p[3] = 0.25f + 0.35f * u(4); p[4] = 0.2f + 0.35f * u(12); p[5] = 0.2f + 0.4f * u(24);
            p[6] = 0.62f + 0.35f * u(20); p[7] = 0.45f + 0.5f * t; p[8] = 0.2f + 0.35f * u(6);
            p[9] = 0.15f + 0.35f * u(1); p[10] = 0.005f + 0.05f * u(10); p[11] = 0.28f + 0.4f * u(14);
            p[12] = 0.3f + 0.45f * u(18); p[13] = 0.25f + 0.35f * u(22); p[14] = 0.45f + 0.4f * u(3); p[15] = 0.72f;
            break;
        case 4: // Relativistic FX & Risers (60): cinematic risers, drops & impacts
            p[0] = 0.55f + 0.43f * t; p[1] = 0.6f + 0.38f * u(8); p[2] = 0.55f + 0.4f * u(16);
            p[3] = 0.5f + 0.45f * u(4); p[4] = 0.55f + 0.42f * u(12); p[5] = 0.4f + 0.55f * t;
            p[6] = 0.5f + 0.48f * u(20); p[7] = 0.4f + 0.55f * u(2); p[8] = 0.35f + 0.45f * u(6);
            p[9] = 0.7f + 0.28f * t; p[10] = 0.05f + 0.35f * t; p[11] = 0.55f + 0.4f * u(14);
            p[12] = 0.45f + 0.45f * u(18); p[13] = 0.5f + 0.45f * u(22); p[14] = 0.65f + 0.33f * u(3); p[15] = 0.70f;
            break;
        default: // Gravitational Percussion (40): cosmic kicks, metallic snares & pulsars
            p[0] = 0.04f + 0.16f * t; p[1] = 0.45f + 0.5f * u(8); p[2] = 0.15f + 0.35f * u(16);
            p[3] = 0.1f + 0.25f * u(4); p[4] = 0.7f + 0.28f * u(12); p[5] = 0.5f + 0.45f * t;
            p[6] = 0.45f + 0.5f * u(20); p[7] = 0.35f + 0.6f * u(2); p[8] = 0.25f + 0.4f * u(6);
            p[9] = 0.65f + 0.33f * t; p[10] = 0.002f + 0.008f * u(10); p[11] = 0.16f + 0.28f * u(14);
            p[12] = 0.05f + 0.15f * u(18); p[13] = 0.12f + 0.22f * u(22); p[14] = 0.25f + 0.45f * u(3); p[15] = 0.76f;
            break;
    }
}

inline void gravFillFxPreset(int fxIdx, float p[8]) {
    fxIdx = std::max(0, std::min(GRAV_FX_PRESETS - 1, fxIdx));
    uint32_t h = (uint32_t)(fxIdx + 371) * 2654435761u;
    auto u = [&](int s) { return ((h >> s) & 255u) / 255.f; };
    float t = fxIdx / 49.f;
    // p: [0]Rate [1]Depth [2]Polarization(+/x) [3]StereoPhase [4]Mode(LFO/Trig) [5]Sensitivity [6]Drive [7]Mix
    p[0] = 0.15f + 0.75f * t;
    p[1] = 0.25f + 0.65f * u(8);
    p[2] = (fxIdx % 3 == 0) ? 0.f : (fxIdx % 3 == 1 ? 1.f : 0.5f);
    p[3] = 0.2f + 0.75f * u(16);
    p[4] = (fxIdx >= 25) ? 0.85f : 0.15f; // first 25 LFO Mode, next 25 Triggered Mode
    p[5] = 0.3f + 0.55f * u(4);
    p[6] = 0.15f + 0.6f * u(12);
    p[7] = 0.45f + 0.5f * u(20);
}

class GravSynth : public Instrument {
public:
    static constexpr int VOICES = 8;
    static constexpr int DLY_N = 4096;
    struct Voice {
        bool on = false, gate = false; int note = -1; float vel = 0.f; uint32_t age = 0;
        double tSec = 0.0, ph = 0.0, phSub = 0.0, phBell = 0.0;
        float fNote = 110.f, fCur = 110.f, mergerFlash = 0.f, subEnv = 0.f;
        float lpL = 0.f, bpL = 0.f, lpR = 0.f, bpR = 0.f;
        Adsr env;
    };
    Voice vs[VOICES];
    uint32_t clock = 0;
    int presetIdx = 0;
    float spL[DLY_N] = {}, spR[DLY_N] = {};
    int spWp = 0;
    GravScope scope;

    GravSynth() { type = 13; loadPreset(0); }
    void loadPreset(int idx) {
        presetIdx = std::max(0, std::min(GRAV_SYNTH_PRESETS - 1, idx));
        gravFillSynthPreset(presetIdx, p);
    }
    void setExt(int id, float val) override {
        if (id == 0) loadPreset((int)std::lround(val));
    }
    float getExt(int id) const override {
        if (id == 0) return (float)presetIdx;
        return 0.f;
    }
    void noteOn(int note, float vel) override {
        int k = -1; uint32_t oldest = 0;
        for (int i = 0; i < VOICES; i++) if (!vs[i].on) { k = i; break; }
        if (k < 0) for (int i = 0; i < VOICES; i++) { uint32_t a = clock - vs[i].age; if (a >= oldest) { oldest = a; k = i; } }
        Voice& x = vs[k];
        x.on = true; x.gate = true; x.note = note; x.vel = clampf(vel, 0.05f, 1.f); x.age = ++clock;
        x.tSec = 0.0; x.ph = 0.0; x.phSub = 0.0; x.phBell = 0.0;
        x.fNote = midiToHz((float)note); x.fCur = x.fNote;
        x.mergerFlash = 0.f; x.subEnv = 0.f;
        x.lpL = x.bpL = x.lpR = x.bpR = 0.f;
        x.env.on();
    }
    void noteOff(int note) override { for (auto& x : vs) if (x.on && x.gate && x.note == note) { x.gate = false; x.env.off(); } }
    void allOff() override { for (auto& x : vs) { x.on = false; x.gate = false; } }

    void render(float* l, float* r, int n, double) override {
        float chirpMass = v(0), kerrSpin = v(1) * 0.998f, ringTime = 0.08f + v(2) * 3.5f;
        float spaceAmt = v(3), subAmt = v(4), drive = 1.f + v(5) * 9.f;
        float cutHz = expMap(v(6), 60.f, 16000.f), bellAmt = v(7), reso = 0.7f + v(8) * 6.f;
        float chirpDepth = v(9), orbitWidth = v(14), outGain = v(15) * 0.65f;
        float tMerger = 0.03f + chirpMass * 1.65f;
        float fSvf = clampf(2.f * std::sin(PI_F * cutHz / SR), 0.005f, 1.15f), qDamp = clampf(1.f / reso, 0.16f, 1.5f);
        float atk = 0.002f + v(10) * 1.2f, dec = 0.04f + v(11) * 2.5f, sus = v(12), rel = 0.03f + v(13) * 3.0f;
        GravFrame tf{}; float maxPk = 0.f;

        for (auto& x : vs) {
            if (!x.on) continue;
            x.env.set(atk, dec, sus, rel);
            float fPeak = x.fNote * (1.f + 0.35f * kerrSpin);
            float fStart = std::max(18.f, x.fNote * (1.f - 0.85f * chirpDepth));
            float qnmRatio = 1.48f + 0.62f * kerrSpin;
            for (int i = 0; i < n; i++) {
                float eg = x.env.tick();
                if (x.env.st == Adsr::IDLE) { x.on = false; break; }
                double t = x.tSec; x.tSec += 1.0 / SR;
                float instF = fPeak, ampQuad = 1.f, stage = 3.f, rad = 0.f;
                if (t < tMerger) {
                    stage = 1.f;
                    float rem = (float)((tMerger - t) / tMerger);
                    rad = clampf(rem, 0.f, 1.f);
                    float chirpCurve = 1.f - std::pow(std::max(0.f, rem), 0.375f); // 3/8 Post-Newtonian law
                    instF = fStart + (fPeak - fStart) * chirpCurve;
                    ampQuad = std::pow(clampf(instF / std::max(1.f, fPeak), 0.05f, 1.f), 0.6667f);
                    if (tMerger - t < 0.012) { stage = 2.f; x.mergerFlash = 1.f; x.subEnv = 1.f; }
                } else {
                    float dtR = (float)(t - tMerger);
                    float qnmDecay = std::exp(-dtR / (ringTime * (0.6f + 0.8f * kerrSpin)));
                    instF = fPeak + (x.fNote - fPeak) * (1.f - std::exp(-dtR * 18.f));
                    ampQuad = 0.35f + 0.65f * qnmDecay;
                    x.mergerFlash *= 0.9992f;
                }
                x.fCur = instF;
                x.ph += TWO_PI_F * instF / SR; if (x.ph > TWO_PI_F * 1024.0) x.ph -= TWO_PI_F * 1024.0;
                x.phSub += TWO_PI_F * (x.fNote * 0.5f) / SR; if (x.phSub > TWO_PI_F * 1024.0) x.phSub -= TWO_PI_F * 1024.0;
                x.phBell += TWO_PI_F * (instF * qnmRatio) / SR; if (x.phBell > TWO_PI_F * 1024.0) x.phBell -= TWO_PI_F * 1024.0;

                float hP = std::sin((float)x.ph) * ampQuad;
                float hX = std::cos((float)x.ph) * ampQuad;
                float bell = std::sin((float)x.phBell + 0.65f * bellAmt * hP) * bellAmt * 0.45f * ampQuad;
                x.subEnv *= 0.99965f;
                float sub = std::sin((float)x.phSub) * subAmt * (0.4f + 0.8f * x.subEnv);
                float rawL = hP + bell + sub + hX * 0.35f * spaceAmt;
                float rawR = (hP * (1.f - orbitWidth) + hX * orbitWidth) + bell * 0.92f + sub;
                // 4x oversampled Horizon Drive saturation
                auto sat4 = [&](float s) {
                    float acc = 0.f;
                    for (int k = 0; k < 4; k++) acc += std::tanh(s * drive);
                    return acc * 0.25f;
                };
                float sL = sat4(rawL), sR = sat4(rawR);
                // 2-pole SVF QNM Filter (stabilized)
                x.lpL = clampf(x.lpL + fSvf * x.bpL, -4.f, 4.f); float hpL = sL - x.lpL - qDamp * x.bpL; x.bpL = clampf(x.bpL + fSvf * hpL, -4.f, 4.f);
                x.lpR = clampf(x.lpR + fSvf * x.bpR, -4.f, 4.f); float hpR = sR - x.lpR - qDamp * x.bpR; x.bpR = clampf(x.bpR + fSvf * hpR, -4.f, 4.f);
                float oL = x.lpL * eg * x.vel * outGain;
                float oR = x.lpR * eg * x.vel * outGain;
                // Space / Drone stereo feedback network
                if (spaceAmt > 0.01f) {
                    int r1 = (spWp - 1733) & (DLY_N - 1), r2 = (spWp - 2917) & (DLY_N - 1);
                    float dL = spR[r1] * 0.62f * spaceAmt, dR = spL[r2] * 0.62f * spaceAmt;
                    spL[spWp] = clampf(oL + dL, -1.f, 1.f); spR[spWp] = clampf(oR + dR, -1.f, 1.f);
                    spWp = (spWp + 1) & (DLY_N - 1);
                    oL += dL * 0.55f; oR += dR * 0.55f;
                }
                oL = clampf(oL, -0.98f, 0.98f); oR = clampf(oR, -0.98f, 0.98f);
                l[i] += oL; r[i] += oR;
                float pk = std::max(std::fabs(oL), std::fabs(oR));
                if (pk >= maxPk) {
                    maxPk = pk;
                    tf.phase = (float)std::fmod(x.ph / TWO_PI_F, 1.0); tf.stage = stage;
                    tf.hPlus = clampf(hP, -1.f, 1.f); tf.hCross = clampf(hX, -1.f, 1.f);
                    tf.radius = rad; tf.angle = (float)std::fmod(x.ph, TWO_PI_F);
                    tf.flash = clampf(x.mergerFlash, 0.f, 1.f); tf.level = clampf(pk, 0.f, 1.f);
                }
            }
        }
        scope.push(tf);
    }
};

class GravFX : public Effect {
public:
    static constexpr int BUF_N = 2048;
    float dlL[BUF_N] = {}, dlR[BUF_N] = {};
    int wp = 0, presetIdx = 0;
    double lfoPh = 0.0, trigSec = 99.0, trigPh = 0.0;
    float envFast = 0.f, envSlow = 0.f, trigFlash = 0.f;
    GravScope scope;

    GravFX() { type = 28; loadPreset(0); }
    void loadPreset(int idx) {
        presetIdx = std::max(0, std::min(GRAV_FX_PRESETS - 1, idx));
        gravFillFxPreset(presetIdx, p);
    }
    void setExt(int id, float val) override { if (id == 0) loadPreset((int)std::lround(val)); else Effect::setExt(id, val); }
    float getExt(int id) const override { return id == 0 ? (float)presetIdx : Effect::getExt(id); }
    void reset() override { std::memset(dlL, 0, sizeof(dlL)); std::memset(dlR, 0, sizeof(dlR)); wp = 0; trigSec = 99.0; envFast = envSlow = trigFlash = 0.f; }

    static inline float readHermite(const float* buf, int wp, float delaySm) {
        float pos = (float)wp - delaySm;
        while (pos < 0.f) pos += BUF_N;
        int i1 = ((int)pos) & (BUF_N - 1);
        float t = pos - std::floor(pos);
        float y0 = buf[(i1 - 1) & (BUF_N - 1)], y1 = buf[i1];
        float y2 = buf[(i1 + 1) & (BUF_N - 1)], y3 = buf[(i1 + 2) & (BUF_N - 1)];
        float c0 = y1, c1 = 0.5f * (y2 - y0);
        float c2 = y0 - 2.5f * y1 + 2.f * y2 - 0.5f * y3;
        float c3 = 0.5f * (y3 - y0) + 1.5f * (y1 - y2);
        return ((c3 * t + c2) * t + c1) * t + c0;
    }

    void process(float* l, float* r, int n, const FxCtx&) override {
        float rateHz = expMap(v(0), 0.08f, 14.f), depthSm = 4.f + v(1) * 480.f;
        float pol = v(2), stPh = v(3) * PI_F, trigMode = v(4), sens = v(5), drive = 1.f + v(6) * 5.f, mix = v(7);
        GravFrame tf{}; float maxPk = 0.f;
        for (int i = 0; i < n; i++) {
            float inL = l[i], inR = r[i];
            dlL[wp] = inL; dlR[wp] = inR;
            float mono = 0.5f * (std::fabs(inL) + std::fabs(inR));
            envFast = mono > envFast ? mono : envFast * 0.96f;
            envSlow = envSlow * 0.9992f + mono * 0.0008f;
            float hP = 0.f, hX = 0.f, stage = 1.f, rad = 0.5f;
            if (trigMode >= 0.5f) {
                float thresh = 0.04f + (1.f - sens) * 0.35f;
                if (envFast - envSlow > thresh && trigSec > 0.14) { trigSec = 0.0; trigPh = 0.0; trigFlash = 1.f; }
                double tM = 0.12 + (1.0 - v(0)) * 0.65;
                if (trigSec < tM) {
                    float rem = (float)((tM - trigSec) / tM); rad = rem;
                    float fInst = 2.f + rateHz * 3.5f * (1.f - std::pow(std::max(0.f, rem), 0.375f));
                    trigPh += TWO_PI_F * fInst / SR;
                    float amp = std::pow(clampf(1.f - rem, 0.05f, 1.f), 0.6667f);
                    hP = std::sin((float)trigPh) * amp; hX = std::cos((float)trigPh) * amp;
                } else {
                    float dtR = (float)(trigSec - tM);
                    float dec = std::exp(-dtR * (4.f + (1.f - v(0)) * 12.f));
                    trigPh += TWO_PI_F * (2.f + rateHz * 3.5f) / SR;
                    hP = std::sin((float)trigPh) * dec; hX = std::cos((float)trigPh) * dec;
                    stage = dec > 0.02f ? 3.f : 0.f; rad = 0.f;
                }
                trigSec += 1.0 / SR; trigFlash *= 0.9992f;
            } else {
                lfoPh += TWO_PI_F * rateHz / SR; if (lfoPh > TWO_PI_F * 1024.0) lfoPh -= TWO_PI_F * 1024.0;
                hP = std::sin((float)lfoPh); hX = std::sin((float)lfoPh + stPh + PI_F * 0.5f);
            }
            float strainL = (1.f - pol) * hP + pol * hX;
            float strainR = (1.f - pol) * (-hP) + pol * hX;
            float wL = readHermite(dlL, wp, depthSm + 2.f + strainL * depthSm * 0.92f);
            float wR = readHermite(dlR, wp, depthSm + 2.f + strainR * depthSm * 0.92f);
            if (pol > 0.01f) { float cL = wL + wR * 0.28f * pol, cR = wR + wL * 0.28f * pol; wL = cL; wR = cR; }
            if (v(6) > 0.01f) { wL = std::tanh(wL * drive) / std::tanh(drive); wR = std::tanh(wR * drive) / std::tanh(drive); }
            float oL = clampf(inL + (wL - inL) * mix, -0.98f, 0.98f);
            float oR = clampf(inR + (wR - inR) * mix, -0.98f, 0.98f);
            l[i] = oL; r[i] = oR;
            wp = (wp + 1) & (BUF_N - 1);
            float pk = std::max(std::fabs(oL), std::fabs(oR));
            if (pk >= maxPk) {
                maxPk = pk; tf.phase = (float)std::fmod((trigMode >= 0.5f ? trigPh : lfoPh) / TWO_PI_F, 1.0);
                tf.stage = stage; tf.hPlus = hP; tf.hCross = hX; tf.radius = rad; tf.angle = (float)lfoPh; tf.flash = trigFlash; tf.level = pk;
            }
        }
        meter = clampf(maxPk, 0.f, 1.f);
        scope.push(tf);
    }
};

}  // namespace mdaw

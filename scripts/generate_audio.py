#!/usr/bin/env python3
"""Clean-room procedural 16-bit spy audio synthesizer for Cipher Pursuit.

Generates 2 seamlessly looping D-Dorian music tracks (-6.0 dB peak),
12 SFX WAVs (-0.7 dB peak), and 2 phase-locked engine/boat loops (-4.0 dB peak)
in 22050 Hz, 16-bit signed mono PCM WAV format. Zero external samples.
"""

from __future__ import annotations

import math
import wave
from pathlib import Path

import numpy as np
from scipy import signal

SR = 22050
NYQUIST = SR * 0.5
SEED = 20261215

SFX_TARGET_DB = -0.7
LOOP_TARGET_DB = -4.0
BGM_TARGET_DB = -6.0

ROOT_DIR = Path(__file__).resolve().parent.parent
SFX_DIR = ROOT_DIR / "app" / "src" / "main" / "assets" / "sfx"
MUSIC_DIR = ROOT_DIR / "app" / "src" / "main" / "assets" / "music"


def midi_to_hz(midi: float) -> float:
    return 440.0 * (2.0 ** ((midi - 69.0) / 12.0))


def phase_from_freq(freq: np.ndarray | float, n: int) -> np.ndarray:
    if np.isscalar(freq):
        f = np.full(n, float(freq), dtype=np.float64)
    else:
        f = np.asarray(freq, dtype=np.float64)
    return 2.0 * np.pi * np.cumsum(f) / SR


def bandlimited_saw(phase: np.ndarray, max_freq_hz: float, max_harmonics: int = 16) -> np.ndarray:
    n_harm = min(max_harmonics, max(1, int((NYQUIST * 0.88) / max(max_freq_hz, 20.0))))
    out = np.zeros_like(phase, dtype=np.float64)
    for k in range(1, n_harm + 1):
        out += ((-1.0) ** (k + 1)) * np.sin(k * phase) / k
    return out * (2.0 / np.pi)


def bandlimited_pulse(
    phase: np.ndarray,
    max_freq_hz: float,
    duty: float = 0.5,
    max_harmonics: int = 14,
) -> np.ndarray:
    n_harm = min(max_harmonics, max(1, int((NYQUIST * 0.88) / max(max_freq_hz, 20.0))))
    out = np.zeros_like(phase, dtype=np.float64)
    for k in range(1, n_harm + 1):
        amp = (2.0 / (k * np.pi)) * math.sin(k * np.pi * duty)
        if abs(amp) > 1e-6:
            out += amp * np.cos(k * phase)
    return out


def bandlimited_tri(phase: np.ndarray, max_freq_hz: float, max_harmonics: int = 9) -> np.ndarray:
    n_harm = min(max_harmonics, max(1, int((NYQUIST * 0.88) / max(max_freq_hz, 20.0))))
    out = np.zeros_like(phase, dtype=np.float64)
    for k in range(1, n_harm + 1, 2):
        sign = 1.0 if ((k - 1) // 2) % 2 == 0 else -1.0
        out += sign * np.sin(k * phase) / (k * k)
    return out * (8.0 / (np.pi * np.pi))


def butter_filter(x: np.ndarray, cutoff_hz: float | tuple[float, float], btype: str, order: int = 4) -> np.ndarray:
    if isinstance(cutoff_hz, tuple):
        wn = [max(20.0, min(c, NYQUIST * 0.95)) / NYQUIST for c in cutoff_hz]
    else:
        wn = max(20.0, min(cutoff_hz, NYQUIST * 0.95)) / NYQUIST
    sos = signal.butter(order, wn, btype=btype, output="sos")
    return signal.sosfilt(sos, x)


def soft_clip(x: np.ndarray, drive: float = 1.6) -> np.ndarray:
    if drive <= 0.0:
        return x
    return np.tanh(x * drive) / math.tanh(drive)


def edge_fade(x: np.ndarray, fade_in_ms: float = 2.0, fade_out_ms: float = 8.0) -> np.ndarray:
    out = x.copy()
    n = len(out)
    n_in = min(n // 2, max(1, int(round(SR * fade_in_ms / 1000.0))))
    n_out = min(n // 2, max(1, int(round(SR * fade_out_ms / 1000.0))))
    if n_in > 1:
        out[:n_in] *= 0.5 * (1.0 - np.cos(np.pi * np.linspace(0.0, 1.0, n_in)))
    if n_out > 1:
        out[-n_out:] *= 0.5 * (1.0 + np.cos(np.pi * np.linspace(0.0, 1.0, n_out)))
    out[0] = 0.0
    out[-1] = 0.0
    return out


def normalize_peak_db(x: np.ndarray, target_db: float, remove_dc: bool = True) -> np.ndarray:
    y = x.astype(np.float64, copy=True)
    if remove_dc:
        y -= np.mean(y)
    peak = float(np.max(np.abs(y)))
    if peak < 1e-12:
        return np.zeros_like(y)
    target_linear = 10.0 ** (target_db / 20.0)
    return y * (target_linear / peak)


def finalize_sfx(x: np.ndarray, drive: float = 1.9, fade_in_ms: float = 1.5, fade_out_ms: float = 10.0) -> np.ndarray:
    y = x.astype(np.float64, copy=True)
    y -= np.mean(y)
    y = soft_clip(y, drive=drive)
    y -= np.mean(y)
    y = edge_fade(y, fade_in_ms=fade_in_ms, fade_out_ms=fade_out_ms)
    return normalize_peak_db(y, SFX_TARGET_DB, remove_dc=False)


def write_wav_mono16(path: Path, samples: np.ndarray) -> int:
    path.parent.mkdir(parents=True, exist_ok=True)
    pcm = np.round(np.clip(samples, -1.0, 1.0) * 32767.0).astype("<i2")
    with wave.open(str(path), "wb") as wf:
        wf.setnchannels(1)
        wf.setsampwidth(2)
        wf.setframerate(SR)
        wf.writeframes(pcm.tobytes())
    return path.stat().st_size


def add_at(buf: np.ndarray, src: np.ndarray, start_idx: int, gain: float = 1.0) -> None:
    if start_idx >= len(buf):
        return
    end_idx = min(len(buf), start_idx + len(src))
    if end_idx <= start_idx:
        return
    buf[start_idx:end_idx] += src[: end_idx - start_idx] * gain


# ---------------------------------------------------------------------------
# 12 Spy Pursuit SFX (-0.7 dB peak)
# ---------------------------------------------------------------------------


def synth_cannon(rng: np.random.Generator) -> np.ndarray:
    dur = 0.078
    n = int(round(dur * SR))
    t = np.arange(n, dtype=np.float64) / SR
    f = 180.0 + 420.0 * np.exp(-t / 0.014)
    p = phase_from_freq(f, n)
    punch = 0.65 * bandlimited_pulse(p, 600.0, duty=0.35, max_harmonics=8) + 0.35 * np.sin(p)
    punch *= np.exp(-t / 0.024)
    snap = butter_filter(rng.standard_normal(n), (1200.0, 5600.0), "bandpass", order=2) * np.exp(-t / 0.012)
    return finalize_sfx(0.85 * punch + 0.55 * snap, drive=2.1, fade_in_ms=1.0, fade_out_ms=8.0)


def synth_missile(rng: np.random.Generator) -> np.ndarray:
    dur = 0.260
    n = int(round(dur * SR))
    t = np.arange(n, dtype=np.float64) / SR
    noise = rng.standard_normal(n)
    whoosh = butter_filter(noise, (650.0, 3800.0), "bandpass", order=3)
    whoosh *= (1.0 - np.exp(-t / 0.018)) * np.exp(-t / 0.14)
    f_ig = 220.0 + 480.0 * (1.0 - np.exp(-t / 0.07))
    ignite = bandlimited_saw(phase_from_freq(f_ig, n), 700.0, max_harmonics=8)
    ignite = butter_filter(ignite, 2200.0, "lowpass", order=3) * np.exp(-t / 0.10)
    return finalize_sfx(0.9 * whoosh + 0.45 * ignite, drive=2.0, fade_in_ms=2.0, fade_out_ms=25.0)


def synth_oil(rng: np.random.Generator) -> np.ndarray:
    dur = 0.190
    n = int(round(dur * SR))
    t = np.arange(n, dtype=np.float64) / SR
    f = 420.0 * np.exp(-t / 0.09) + 110.0
    p = phase_from_freq(f, n)
    glug = np.sin(p + 1.8 * np.sin(2.0 * np.pi * 24.0 * t)) * np.exp(-t / 0.095)
    spray = butter_filter(rng.standard_normal(n), (900.0, 3200.0), "bandpass", order=2) * np.exp(-t / 0.055)
    return finalize_sfx(0.75 * glug + 0.45 * spray, drive=1.8, fade_in_ms=2.0, fade_out_ms=18.0)


def synth_smoke(rng: np.random.Generator) -> np.ndarray:
    dur = 0.280
    n = int(round(dur * SR))
    t = np.arange(n, dtype=np.float64) / SR
    hiss = butter_filter(rng.standard_normal(n), (1800.0, 7400.0), "bandpass", order=3)
    env = (1.0 - np.exp(-t / 0.012)) * np.exp(-t / 0.125)
    return finalize_sfx(hiss * env, drive=1.7, fade_in_ms=2.0, fade_out_ms=32.0)


def synth_emp(rng: np.random.Generator) -> np.ndarray:
    dur = 0.320
    n = int(round(dur * SR))
    t = np.arange(n, dtype=np.float64) / SR
    f = 1320.0 * np.exp(-t / 0.085) + 95.0
    p = phase_from_freq(f, n)
    zap = 0.6 * bandlimited_saw(p, 1400.0, max_harmonics=10) + 0.45 * np.sin(p * 1.5)
    zap *= (1.0 - np.exp(-t / 0.004)) * np.exp(-t / 0.13)
    sparkle = butter_filter(rng.standard_normal(n), (2600.0, 7800.0), "bandpass", order=2) * np.exp(-t / 0.04)
    return finalize_sfx(0.9 * zap + 0.35 * sparkle, drive=2.2, fade_in_ms=1.5, fade_out_ms=26.0)


def synth_nitro(rng: np.random.Generator) -> np.ndarray:
    dur = 0.340
    n = int(round(dur * SR))
    t = np.arange(n, dtype=np.float64) / SR
    f = 130.0 + 540.0 * (1.0 - np.exp(-t / 0.14))
    p = phase_from_freq(f, n)
    turbine = 0.55 * bandlimited_saw(p, 670.0, max_harmonics=10) + 0.45 * bandlimited_pulse(p * 2.0, 1340.0, duty=0.4)
    turbine = butter_filter(turbine, 3600.0, "lowpass", order=3) * (1.0 - np.exp(-t / 0.02)) * np.exp(-t / 0.19)
    jet = butter_filter(rng.standard_normal(n), (800.0, 5200.0), "bandpass", order=2) * np.exp(-t / 0.16)
    return finalize_sfx(0.8 * turbine + 0.45 * jet, drive=2.0, fade_in_ms=2.0, fade_out_ms=30.0)


def synth_hit(rng: np.random.Generator) -> np.ndarray:
    dur = 0.115
    n = int(round(dur * SR))
    t = np.arange(n, dtype=np.float64) / SR
    f = 90.0 + 180.0 * np.exp(-t / 0.015)
    thud = np.sin(phase_from_freq(f, n)) * np.exp(-t / 0.045)
    crunch = butter_filter(rng.standard_normal(n), (700.0, 4200.0), "bandpass", order=3) * np.exp(-t / 0.028)
    return finalize_sfx(0.85 * thud + 0.65 * crunch, drive=2.2, fade_in_ms=1.2, fade_out_ms=12.0)


def synth_explosion(rng: np.random.Generator) -> np.ndarray:
    dur = 0.340
    n = int(round(dur * SR))
    t = np.arange(n, dtype=np.float64) / SR
    sub_f = 36.0 + 120.0 * np.exp(-t / 0.04)
    sub = np.sin(phase_from_freq(sub_f, n)) * np.exp(-t / 0.13)
    roar = butter_filter(rng.standard_normal(n), (140.0, 2400.0), "bandpass", order=3) * np.exp(-t / 0.11)
    crackle = butter_filter(rng.standard_normal(n), (2600.0, 7200.0), "bandpass", order=2) * np.exp(-t / 0.035)
    return finalize_sfx(0.95 * sub + 0.85 * roar + 0.4 * crackle, drive=2.4, fade_in_ms=1.5, fade_out_ms=36.0)


def synth_civilian_alert(rng: np.random.Generator) -> np.ndarray:
    del rng
    dur = 0.260
    n = int(round(dur * SR))
    buf = np.zeros(n, dtype=np.float64)
    for start_s, f_tone in ((0.0, 620.0), (0.125, 465.0)):
        idx = int(round(start_s * SR))
        m = min(n - idx, int(round(0.105 * SR)))
        t = np.arange(m, dtype=np.float64) / SR
        p = phase_from_freq(f_tone, m)
        klaxon = 0.65 * bandlimited_pulse(p, f_tone, duty=0.35, max_harmonics=8) + 0.35 * bandlimited_saw(p, f_tone, max_harmonics=6)
        klaxon *= (1.0 - np.exp(-t / 0.004)) * np.exp(-t / 0.055)
        add_at(buf, klaxon, idx, gain=0.9)
    return finalize_sfx(buf, drive=2.0, fade_in_ms=1.5, fade_out_ms=14.0)


def synth_rig_dock(rng: np.random.Generator) -> np.ndarray:
    del rng
    dur = 0.480
    n = int(round(dur * SR))
    buf = np.zeros(n, dtype=np.float64)
    # D Dorian 4-note spy chime: D5 - F5 - A5 - D6
    notes = [(0.0, 74, 0.11, 0.7), (0.085, 77, 0.11, 0.75), (0.170, 81, 0.12, 0.82), (0.260, 86, 0.22, 0.92)]
    for onset, midi, ndur, amp in notes:
        idx = int(round(onset * SR))
        m = min(n - idx, int(round(ndur * SR)))
        t = np.arange(m, dtype=np.float64) / SR
        f = midi_to_hz(midi)
        p = phase_from_freq(f, m)
        osc = 0.55 * bandlimited_tri(p, f, max_harmonics=7) + 0.40 * bandlimited_pulse(p, f, duty=0.38, max_harmonics=8)
        env = (1.0 - np.exp(-t / 0.003)) * np.exp(-t / (ndur * 0.7))
        add_at(buf, osc * env, idx, gain=amp)
    return finalize_sfx(buf, drive=1.8, fade_in_ms=2.0, fade_out_ms=28.0)


def synth_tire_screech(rng: np.random.Generator) -> np.ndarray:
    dur = 0.210
    n = int(round(dur * SR))
    t = np.arange(n, dtype=np.float64) / SR
    f = 1480.0 + 180.0 * np.sin(2.0 * np.pi * 19.0 * t)
    squeal = np.sin(phase_from_freq(f, n)) * 0.55 + np.sin(phase_from_freq(f * 1.49, n)) * 0.35
    grit = butter_filter(rng.standard_normal(n), (1600.0, 4800.0), "bandpass", order=2) * 0.35
    env = (1.0 - np.exp(-t / 0.015)) * np.exp(-t / 0.10)
    return finalize_sfx((squeal + grit) * env, drive=1.9, fade_in_ms=2.0, fade_out_ms=22.0)


def synth_ui_tap(rng: np.random.Generator) -> np.ndarray:
    del rng
    dur = 0.048
    n = int(round(dur * SR))
    t = np.arange(n, dtype=np.float64) / SR
    f = 1040.0 + (1560.0 - 1040.0) * (1.0 - np.exp(-t / 0.009))
    p = phase_from_freq(f, n)
    blip = 0.78 * np.sin(p) * np.exp(-t / 0.014) + 0.25 * np.sin(2.0 * p) * np.exp(-t / 0.008)
    return finalize_sfx(blip, drive=1.5, fade_in_ms=1.5, fade_out_ms=8.0)


# ---------------------------------------------------------------------------
# 2 Seamless Vehicle Loops (-4.0 dB peak)
# ---------------------------------------------------------------------------


def synth_engine_loop() -> np.ndarray:
    # Exact integer cycles at 55 Hz inside ~0.400s -> 8820 samples (55 * 0.4 = 22.0 exact cycles!)
    dur = 0.400
    n = int(round(dur * SR))
    t = np.arange(n, dtype=np.float64) / SR
    f0 = 55.0
    sig = (
        0.55 * np.sin(2.0 * np.pi * f0 * t)
        + 0.40 * np.sin(2.0 * np.pi * (f0 * 2.0) * t)
        + 0.25 * np.sin(2.0 * np.pi * (f0 * 3.0) * t)
        + 0.14 * np.sin(2.0 * np.pi * (f0 * 4.0) * t)
    )
    sig = butter_filter(np.tile(sig, 2), 620.0, "lowpass", order=3)[n:]
    return normalize_peak_db(sig, LOOP_TARGET_DB, remove_dc=True)


def synth_boat_loop(rng: np.random.Generator) -> np.ndarray:
    dur = 0.400
    n = int(round(dur * SR))
    t = np.arange(n, dtype=np.float64) / SR
    f0 = 75.0 # 75 * 0.4 = 30.0 exact cycles
    hum = 0.50 * np.sin(2.0 * np.pi * f0 * t) + 0.32 * np.sin(2.0 * np.pi * (f0 * 2.0) * t)
    # Seamless pink-ish wake splash via circularly blended noise
    raw_n = butter_filter(rng.standard_normal(n * 2), (420.0, 2400.0), "bandpass", order=2)
    a = raw_n[:n]
    b = raw_n[n:]
    w = np.linspace(0.0, 1.0, n)
    wake = a * (1.0 - w) + b * w
    mix = 0.72 * hum + 0.35 * wake
    return normalize_peak_db(mix, LOOP_TARGET_DB, remove_dc=True)


# ---------------------------------------------------------------------------
# 2 Original 16-bit D-Dorian Spy Music Loops (-6.0 dB peak)
# ---------------------------------------------------------------------------


def synth_d_dorian_bgm(rng: np.random.Generator, bpm: float, boss_mode: bool) -> np.ndarray:
    beats_per_cycle = 32
    cycle_samples = int(round(beats_per_cycle * 60.0 / bpm * SR))
    xfade = 64
    total_samples = 2 * cycle_samples + xfade
    sec_per_beat = 60.0 / bpm
    sec_per_step = sec_per_beat / 4.0
    steps_per_cycle = beats_per_cycle * 4

    # Original D-Dorian spy progression (Dm7 - G7 - Bbmaj7 - C | Dm7 - Am7 - Gm7 - A7)
    # Zero Peter Gunn bass pattern.
    chords = [
        (38, (50, 53, 57, 60), (62, 65, 69, 72)),  # Dm7
        (43, (55, 59, 62, 65), (67, 71, 74, 77)),  # G7
        (46, (58, 62, 65, 69), (70, 74, 77, 81)),  # Bbmaj7
        (48, (60, 64, 67), (72, 76, 79, 84)),      # C
        (38, (50, 53, 57, 60), (62, 65, 69, 72)),  # Dm7
        (45, (57, 60, 64, 67), (69, 72, 76, 79)),  # Am7
        (43, (55, 58, 62, 65), (67, 70, 74, 77)),  # Gm7
        (45, (57, 61, 64, 67), (69, 73, 76, 81)),  # A7
    ]

    if boss_mode:
        lead_phrase = [
            (0, 74, 2), (2, 77, 2), (4, 81, 2), (6, 77, 2), (8, 74, 2), (10, 81, 2), (12, 79, 4),
            (16, 77, 2), (18, 80, 2), (20, 83, 2), (22, 80, 2), (24, 77, 4), (28, 74, 4),
            (32, 70, 2), (34, 74, 2), (36, 77, 2), (38, 81, 2), (40, 82, 4), (44, 81, 4),
            (48, 79, 2), (50, 76, 2), (52, 72, 4), (56, 76, 4), (60, 79, 4),
            (64, 86, 2), (66, 84, 2), (68, 81, 2), (70, 77, 2), (72, 74, 4), (76, 81, 4),
            (80, 84, 2), (82, 81, 2), (84, 79, 4), (88, 76, 4), (92, 79, 4),
            (96, 77, 2), (98, 74, 2), (100, 70, 4), (104, 74, 4), (108, 77, 4),
            (112, 81, 4), (116, 79, 4), (120, 76, 4), (124, 73, 4),
        ]
    else:
        lead_phrase = [
            (0, 74, 4), (4, 77, 2), (6, 79, 2), (8, 81, 6), (14, 79, 2),
            (16, 77, 3), (19, 74, 3), (22, 71, 2), (24, 74, 8),
            (32, 74, 3), (35, 77, 3), (38, 82, 2), (40, 81, 4), (44, 77, 4),
            (48, 76, 6), (54, 72, 2), (56, 74, 4), (60, 79, 4),
            (64, 81, 4), (68, 84, 2), (70, 81, 2), (72, 79, 4), (76, 77, 4),
            (80, 76, 3), (83, 79, 3), (86, 76, 2), (88, 72, 8),
            (96, 74, 3), (99, 77, 3), (102, 79, 2), (104, 81, 4), (108, 79, 4),
            (112, 76, 6), (118, 74, 2), (120, 73, 4), (124, 76, 4),
        ]

    bass_bus = np.zeros(total_samples, dtype=np.float64)
    arp_bus = np.zeros(total_samples, dtype=np.float64)
    lead_bus = np.zeros(total_samples, dtype=np.float64)
    drum_bus = np.zeros(total_samples, dtype=np.float64)

    kick_n = int(round(0.15 * SR))
    tk = np.arange(kick_n, dtype=np.float64) / SR
    kick_os = np.sin(phase_from_freq(46.0 + 112.0 * np.exp(-tk / 0.017), kick_n)) * np.exp(-tk / 0.055)
    kick_shot = edge_fade(kick_os, fade_in_ms=0.8, fade_out_ms=10.0)

    snare_n = int(round(0.14 * SR))
    ts = np.arange(snare_n, dtype=np.float64) / SR
    snare_body = np.sin(phase_from_freq(165.0 + 60.0 * np.exp(-ts / 0.014), snare_n)) * np.exp(-ts / 0.032)
    snare_noise = butter_filter(rng.standard_normal(snare_n), (1200.0, 6400.0), "bandpass", order=2) * np.exp(-ts / 0.044)
    snare_shot = edge_fade(0.45 * snare_body + 0.60 * snare_noise, fade_in_ms=0.8, fade_out_ms=12.0)

    hat_n = int(round(0.05 * SR))
    th = np.arange(hat_n, dtype=np.float64) / SR
    hat_shot = edge_fade(
        butter_filter(rng.standard_normal(hat_n), (5400.0, 9600.0), "bandpass", order=3) * np.exp(-th / 0.014),
        fade_in_ms=0.5,
        fade_out_ms=6.0,
    )

    for cyc in range(3):
        cyc_offset = cyc * cycle_samples
        if cyc_offset >= total_samples:
            break

        for step in range(steps_per_cycle):
            pos = cyc_offset + int(round(step * sec_per_step * SR))
            if pos >= total_samples:
                break
            bar_idx = step // 16
            step_in_bar = step % 16
            bass_root, _, arp_notes = chords[bar_idx]

            # Syncopated spy slap-bass ostinato
            if step_in_bar in (0, 2, 3, 6, 8, 10, 12, 14):
                bm = bass_root + (12 if step_in_bar in (3, 10, 14) else 0)
                fb = midi_to_hz(bm)
                blen = int(round(sec_per_step * 1.45 * SR))
                tb = np.arange(blen, dtype=np.float64) / SR
                pb = phase_from_freq(fb, blen)
                b_raw = 0.55 * bandlimited_saw(pb, fb, max_harmonics=10) + 0.40 * np.sin(pb)
                b_env = (1.0 - np.exp(-tb / 0.003)) * np.exp(-tb / 0.11)
                add_at(bass_bus, b_raw * b_env, pos, gain=0.46)

            # Driving 16th-note pulse arp
            arp_m = arp_notes[step_in_bar % len(arp_notes)]
            fa = midi_to_hz(arp_m)
            alen = int(round(sec_per_step * 1.1 * SR))
            ta = np.arange(alen, dtype=np.float64) / SR
            pa = phase_from_freq(fa, alen)
            a_raw = bandlimited_tri(pa, fa, max_harmonics=6) * (1.0 - np.exp(-ta / 0.002)) * np.exp(-ta / 0.07)
            add_at(arp_bus, a_raw, pos, gain=0.18 if not boss_mode else 0.23)

            # Drums
            if step_in_bar % 4 == 0:
                add_at(drum_bus, kick_shot, pos, gain=0.58)
            if step_in_bar in (4, 12):
                add_at(drum_bus, snare_shot, pos, gain=0.48)
            if step_in_bar % 2 == 1:
                add_at(drum_bus, hat_shot, pos, gain=0.22)

        for step_idx, midi_n, len16 in lead_phrase:
            pos = cyc_offset + int(round(step_idx * sec_per_step * SR))
            if pos >= total_samples:
                break
            ndur = len16 * sec_per_step * 0.92
            m = int(round(ndur * SR))
            t = np.arange(m, dtype=np.float64) / SR
            fl = midi_to_hz(midi_n)
            pl = phase_from_freq(fl, m)
            lead_wave = (
                0.52 * bandlimited_pulse(pl, fl, duty=0.32, max_harmonics=10)
                + 0.36 * bandlimited_saw(phase_from_freq(fl * 1.004, m), fl, max_harmonics=8)
            )
            env = (1.0 - np.exp(-t / 0.005)) * np.exp(-t / max(0.08, ndur * 0.72))
            add_at(lead_bus, lead_wave * env, pos, gain=0.38)

    bass_bus = butter_filter(bass_bus, 880.0, "lowpass", order=3)
    lead_bus = butter_filter(lead_bus, 4400.0, "lowpass", order=3)
    mix = bass_bus + arp_bus + lead_bus + drum_bus

    # Take cycle 2 (index cycle_samples..2*cycle_samples) for steady-state loop + micro-crossfade wrap
    loop = mix[cycle_samples : 2 * cycle_samples].copy()
    tail = mix[2 * cycle_samples : 2 * cycle_samples + xfade]
    if len(tail) == xfade:
        alpha = np.linspace(0.0, 1.0, xfade)
        loop[:xfade] = loop[:xfade] * alpha + tail * (1.0 - alpha)

    loop = soft_clip(loop - np.mean(loop), drive=1.5)
    return normalize_peak_db(loop, BGM_TARGET_DB, remove_dc=True)


def main() -> None:
    rng = np.random.default_rng(SEED)
    sfx_builders = {
        "sfx_cannon.wav": synth_cannon,
        "sfx_missile.wav": synth_missile,
        "sfx_oil.wav": synth_oil,
        "sfx_smoke.wav": synth_smoke,
        "sfx_emp.wav": synth_emp,
        "sfx_nitro.wav": synth_nitro,
        "sfx_hit.wav": synth_hit,
        "sfx_explosion.wav": synth_explosion,
        "sfx_civilian_alert.wav": synth_civilian_alert,
        "sfx_rig_dock.wav": synth_rig_dock,
        "sfx_tire_screech.wav": synth_tire_screech,
        "sfx_ui_tap.wav": synth_ui_tap,
    }
    for fname, fn in sfx_builders.items():
        sz = write_wav_mono16(SFX_DIR / fname, fn(rng))
        print(f"Wrote sfx/{fname} ({sz} bytes)")

    sz_eng = write_wav_mono16(SFX_DIR / "sfx_engine_loop.wav", synth_engine_loop())
    print(f"Wrote sfx/sfx_engine_loop.wav ({sz_eng} bytes)")
    sz_boat = write_wav_mono16(SFX_DIR / "sfx_boat_loop.wav", synth_boat_loop(rng))
    print(f"Wrote sfx/sfx_boat_loop.wav ({sz_boat} bytes)")

    sz_theme = write_wav_mono16(MUSIC_DIR / "pursuit_theme.wav", synth_d_dorian_bgm(rng, bpm=142.0, boss_mode=False))
    print(f"Wrote music/pursuit_theme.wav ({sz_theme} bytes)")
    sz_boss = write_wav_mono16(MUSIC_DIR / "boss_alert.wav", synth_d_dorian_bgm(rng, bpm=156.0, boss_mode=True))
    print(f"Wrote music/boss_alert.wav ({sz_boss} bytes)")


if __name__ == "__main__":
    main()

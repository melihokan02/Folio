import { useEffect, useRef } from "react";

export type SoundId = "rain" | "cafe" | "forest" | "noise";

/** Procedurally generated ambient beds — no audio assets needed. */
function makeBuffer(ctx: AudioContext, type: SoundId) {
  const len = ctx.sampleRate * 3;
  const buf = ctx.createBuffer(1, len, ctx.sampleRate);
  const d = buf.getChannelData(0);
  let b0 = 0,
    b1 = 0,
    b2 = 0,
    b3 = 0,
    b4 = 0,
    b5 = 0,
    b6 = 0,
    last = 0;
  for (let i = 0; i < len; i++) {
    const w = Math.random() * 2 - 1;
    if (type === "noise") d[i] = w * 0.4;
    else if (type === "cafe") {
      last = (last + 0.02 * w) / 1.02;
      d[i] = last * 3.5;
    } else {
      // pink noise (Paul Kellet)
      b0 = 0.99886 * b0 + w * 0.0555179;
      b1 = 0.99332 * b1 + w * 0.0750759;
      b2 = 0.969 * b2 + w * 0.153852;
      b3 = 0.8665 * b3 + w * 0.3104856;
      b4 = 0.55 * b4 + w * 0.5329522;
      b5 = -0.7616 * b5 - w * 0.016898;
      d[i] = (b0 + b1 + b2 + b3 + b4 + b5 + b6 + w * 0.5362) * 0.11;
      b6 = w * 0.115926;
    }
  }
  return buf;
}

export function useAmbient(playing: boolean, type: SoundId, volume: number) {
  const ctxRef = useRef<AudioContext | null>(null);
  const gainRef = useRef<GainNode | null>(null);
  const volRef = useRef(volume);
  volRef.current = volume;

  useEffect(() => {
    if (!playing) return;
    const ctx = ctxRef.current ?? new AudioContext();
    ctxRef.current = ctx;
    void ctx.resume();
    const src = ctx.createBufferSource();
    src.buffer = makeBuffer(ctx, type);
    src.loop = true;
    const filter = ctx.createBiquadFilter();
    if (type === "rain") {
      filter.type = "highpass";
      filter.frequency.value = 450;
    } else if (type === "cafe") {
      filter.type = "lowpass";
      filter.frequency.value = 900;
    } else if (type === "forest") {
      filter.type = "bandpass";
      filter.frequency.value = 2200;
      filter.Q.value = 0.5;
    } else filter.type = "allpass";
    const gain = ctx.createGain();
    gain.gain.value = 0;
    gainRef.current = gain;
    src.connect(filter).connect(gain).connect(ctx.destination);
    src.start();
    gain.gain.setTargetAtTime(volRef.current, ctx.currentTime, 0.4);
    return () => {
      gain.gain.setTargetAtTime(0, ctx.currentTime, 0.08);
      setTimeout(() => {
        try {
          src.stop();
          src.disconnect();
        } catch {
          /* context already closed */
        }
      }, 300);
    };
  }, [playing, type]);

  useEffect(() => {
    const g = gainRef.current;
    const ctx = ctxRef.current;
    if (g && ctx) g.gain.setTargetAtTime(volume, ctx.currentTime, 0.1);
  }, [volume]);

  useEffect(() => () => void ctxRef.current?.close(), []);
}

/** Short two-note chime when a session ends. */
export function chime() {
  try {
    const ctx = new AudioContext();
    [660, 880].forEach((f, i) => {
      const o = ctx.createOscillator();
      const g = ctx.createGain();
      o.frequency.value = f;
      o.type = "sine";
      const t = ctx.currentTime + i * 0.18;
      g.gain.setValueAtTime(0, t);
      g.gain.linearRampToValueAtTime(0.18, t + 0.02);
      g.gain.exponentialRampToValueAtTime(0.0001, t + 0.9);
      o.connect(g).connect(ctx.destination);
      o.start(t);
      o.stop(t + 1);
    });
    setTimeout(() => void ctx.close(), 1500);
  } catch {
    /* audio unavailable */
  }
}

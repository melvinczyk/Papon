// The smoke scene 5's memories stand in (client/TaleFx.Bank), painted with the codixel skill: textures/entity/tale_smoke.png, 512 x 192 for 32 blocks by 12 (a texel is a sixteenth of a
// block, like the figures'), closing on itself left to right. All grey: rolled heads, big ones with smaller ones budding off them, lit from the top left off their own shape; thick
// and dark at the foot, torn and see-through at the top.
//   node tools/tale_props/paint.js [--out file.png]
const path = require("path"), os = require("os");
const P = require(path.join(os.homedir(), ".claude/skills/codixel/core/pixel.js"));
const W = 512, H = 192, S = 2;
const COLS = ["#2a2a30", "#393940", "#4b4b52", "#5f5e65", "#76747a", "#8f8c91", "#aaa6a9", "#c5c1c1", "#dedad6"].map((s) => [1, 3, 5].map((i) => parseInt(s.slice(i, i + 2), 16)));

function smoke() {
  const r = P.rng(41), balls = [], warp = [P.tile((x, y) => P.fbm(x * 0.028, y * 0.034, 3, 5), W, 80), P.tile((x, y) => P.fbm(x * 0.028, y * 0.034, 3, 9), W, 80)];
  const rag = P.tile((x, y) => P.fbm(x * 0.045, y * 0.05, 4, 17), W, 80), wide = P.tile((x, y) => P.fbm(x * 0.012, y * 0.02, 2, 23), W, 80);
  const curl = [P.tile((x, y) => P.fbm(x * 0.09, y * 0.10, 3, 31), W, 60), P.tile((x, y) => P.fbm(x * 0.09, y * 0.10, 3, 37), W, 60)], vein = P.tile((x, y) => P.fbm(x * 0.05, y * 0.085, 4, 43), W, 60);
  // the big heads, low ones nearer; each with its own smaller ones round the top of it
  for (let i = 0; i < 46; i++) {
    const up = Math.pow(r(), 1.25), R = 34 - 15 * up + r() * 10, x = ((i * 0.618) % 1) * W + r() * 14, y = H + 8 - up * H * 0.94, z = -up * 46 + r() * 16;
    balls.push([x, y, R, z]);
    for (let k = 0, n = 5 + r() * 4; k < n; k++) {
      const a = -0.35 - r() * 2.45, q = R * (0.34 + 0.26 * r()), d = R * (0.72 + 0.2 * r());
      balls.push([x + Math.cos(a) * d, y + Math.sin(a) * d, q, z + R * 0.45 + r() * 5]);
    }
  }
  for (let i = 0; i < 60; i++) balls.push([i * 0.382 % 1 * W, H + 2 - (i % 4) * 17 - r() * 10, 24 + r() * 10, -14 + r() * 26]);          // no holes at the foot of it
  // and buds on the buds
  for (let i = 0, n = balls.length; i < n; i++) if (balls[i][2] < 24) for (let k = 0; k < 4; k++) {
    const [x, y, R, z] = balls[i], a = -0.2 - r() * 2.75, q = R * (0.36 + 0.24 * r()), d = R * (0.66 + 0.24 * r());
    balls.push([x + Math.cos(a) * d, y + Math.sin(a) * d, q, z + R * 0.5 + r() * 3]);
  }
  const w = W * S, h = H * S, z = new Float32Array(w * h).fill(-999);
  for (let j = 0; j < h; j++) for (let i = 0; i < w; i++) {
    const x0 = i / S, y0 = j / S, x = x0 + (warp[0](x0, y0) - 0.5) * 26 + (curl[0](x0, y0) - 0.5) * 13, y = y0 + (warp[1](x0, y0) - 0.5) * 22 + (curl[1](x0, y0) - 0.5) * 13;
    let best = -999;
    for (const [bx, by, R, bz] of balls) {
      let dx = x - bx; dx -= Math.round(dx / W) * W;
      const dy = y - by, d2 = dx * dx + dy * dy;
      if (d2 < R * R) { const v = bz + Math.sqrt(R * R - d2); if (v > best) best = v; }
    }
    z[j * w + i] = best;
  }
  // the shape of it at two sizes: the great heads, soft, and what is on them
  const soft = (src, n) => { let a = src; for (const [dx, dy] of [[1, 0], [0, 1], [1, 0], [0, 1]]) { const b = new Float32Array(w * h); for (let j = 0; j < h; j++) for (let i = 0; i < w; i++) { let s = 0, c = 0; for (let k = -n; k <= n; k++) { const y = Math.max(0, Math.min(h - 1, j + dy * k)), v = a[y * w + (((i + dx * k) % w) + w) % w]; if (v > -900) { s += v; c++; } } b[j * w + i] = c && src[j * w + i] > -900 ? s / c : -999; } a = b; } return a; };
  const great = soft(z, 11), near = soft(z, 2), slope = (f, i, j, d) => { const g = (x, y) => f[Math.max(0, Math.min(h - 1, y)) * w + ((x % w) + w) % w], q = (a, b) => a < -900 || b < -900 ? 0 : (b - a) / d; return [q(g(i - d, j), g(i + d, j)), q(g(i, j - d), g(i, j + d))]; };
  const at = (i, j) => z[Math.max(0, Math.min(h - 1, j)) * w + ((i % w) + w) % w];
  const big = new P.Buf(w, h), L = [-0.52, -0.66, 0.54];
  const tone = new Float32Array(W * H), cover = new Float32Array(W * H);
  for (let j = 0; j < h; j++) for (let i = 0; i < w; i++) {
    const c = at(i, j);
    if (c < -900) continue;
    const X = i / S, Y = j / S, light = ([gx, gy], m) => { const x = P.clamp(-gx, -m, m), y = P.clamp(-gy, -m, m); return (x * L[0] + y * L[1] + L[2]) / Math.hypot(x, y, 1) - 0.40; };
    let v = 0.40 + 0.44 * light(slope(great, i, j, 5), 2) + 0.24 * light(slope(near, i, j, 2), 1.2) + 0.30 * (vein(X + 40 * (warp[0](X, Y) - 0.5), Y) - 0.5);
    // where one lies behind another it is in its shade; the foot of all of it is dark; the light is up there
    let sh = 0;
    for (let k = 1; k <= 5; k++) sh = Math.max(sh, Math.min(1, (at(i - k * 3 * S / 2 | 0, j - k * 3 * S / 2 | 0) - c - k * 1.6) / 16));
    v -= 0.10 * Math.max(0, sh);
    v += 0.40 * (1 - j / h) - 0.13;
    const q = (j / S | 0) * W + (i / S | 0);
    tone[q] += v; cover[q]++;
  }
  const b = new P.Buf(W, H);
  for (let y = 0; y < H; y++) for (let x = 0; x < W; x++) {
    const q = y * W + x;
    if (cover[q] < S * S / 2) continue;
    const up = 1 - y / H, thin = up * 1.25 + (rag(x + 30 * (warp[1](x, y) - 0.5), y) - 0.5) * 1.15 + (wide(x, y) - 0.5) * 0.7;
    const a = thin < 0.56 ? 244 : thin < 0.70 ? 206 : thin < 0.83 ? 150 : thin < 0.96 ? 88 : thin < 1.08 ? 38 : 0;                    // it tears, in a few steps
    if (!a) continue;
    const c = COLS[P.band(P.clamp(tone[q] / cover[q]), COLS.length, x, y, 0.26)];
    b.pset(x, y, ((a << 24) | (c[2] << 16) | (c[1] << 8) | c[0]) >>> 0);
  }
  return b;
}

const o = process.argv.indexOf("--out");
P.save(smoke(), o > 0 ? process.argv[o + 1] : path.join(__dirname, "../../src/main/resources/assets/papon/textures/entity/tale_smoke.png"));

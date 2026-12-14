// The photo on his ofrenda (codixel): Ascended Papon from the Blockbench render (portrait_ref.png, src/portrait_ref.py) turned
// into pixels, on a warm studio backdrop with a white print border. Writes portrait.png (44 x 32, landscape: his wings need the width) and portrait_sheet.png.
//   node tools/finale_props/src/portrait.js
const path = require("path");
const P = require(path.join(process.env.HOME, ".claude/skills/codixel/core/pixel.js"));
const DIR = path.join(__dirname, "..");

const W = 44, H = 32, BORDER = 2;
const ref = P.load(path.join(DIR, "portrait_ref.png"));
const cut = P.trim(P.removeBg(ref, { tol: 40, erode: 1 }), 0);
// framed like a portrait: head and shoulders, the wings running off both sides of the print
const inner = W - 2 * BORDER, innerH = H - 2 * BORDER;
const HEADROOM = 3, figH = innerH - HEADROOM - 2;
const ch = cut.h, cw = Math.min(cut.w, Math.round(ch * inner / figH));
const crop = P.crop(cut, Math.round((cut.w - cw) / 2), cut.h - ch, cw, ch);
const q = P.quantize(crop, 20, { dither: true });
let fig = P.resize(q.buf, inner - 2, figH, { mode: true });
fig = P.smoothEdge(P.cleanup(fig, { tol: 20 }));
// a dark rim round him, lit on the top left
fig = P.selout(fig, [120, 74, 34, 255], [46, 26, 18, 255]);

// a warm studio sweep: lighter behind his head, falling off to the corners, in flat bands
// a deep wine backdrop so the gold of him stands off it
const back = P.hueRamp(5, { hue: 335, shift: 16, sat: 0.32, light: [0.1, 0.3] });
const photo = new P.Buf(W, H);
photo.field((x, y) => {
  const d = Math.hypot((x - W / 2) / W, (y - H * 0.38) / H);
  return Math.max(0.03, Math.min(1, 1 - d * 1.7));
}, back);
// the figure low in the frame, wings to the edges
photo.sprite(fig, BORDER, H - BORDER - fig.h);
// the print's white border, a little yellowed
const paper = [236, 226, 204, 255], paperDk = [214, 202, 178, 255];
for (let x = 0; x < W; x++) for (let k = 0; k < BORDER; k++) { photo.pset(x, k, paper); photo.pset(x, H - 1 - k, k ? paper : paperDk); }
for (let y = 0; y < H; y++) for (let k = 0; k < BORDER; k++) { photo.pset(k, y, paper); photo.pset(W - 1 - k, y, k ? paper : paperDk); }

P.save(photo, path.join(DIR, "portrait.png"));
P.save(P.sheet([{ buf: P.trim(ref, 0), label: "REF" }, { buf: photo, label: "PHOTO" }, { buf: photo, label: "1X", scale: 1 }], { fit: 320 }),
  path.join(DIR, "portrait_sheet.png"));
console.log(P.colorCount(photo).slice(0, 6));

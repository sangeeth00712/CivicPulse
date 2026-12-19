// Each report adds a linear, 44-pixel radius kernel. Overlapping kernels add up.
export function drawHeat(canvas, map, points) {
  const { x: w, y: h } = map.getSize();
  canvas.width = w;
  canvas.height = h;
  if (!w || !h) return;
  const ctx = canvas.getContext('2d');
  const sums = new Float32Array(w * h);
  const r = 44;
  for (const p of points) {
    const pos = map.latLngToContainerPoint([p.lat, p.lng]);
    const cx = Math.round(pos.x), cy = Math.round(pos.y);
    if (cx < -r || cx >= w + r || cy < -r || cy >= h + r) continue;
    for (let y = Math.max(0, cy-r); y <= Math.min(h-1, cy+r); y++) {
      for (let x = Math.max(0, cx-r); x <= Math.min(w-1, cx+r); x++) {
        const d = Math.sqrt((x-cx)**2 + (y-cy)**2);
        if (d < r) sums[y*w+x] += p.weight * (1-d/r);
      }
    }
  }
  const image = ctx.createImageData(w, h);
  const colors = [[22,163,74], [250,204,21], [249,115,22], [220,38,38]];
  for (let i = 0; i < sums.length; i++) {
    const s = sums[i];
    if (!s) continue;
    const c = colors[s >= 3.5 ? 3 : s >= 2.5 ? 2 : s >= 1.5 ? 1 : 0];
    image.data[4*i] = c[0];
    image.data[4*i+1] = c[1];
    image.data[4*i+2] = c[2];
    image.data[4*i+3] = Math.min(215, 175*s);
  }
  ctx.putImageData(image, 0, 0);
}

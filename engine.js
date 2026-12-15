// KuklaLab Web Engine — Photo Rig Processor, 2D Verlet Ragdoll Physics, Preset Kinematics & Canvas Renderer

const JOINT_META = [
  { id: "HEAD", label: "Baş", group: "core" },
  { id: "NECK", label: "Boyun", group: "core" },
  { id: "LEFT_SHOULDER", label: "Sol Omuz", group: "arm" },
  { id: "RIGHT_SHOULDER", label: "Sağ Omuz", group: "arm" },
  { id: "LEFT_ELBOW", label: "Sol Dirsek", group: "arm" },
  { id: "RIGHT_ELBOW", label: "Sağ Dirsek", group: "arm" },
  { id: "LEFT_HAND", label: "Sol El", group: "arm" },
  { id: "RIGHT_HAND", label: "Sağ El", group: "arm" },
  { id: "PELVIS", label: "Kalça", group: "core" },
  { id: "LEFT_KNEE", label: "Sol Diz", group: "leg" },
  { id: "RIGHT_KNEE", label: "Sağ Diz", group: "leg" },
  { id: "LEFT_FOOT", label: "Sol Ayak", group: "leg" },
  { id: "RIGHT_FOOT", label: "Sağ Ayak", group: "leg" }
];

const SKELETON_BONES = [
  ["HEAD", "NECK"],
  ["NECK", "PELVIS"],
  ["NECK", "LEFT_SHOULDER"],
  ["NECK", "RIGHT_SHOULDER"],
  ["LEFT_SHOULDER", "LEFT_ELBOW"],
  ["LEFT_ELBOW", "LEFT_HAND"],
  ["RIGHT_SHOULDER", "RIGHT_ELBOW"],
  ["RIGHT_ELBOW", "RIGHT_HAND"],
  ["PELVIS", "LEFT_KNEE"],
  ["LEFT_KNEE", "LEFT_FOOT"],
  ["PELVIS", "RIGHT_KNEE"],
  ["RIGHT_KNEE", "RIGHT_FOOT"]
];

const DEFAULT_SAMPLE_RIG = {
  HEAD: { x: 0.496, y: 0.115 },
  NECK: { x: 0.496, y: 0.200 },
  LEFT_SHOULDER: { x: 0.382, y: 0.232 },
  RIGHT_SHOULDER: { x: 0.614, y: 0.232 },
  LEFT_ELBOW: { x: 0.318, y: 0.365 },
  RIGHT_ELBOW: { x: 0.678, y: 0.365 },
  LEFT_HAND: { x: 0.228, y: 0.498 },
  RIGHT_HAND: { x: 0.768, y: 0.498 },
  PELVIS: { x: 0.498, y: 0.478 },
  LEFT_KNEE: { x: 0.448, y: 0.676 },
  RIGHT_KNEE: { x: 0.548, y: 0.676 },
  LEFT_FOOT: { x: 0.468, y: 0.905 },
  RIGHT_FOOT: { x: 0.530, y: 0.905 }
};

const ANIMATION_STYLES = [
  { id: "IDLE_STAND", title: "Düz Duruş", subtitle: "Boşta Bekleme", purePhysics: false, icon: "accessibility" },
  { id: "RAGDOLL", title: "Ragdoll", subtitle: "Serbest Fizik", purePhysics: true, icon: "toys" },
  { id: "DANCE_GROOVE", title: "Hip-Hop", subtitle: "Ritim Dansı", purePhysics: false, icon: "music" },
  { id: "WAVE_HELLO", title: "Selamla", subtitle: "El Sallama", purePhysics: false, icon: "wave" },
  { id: "WALK_CYCLE", title: "Yürüyüş", subtitle: "Doğal Adım", purePhysics: false, icon: "walk" },
  { id: "SPRINT_RUN", title: "Koşu", subtitle: "Hızlı Sprint", purePhysics: false, icon: "run" },
  { id: "JUMPING_JACK", title: "Zıplama", subtitle: "Yıldız Sıçrama", purePhysics: false, icon: "jump" },
  { id: "MARTIAL_KICK", title: "Tekme", subtitle: "Aksiyon Dövüş", purePhysics: false, icon: "kick" },
  { id: "ROBOT_POP", title: "Robot", subtitle: "Mekanik Dans", purePhysics: false, icon: "robot" },
  { id: "ZERO_GRAVITY", title: "Uzay", subtitle: "Sıfır Yerçekimi", purePhysics: true, icon: "space" },
  { id: "CUSTOM_LOOP", title: "Özel Sekans", subtitle: "Kendi Pozların", purePhysics: false, icon: "spark" }
];

const STAGE_THEMES = [
  { id: "STUDIO_DARK", title: "Stüdyo" },
  { id: "NEON_GRID", title: "Neon Izgara" },
  { id: "SUNSET_STAGE", title: "Sahne Işığı" },
  { id: "SPACE_VOID", title: "Derin Uzay" }
];

const PART_DRAW_ORDER = [
  "LEFT_UPPER_ARM",
  "RIGHT_UPPER_ARM",
  "LEFT_FOREARM",
  "RIGHT_FOREARM",
  "LEFT_THIGH",
  "RIGHT_THIGH",
  "LEFT_SHIN",
  "RIGHT_SHIN",
  "TORSO",
  "HEAD"
];

function clamp(v, lo, hi) {
  return Math.max(lo, Math.min(hi, v));
}

function dist2(a, b) {
  return Math.hypot(a.x - b.x, a.y - b.y);
}

function smoothStep(x) {
  const t = clamp(x, 0, 1);
  return t * t * (3 - 2 * t);
}

function defaultRigForBounds(left, top, right, bottom) {
  const w = Math.max(0.2, right - left);
  const h = Math.max(0.3, bottom - top);
  const cx = (left + right) * 0.5;
  return {
    HEAD: { x: cx, y: top + h * 0.12 },
    NECK: { x: cx, y: top + h * 0.21 },
    LEFT_SHOULDER: { x: cx - w * 0.21, y: top + h * 0.25 },
    RIGHT_SHOULDER: { x: cx + w * 0.21, y: top + h * 0.25 },
    LEFT_ELBOW: { x: cx - w * 0.33, y: top + h * 0.39 },
    RIGHT_ELBOW: { x: cx + w * 0.33, y: top + h * 0.39 },
    LEFT_HAND: { x: cx - w * 0.42, y: top + h * 0.53 },
    RIGHT_HAND: { x: cx + w * 0.42, y: top + h * 0.53 },
    PELVIS: { x: cx, y: top + h * 0.52 },
    LEFT_KNEE: { x: cx - w * 0.16, y: top + h * 0.72 },
    RIGHT_KNEE: { x: cx + w * 0.16, y: top + h * 0.72 },
    LEFT_FOOT: { x: cx - w * 0.21, y: top + h * 0.92 },
    RIGHT_FOOT: { x: cx + w * 0.21, y: top + h * 0.92 }
  };
}

function deriveHips(rig) {
  const p = rig.PELVIS;
  const ls = rig.LEFT_SHOULDER;
  const rs = rig.RIGHT_SHOULDER;
  return {
    left: { x: p.x + (ls.x - rs.x) * 0.27, y: p.y + (ls.y - rs.y) * 0.27 + 0.015 },
    right: { x: p.x + (rs.x - ls.x) * 0.27, y: p.y + (rs.y - ls.y) * 0.27 + 0.015 }
  };
}

const PhotoRigProcessor = {
  scaleImageToCanvas(img, maxDim = 860) {
    let w = img.naturalWidth || img.width;
    let h = img.naturalHeight || img.height;
    const largest = Math.max(w, h);
    if (largest > maxDim) {
      const ratio = maxDim / largest;
      w = Math.max(1, Math.round(w * ratio));
      h = Math.max(1, Math.round(h * ratio));
    }
    const c = document.createElement("canvas");
    c.width = w;
    c.height = h;
    const ctx = c.getContext("2d", { willReadFrequently: true });
    ctx.drawImage(img, 0, 0, w, h);
    return c;
  },

  hasTransparentCorners(canvas) {
    const ctx = canvas.getContext("2d", { willReadFrequently: true });
    const w = canvas.width;
    const h = canvas.height;
    const pts = [
      [0, 0],
      [w - 1, 0],
      [0, h - 1],
      [w - 1, h - 1]
    ];
    let transparent = 0;
    for (const [x, y] of pts) {
      const a = ctx.getImageData(x, y, 1, 1).data[3];
      if (a < 25) transparent++;
    }
    return transparent >= 3;
  },

  removeUniformBackground(sourceCanvas) {
    if (this.hasTransparentCorners(sourceCanvas)) {
      return sourceCanvas;
    }
    const w = sourceCanvas.width;
    const h = sourceCanvas.height;
    const out = document.createElement("canvas");
    out.width = w;
    out.height = h;
    const ctx = out.getContext("2d", { willReadFrequently: true });
    ctx.drawImage(sourceCanvas, 0, 0);
    const imgData = ctx.getImageData(0, 0, w, h);
    const d = imgData.data;

    let rSum = 0, gSum = 0, bSum = 0, count = 0;
    const stepX = Math.max(1, Math.floor(w / 24));
    const stepY = Math.max(1, Math.floor(h / 24));
    for (let x = 0; x < w; x += stepX) {
      for (const y of [0, 1, h - 2, h - 1]) {
        const i = (y * w + x) * 4;
        rSum += d[i]; gSum += d[i + 1]; bSum += d[i + 2]; count++;
      }
    }
    for (let y = 0; y < h; y += stepY) {
      for (const x of [0, 1, w - 2, w - 1]) {
        const i = (y * w + x) * 4;
        rSum += d[i]; gSum += d[i + 1]; bSum += d[i + 2]; count++;
      }
    }
    const bgR = rSum / count, bgG = gSum / count, bgB = bSum / count;

    let varSum = 0, varCnt = 0;
    for (let x = 0; x < w; x += stepX) {
      const i = x * 4;
      varSum += Math.hypot(d[i] - bgR, d[i + 1] - bgG, d[i + 2] - bgB);
      varCnt++;
    }
    const avgDev = varSum / Math.max(1, varCnt);
    const hardThresh = avgDev < 24 ? 46 : 28;
    const softThresh = hardThresh * 1.48;

    const visited = new Uint8Array(w * h);
    const isBg = new Uint8Array(w * h);
    const queue = new Int32Array(w * h);
    let qHead = 0, qTail = 0;

    const colorDist = (idx) => {
      const i = idx * 4;
      const dr = d[i] - bgR, dg = d[i + 1] - bgG, db = d[i + 2] - bgB;
      return Math.sqrt(dr * dr + dg * dg + db * db);
    };

    const tryPush = (x, y) => {
      const idx = y * w + x;
      if (!visited[idx] && colorDist(idx) <= softThresh) {
        visited[idx] = 1;
        queue[qTail++] = idx;
      }
    };

    for (let x = 0; x < w; x++) { tryPush(x, 0); tryPush(x, h - 1); }
    for (let y = 0; y < h; y++) { tryPush(0, y); tryPush(w - 1, y); }

    while (qHead < qTail) {
      const idx = queue[qHead++];
      const dist = colorDist(idx);
      if (dist <= hardThresh) {
        isBg[idx] = 1;
        const x = idx % w;
        const y = (idx - x) / w;
        if (x > 0) tryPush(x - 1, y);
        if (x < w - 1) tryPush(x + 1, y);
        if (y > 0) tryPush(x, y - 1);
        if (y < h - 1) tryPush(x, y + 1);
      } else {
        const factor = clamp((dist - hardThresh) / (softThresh - hardThresh), 0, 1);
        d[idx * 4 + 3] = Math.round(d[idx * 4 + 3] * factor);
      }
    }

    for (let i = 0; i < w * h; i++) {
      if (isBg[i]) d[i * 4 + 3] = 0;
    }

    // Clear enclosed studio pockets (e.g. gap between arms & torso or between legs) when background is uniform
    if (avgDev < 28) {
      const pocketThresh = hardThresh * 0.76;
      for (let y = Math.floor(h * 0.14); y < Math.floor(h * 0.96); y++) {
        for (let x = Math.floor(w * 0.08); x < Math.floor(w * 0.92); x++) {
          const idx = y * w + x;
          if (!isBg[idx] && d[idx * 4 + 3] > 20) {
            const dist = colorDist(idx);
            if (dist <= pocketThresh) {
              d[idx * 4 + 3] = 0;
            } else if (dist <= pocketThresh * 1.25) {
              const f = clamp((dist - pocketThresh) / (pocketThresh * 0.25), 0, 1);
              d[idx * 4 + 3] = Math.round(d[idx * 4 + 3] * f);
            }
          }
        }
      }
    }

    ctx.putImageData(imgData, 0, 0);
    return out;
  },

  autoEstimateRig(sourceCanvas) {
    const cut = this.removeUniformBackground(sourceCanvas);
    const w = cut.width, h = cut.height;
    const data = cut.getContext("2d", { willReadFrequently: true }).getImageData(0, 0, w, h).data;
    let minX = w, maxX = 0, minY = h, maxY = 0, fg = 0, total = 0;
    const step = 3;
    for (let y = 0; y < h; y += step) {
      for (let x = 0; x < w; x += step) {
        total++;
        if (data[(y * w + x) * 4 + 3] > 120) {
          fg++;
          if (x < minX) minX = x;
          if (x > maxX) maxX = x;
          if (y < minY) minY = y;
          if (y > maxY) maxY = y;
        }
      }
    }
    const ratio = fg / Math.max(1, total);
    if (ratio > 0.06 && ratio < 0.88 && maxX - minX > w * 0.16 && maxY - minY > h * 0.28) {
      const scanBand = (yFrac) => {
        const py = clamp(Math.round(minY + (maxY - minY) * yFrac), 0, h - 1);
        let bMin = w, bMax = 0, cnt = 0, sumX = 0;
        for (let x = minX; x <= maxX; x += 2) {
          if (data[(py * w + x) * 4 + 3] > 120) {
            if (x < bMin) bMin = x;
            if (x > bMax) bMax = x;
            sumX += x;
            cnt++;
          }
        }
        return cnt > 3 ? { min: bMin / w, max: bMax / w, cx: (sumX / cnt) / w } : null;
      };

      const base = defaultRigForBounds(
        clamp(minX / w, 0.05, 0.4),
        clamp(minY / h, 0.02, 0.35),
        clamp(maxX / w, 0.6, 0.95),
        clamp(maxY / h, 0.65, 0.98)
      );
      const headBand = scanBand(0.11);
      const shBand = scanBand(0.24);
      const elbowBand = scanBand(0.38);
      const handBand = scanBand(0.50);
      const kneeBand = scanBand(0.71);
      const footBand = scanBand(0.91);

      const cx = headBand ? headBand.cx : base.HEAD.x;
      base.HEAD.x = cx;
      base.NECK.x = cx;
      base.PELVIS.x = cx;
      if (shBand && (shBand.max - shBand.min) > 0.10) {
        const hw = Math.min(0.20, (shBand.max - shBand.min) * 0.36);
        base.LEFT_SHOULDER.x = clamp(cx - hw, 0.08, 0.48);
        base.RIGHT_SHOULDER.x = clamp(cx + hw, 0.52, 0.92);
      }
      if (elbowBand) {
        base.LEFT_ELBOW.x = clamp(Math.min(base.LEFT_SHOULDER.x - 0.04, elbowBand.min + 0.03), 0.06, 0.46);
        base.RIGHT_ELBOW.x = clamp(Math.max(base.RIGHT_SHOULDER.x + 0.04, elbowBand.max - 0.03), 0.54, 0.94);
      }
      if (handBand) {
        base.LEFT_HAND.x = clamp(Math.min(base.LEFT_ELBOW.x - 0.02, handBand.min + 0.02), 0.04, 0.45);
        base.RIGHT_HAND.x = clamp(Math.max(base.RIGHT_ELBOW.x + 0.02, handBand.max - 0.02), 0.55, 0.96);
      }
      if (kneeBand) {
        const khw = clamp((kneeBand.max - kneeBand.min) * 0.28, 0.045, 0.14);
        base.LEFT_KNEE.x = cx - khw;
        base.RIGHT_KNEE.x = cx + khw;
      }
      if (footBand) {
        const fhw = clamp((footBand.max - footBand.min) * 0.30, 0.05, 0.16);
        base.LEFT_FOOT.x = cx - fhw;
        base.RIGHT_FOOT.x = cx + fhw;
      }
      return base;
    }
    return defaultRigForBounds(0.16, 0.08, 0.84, 0.93);
  },

  pointToSegDist(px, py, a, b) {
    const abx = b.x - a.x, aby = b.y - a.y;
    const lenSq = abx * abx + aby * aby;
    if (lenSq < 1e-4) return Math.hypot(px - a.x, py - a.y);
    const t = clamp(((px - a.x) * abx + (py - a.y) * aby) / lenSq, 0, 1);
    return Math.hypot(px - (a.x + t * abx), py - (a.y + t * aby));
  },

  buildPuppetAssets(sourceCanvas, rig, removeBackground) {
    const working = removeBackground ? this.removeUniformBackground(sourceCanvas) : sourceCanvas;
    const w = working.width, h = working.height;
    const px = (v) => ({ x: v.x * w, y: v.y * h });
    const hips = deriveHips(rig);

    const head = px(rig.HEAD), neck = px(rig.NECK);
    const lSh = px(rig.LEFT_SHOULDER), rSh = px(rig.RIGHT_SHOULDER);
    const lElb = px(rig.LEFT_ELBOW), rElb = px(rig.RIGHT_ELBOW);
    const lHnd = px(rig.LEFT_HAND), rHnd = px(rig.RIGHT_HAND);
    const pelvis = px(rig.PELVIS);
    const lHip = px(hips.left), rHip = px(hips.right);
    const lKnee = px(rig.LEFT_KNEE), rKnee = px(rig.RIGHT_KNEE);
    const lFoot = px(rig.LEFT_FOOT), rFoot = px(rig.RIGHT_FOOT);

    const shoulderSpan = Math.max(w * 0.14, dist2(lSh, rSh));
    const torsoLen = Math.max(h * 0.18, dist2(neck, pelvis));
    const armHalfW = shoulderSpan * 0.27;
    const forearmHalfW = shoulderSpan * 0.25;
    const thighHalfW = shoulderSpan * 0.36;
    const shinHalfW = shoulderSpan * 0.31;

    const regions = [
      { id: "HEAD", start: neck, end: head, halfWidth: Math.max(shoulderSpan * 0.56, torsoLen * 0.34), padStart: dist2(neck, head) * 0.30, padEnd: dist2(neck, head) * 1.45, neighbors: new Set(["TORSO"]) },
      { id: "TORSO", start: neck, end: pelvis, halfWidth: shoulderSpan * 0.64, padStart: torsoLen * 0.14, padEnd: torsoLen * 0.30, neighbors: new Set(["HEAD", "LEFT_UPPER_ARM", "RIGHT_UPPER_ARM", "LEFT_THIGH", "RIGHT_THIGH"]) },
      { id: "LEFT_UPPER_ARM", start: lSh, end: lElb, halfWidth: armHalfW, padStart: armHalfW * 0.90, padEnd: armHalfW * 0.70, neighbors: new Set(["TORSO", "LEFT_FOREARM"]) },
      { id: "RIGHT_UPPER_ARM", start: rSh, end: rElb, halfWidth: armHalfW, padStart: armHalfW * 0.90, padEnd: armHalfW * 0.70, neighbors: new Set(["TORSO", "RIGHT_FOREARM"]) },
      { id: "LEFT_FOREARM", start: lElb, end: lHnd, halfWidth: forearmHalfW, padStart: forearmHalfW * 0.72, padEnd: dist2(lElb, lHnd) * 0.54, neighbors: new Set(["LEFT_UPPER_ARM"]) },
      { id: "RIGHT_FOREARM", start: rElb, end: rHnd, halfWidth: forearmHalfW, padStart: forearmHalfW * 0.72, padEnd: dist2(rElb, rHnd) * 0.54, neighbors: new Set(["RIGHT_UPPER_ARM"]) },
      { id: "LEFT_THIGH", start: lHip, end: lKnee, halfWidth: thighHalfW, padStart: thighHalfW * 0.88, padEnd: thighHalfW * 0.68, neighbors: new Set(["TORSO", "LEFT_SHIN"]) },
      { id: "RIGHT_THIGH", start: rHip, end: rKnee, halfWidth: thighHalfW, padStart: thighHalfW * 0.88, padEnd: thighHalfW * 0.68, neighbors: new Set(["TORSO", "RIGHT_SHIN"]) },
      { id: "LEFT_SHIN", start: lKnee, end: lFoot, halfWidth: shinHalfW, padStart: shinHalfW * 0.70, padEnd: dist2(lKnee, lFoot) * 0.44, neighbors: new Set(["LEFT_THIGH"]) },
      { id: "RIGHT_SHIN", start: rKnee, end: rFoot, halfWidth: shinHalfW, padStart: shinHalfW * 0.70, padEnd: dist2(rKnee, rFoot) * 0.44, neighbors: new Set(["RIGHT_THIGH"]) }
    ];

    const parts = {};
    for (const region of regions) {
      parts[region.id] = this.extractOwnedPart(region, regions, working);
    }
    return {
      sourceCanvas,
      processedCanvas: working,
      rig: JSON.parse(JSON.stringify(rig)),
      parts,
      removeBackground
    };
  },

  extractOwnedPart(region, allRegions, source) {
    const { start, end, halfWidth, padStart, padEnd } = region;
    const boneLen = Math.max(14, dist2(start, end));
    const angleRad = Math.atan2(end.y - start.y, end.x - start.x);
    const cosA = Math.cos(angleRad), sinA = Math.sin(angleRad);

    const spriteW = clamp(Math.round(padStart + boneLen + padEnd), 24, 560);
    const spriteH = clamp(Math.round(halfWidth * 2), 24, 560);
    const pivotX = padStart;
    const pivotY = spriteH * 0.5;

    const out = document.createElement("canvas");
    out.width = spriteW;
    out.height = spriteH;
    const ctx = out.getContext("2d", { willReadFrequently: true });

    ctx.save();
    ctx.translate(pivotX, pivotY);
    ctx.rotate(-angleRad);
    ctx.translate(-start.x, -start.y);
    ctx.drawImage(source, 0, 0);
    ctx.restore();

    // Soft feathered capsule + Voronoi closest-bone ownership mask
    const imgData = ctx.getImageData(0, 0, spriteW, spriteH);
    const data = imgData.data;
    const competing = allRegions.filter(r => r.id !== region.id && !region.neighbors.has(r.id));
    const ownRadius = Math.max(10, halfWidth);
    const capA = { x: pivotX - padStart * 0.52, y: pivotY };
    const capB = { x: pivotX + boneLen + padEnd * 0.58, y: pivotY };

    for (let sy = 0; sy < spriteH; sy++) {
      const ly = sy - pivotY;
      for (let sx = 0; sx < spriteW; sx++) {
        const idx = (sy * spriteW + sx) * 4;
        let alpha = data[idx + 3];
        if (alpha === 0) continue;

        // Soft capsule edge feather
        const capDist = this.pointToSegDist(sx, sy, capA, capB) / ownRadius;
        if (capDist > 0.78) {
          const cf = clamp((1.0 - capDist) / 0.22, 0, 1);
          alpha = Math.round(alpha * cf);
        }
        if (alpha === 0) { data[idx + 3] = 0; continue; }

        // Voronoi ownership against non-neighbor limbs
        if (competing.length > 0) {
          const lx = sx - pivotX;
          const wx = start.x + lx * cosA - ly * sinA;
          const wy = start.y + lx * sinA + ly * cosA;
          const ownDist = this.pointToSegDist(wx, wy, start, end) / ownRadius;
          let bestOther = Infinity;
          for (const other of competing) {
            const d = this.pointToSegDist(wx, wy, other.start, other.end) / Math.max(10, other.halfWidth);
            if (d < bestOther) bestOther = d;
          }
          const margin = bestOther - ownDist;
          if (margin < 0.14) {
            const f = clamp((margin + 0.18) / 0.32, 0, 1);
            alpha = Math.round(alpha * f);
          }
        }
        data[idx + 3] = alpha;
      }
    }

    ctx.putImageData(imgData, 0, 0);
    return {
      id: region.id,
      canvas: out,
      pivotX,
      pivotY,
      restLengthPx: boneLen
    };
  }
};

const PresetPoseSolver = {
  applyEasing(frac, easing = "SMOOTH") {
    const t = clamp(frac, 0, 1);
    if (easing === "LINEAR") return t;
    if (easing === "BOUNCE") {
      return t < 0.5
        ? 0.5 * (1 - Math.cos(t * Math.PI))
        : 1 - Math.pow(2, -8 * (t - 0.5)) * Math.abs(Math.cos((t - 0.5) * Math.PI * 3.5)) * 0.45;
    }
    return smoothStep(t);
  },

  solveTargetPose(styleId, t, stageW, stageH, m, customKeyframes, horizontalOffsetFrac = 0) {
    const rightInset = 72;
    const playW = Math.max(stageW * 0.65, stageW - rightInset);
    const floorY = stageH * 0.90;
    const centerX = playW * (0.5 + horizontalOffsetFrac);
    const standPelvisY = floorY - m.shinLen * 0.44 - (m.thighLen + m.shinLen) * 0.98;

    if (styleId === "CUSTOM_LOOP" && customKeyframes.length >= 2) {
      const count = customKeyframes.length;
      const durations = customKeyframes.map(k => clamp(Number(k.durationSec) || 0.75, 0.2, 3.0));
      const totalDur = durations.reduce((a, b) => a + b, 0);
      let cursor = ((t % totalDur) + totalDur) % totalDur;
      let idxA = 0;
      for (let i = 0; i < count; i++) {
        if (cursor <= durations[i] || i === count - 1) {
          idxA = i;
          break;
        }
        cursor -= durations[i];
      }
      const idxB = (idxA + 1) % count;
      const rawFrac = cursor / Math.max(0.05, durations[idxA]);
      const frac = this.applyEasing(rawFrac, customKeyframes[idxA].easing || "SMOOTH");
      const aMap = customKeyframes[idxA].offsets;
      const bMap = customKeyframes[idxB].offsets;
      const pose = {};
      for (const jm of JOINT_META) {
        const a = aMap[jm.id] || { x: 0, y: 0 };
        const b = bMap[jm.id] || { x: 0, y: 0 };
        pose[jm.id] = {
          x: centerX + (a.x + (b.x - a.x) * frac) * m.torsoLen,
          y: standPelvisY + (a.y + (b.y - a.y) * frac) * m.torsoLen
        };
      }
      return pose;
    }

    let pelvisX = centerX;
    let pelvisY = standPelvisY;
    let torsoTilt = 0, headTilt = 0;
    let lUpperArm = -0.35, lForearm = -0.45, rUpperArm = 0.35, rForearm = 0.45;
    let lThigh = -0.18, lShin = -0.14, rThigh = 0.18, rShin = 0.14;

    if (styleId === "IDLE_STAND") {
      const breath = Math.sin(t * 2.1);
      const sway = Math.sin(t * 1.05);
      pelvisX = centerX + sway * 2.5;
      pelvisY = standPelvisY + breath * 2.2;
      torsoTilt = sway * 0.015;
      headTilt = Math.sin(t * 0.9) * 0.028;
      lUpperArm = -0.10 - breath * 0.025;
      lForearm = -0.05 - breath * 0.015;
      rUpperArm = 0.10 + breath * 0.025;
      rForearm = 0.05 + breath * 0.015;
      lThigh = -0.06; lShin = -0.02;
      rThigh = 0.06; rShin = 0.02;
    } else if (styleId === "DANCE_GROOVE") {
      const beat = t * 5.6;
      const bounce = Math.abs(Math.sin(beat));
      pelvisX = centerX + Math.sin(beat * 0.5) * m.torsoLen * 0.24;
      pelvisY = standPelvisY + bounce * m.thighLen * 0.18;
      torsoTilt = Math.sin(beat * 0.5) * 0.19;
      headTilt = Math.sin(beat) * 0.18 + torsoTilt * 0.5;
      lUpperArm = -0.95 + Math.sin(beat) * 0.75;
      lForearm = lUpperArm - 0.85 + Math.cos(beat) * 0.45;
      rUpperArm = 0.95 + Math.sin(beat + Math.PI) * 0.75;
      rForearm = rUpperArm + 0.85 + Math.cos(beat + Math.PI) * 0.45;
      lThigh = -0.34 - bounce * 0.26 + Math.sin(beat * 0.5) * 0.12;
      lShin = -0.06 + bounce * 0.18;
      rThigh = 0.34 + bounce * 0.26 + Math.sin(beat * 0.5) * 0.12;
      rShin = 0.06 - bounce * 0.18;
    } else if (styleId === "WAVE_HELLO") {
      const wave = t * 6.8;
      const sway = Math.sin(t * 2.1);
      pelvisX = centerX + sway * m.torsoLen * 0.06;
      pelvisY = standPelvisY + Math.sin(t * 4.2) * 4;
      torsoTilt = -0.09 + sway * 0.05;
      headTilt = -0.14 + sway * 0.08;
      lUpperArm = -0.48 + sway * 0.05;
      lForearm = 0.18;
      rUpperArm = 2.25 + Math.sin(wave * 0.5) * 0.14;
      rForearm = 2.68 + Math.sin(wave) * 0.48;
      lThigh = -0.17; lShin = -0.12;
      rThigh = 0.20; rShin = 0.12;
    } else if (styleId === "WALK_CYCLE") {
      const step = t * 5.2;
      const s = Math.sin(step), c = Math.cos(step);
      pelvisX = centerX + Math.sin(step * 0.5) * m.torsoLen * 0.08;
      pelvisY = standPelvisY - Math.abs(c) * m.thighLen * 0.09;
      torsoTilt = 0.06 + s * 0.04;
      headTilt = -0.02 + c * 0.04;
      lUpperArm = -0.22 - s * 0.58;
      lForearm = lUpperArm + 0.35 + Math.max(0, -s) * 0.35;
      rUpperArm = 0.22 + s * 0.58;
      rForearm = rUpperArm + 0.35 + Math.max(0, s) * 0.35;
      lThigh = s * 0.56;
      lShin = lThigh - Math.max(0, -c) * 0.68 - 0.08;
      rThigh = -s * 0.56;
      rShin = rThigh - Math.max(0, c) * 0.68 - 0.08;
    } else if (styleId === "SPRINT_RUN") {
      const run = t * 9.0;
      const s = Math.sin(run), c = Math.cos(run);
      pelvisX = centerX + Math.sin(run * 0.5) * m.torsoLen * 0.07;
      pelvisY = standPelvisY - Math.abs(Math.sin(run)) * m.thighLen * 0.24;
      torsoTilt = 0.24 + Math.sin(run * 2) * 0.04;
      headTilt = 0.10;
      lUpperArm = -s * 1.05; lForearm = lUpperArm + 1.15;
      rUpperArm = s * 1.05; rForearm = rUpperArm + 1.15;
      lThigh = s * 0.92 + 0.12;
      lShin = lThigh - (0.35 + Math.max(0, -c) * 1.05);
      rThigh = -s * 0.92 + 0.12;
      rShin = rThigh - (0.35 + Math.max(0, c) * 1.05);
    } else if (styleId === "JUMPING_JACK") {
      const phase = t * 5.0;
      const open = Math.sin(phase) * 0.5 + 0.5;
      const air = Math.max(0, Math.sin(phase));
      pelvisY = standPelvisY - air * m.torsoLen * 0.62 + (1 - open) * 8;
      torsoTilt = Math.sin(phase * 0.5) * 0.05;
      headTilt = Math.sin(phase * 0.5) * 0.06;
      lUpperArm = -0.20 - open * 2.45; lForearm = lUpperArm - open * 0.22;
      rUpperArm = 0.20 + open * 2.45; rForearm = rUpperArm + open * 0.22;
      lThigh = -0.08 - open * 0.52; lShin = lThigh + open * 0.10;
      rThigh = 0.08 + open * 0.52; rShin = rThigh - open * 0.10;
    } else if (styleId === "MARTIAL_KICK") {
      const cycle = (t * 0.85) % 1;
      let kick = 0;
      if (cycle >= 0.32 && cycle < 0.50) kick = smoothStep((cycle - 0.32) / 0.18);
      else if (cycle >= 0.50 && cycle < 0.68) kick = 1 - smoothStep((cycle - 0.50) / 0.18);
      const bounce = Math.sin(t * 7) * 0.05;
      pelvisX = centerX - kick * m.torsoLen * 0.22;
      pelvisY = standPelvisY + (1 - kick) * Math.abs(bounce) * 80 - kick * 14;
      torsoTilt = -kick * 0.42 + bounce;
      headTilt = kick * 0.15;
      lUpperArm = -0.75 - kick * 0.55; lForearm = -1.75 - kick * 0.35;
      rUpperArm = 0.55 - kick * 0.45; rForearm = 1.65 - kick * 0.65;
      lThigh = -0.22 + kick * 0.12; lShin = -0.14 + kick * 0.08;
      rThigh = 0.24 + kick * 1.55; rShin = 0.16 + kick * 1.50;
    } else if (styleId === "ROBOT_POP") {
      const rawStep = t * 2.4;
      const idx = Math.floor(rawStep);
      const frac = rawStep - idx;
      const snap = smoothStep(clamp(frac / 0.28, 0, 1));
      const poses = [
        [-0.10, -1.55, -0.15, 1.55, 2.85, -0.22, 0.22],
        [0.12, -2.55, -1.25, 0.85, 2.35, -0.35, 0.15],
        [-0.12, -0.95, -2.35, 2.55, 1.25, -0.15, 0.35],
        [0.0, -1.65, -2.95, 1.65, 2.95, -0.28, 0.28]
      ];
      const a = poses[idx % 4], b = poses[(idx + 1) % 4];
      const lerp = (i) => a[i] + (b[i] - a[i]) * snap;
      torsoTilt = lerp(0); headTilt = -torsoTilt * 1.3;
      lUpperArm = lerp(1); lForearm = lerp(2);
      rUpperArm = lerp(3); rForearm = lerp(4);
      lThigh = lerp(5); lShin = lThigh * 0.75;
      rThigh = lerp(6); rShin = rThigh * 0.75;
      pelvisY = standPelvisY + (1 - snap) * 6;
    }

    const upX = Math.sin(torsoTilt), upY = -Math.cos(torsoTilt);
    const rightX = Math.cos(torsoTilt), rightY = Math.sin(torsoTilt);
    const pelvis = { x: pelvisX, y: pelvisY };
    const neck = { x: pelvis.x + upX * m.torsoLen, y: pelvis.y + upY * m.torsoLen };
    const headAngle = torsoTilt + headTilt;
    const head = { x: neck.x + Math.sin(headAngle) * m.headLen, y: neck.y - Math.cos(headAngle) * m.headLen };
    const lSh = { x: neck.x - rightX * m.shoulderHalfW - upX * m.shoulderDrop, y: neck.y - rightY * m.shoulderHalfW - upY * m.shoulderDrop };
    const rSh = { x: neck.x + rightX * m.shoulderHalfW - upX * m.shoulderDrop, y: neck.y + rightY * m.shoulderHalfW - upY * m.shoulderDrop };
    const limbEnd = (s, ang, len) => ({ x: s.x + Math.sin(ang) * len, y: s.y + Math.cos(ang) * len });
    const lElb = limbEnd(lSh, lUpperArm + torsoTilt * 0.4, m.upperArmLen);
    const lHnd = limbEnd(lElb, lForearm + torsoTilt * 0.4, m.forearmLen);
    const rElb = limbEnd(rSh, rUpperArm + torsoTilt * 0.4, m.upperArmLen);
    const rHnd = limbEnd(rElb, rForearm + torsoTilt * 0.4, m.forearmLen);
    const lHip = { x: pelvis.x - rightX * m.hipHalfW, y: pelvis.y - rightY * m.hipHalfW };
    const rHip = { x: pelvis.x + rightX * m.hipHalfW, y: pelvis.y + rightY * m.hipHalfW };
    const lKnee = limbEnd(lHip, lThigh, m.thighLen);
    const lFoot = limbEnd(lKnee, lShin, m.shinLen);
    const rKnee = limbEnd(rHip, rThigh, m.thighLen);
    const rFoot = limbEnd(rKnee, rShin, m.shinLen);

    return {
      HEAD: head, NECK: neck, LEFT_SHOULDER: lSh, RIGHT_SHOULDER: rSh,
      LEFT_ELBOW: lElb, RIGHT_ELBOW: rElb, LEFT_HAND: lHnd, RIGHT_HAND: rHnd,
      PELVIS: pelvis, LEFT_KNEE: lKnee, RIGHT_KNEE: rKnee, LEFT_FOOT: lFoot, RIGHT_FOOT: rFoot
    };
  }
};

class RagdollPhysicsEngine {
  constructor(horizontalOffsetFrac = 0) {
    this.particles = {};
    this.constraints = [];
    this.stageWidth = 800;
    this.stageHeight = 700;
    this.bitmapToWorldScale = 1;
    this.grabbedJoint = null;
    this.pointerTarget = null;
    this.metrics = null;
    this.simTimeSec = 0;
    this.lastRig = null;
    this.lastBmpW = 720;
    this.lastBmpH = 960;
    this.horizontalOffsetFrac = horizontalOffsetFrac;
    this.pinnedJoints = new Map();
    this.trails = { LEFT_HAND: [], RIGHT_HAND: [], LEFT_FOOT: [], RIGHT_FOOT: [] };
    this.lastImpactStrength = 0;
  }

  isInitialized() {
    return Object.keys(this.particles).length > 0;
  }

  configure(rig, bmpW, bmpH, stageW, stageH, forceReset = false, horizontalOffsetFrac = this.horizontalOffsetFrac) {
    if (stageW < 40 || stageH < 40) return;
    const offsetChanged = Math.abs(horizontalOffsetFrac - this.horizontalOffsetFrac) > 0.01;
    this.horizontalOffsetFrac = horizontalOffsetFrac;
    if (!forceReset && !offsetChanged && this.isInitialized() && Math.abs(stageW - this.stageWidth) < 2 && Math.abs(stageH - this.stageHeight) < 2) return;

    this.stageWidth = stageW;
    this.stageHeight = stageH;
    this.lastRig = JSON.parse(JSON.stringify(rig));
    this.lastBmpW = bmpW;
    this.lastBmpH = bmpH;

    const srcPx = (id) => ({ x: rig[id].x * bmpW, y: rig[id].y * bmpH });
    const headSrc = srcPx("HEAD");
    const footY = Math.max(srcPx("LEFT_FOOT").y, srcPx("RIGHT_FOOT").y);
    const rigH = Math.max(bmpH * 0.35, footY - headSrc.y);
    const fullVisualH = rigH * 1.24;
    const playW = Math.max(stageW * 0.65, stageW - 72);
    const desiredVisualH = Math.max(180, Math.min(stageH * 0.72, playW * 1.05));
    this.bitmapToWorldScale = desiredVisualH / fullVisualH;

    const pelvisSrc = srcPx("PELVIS");
    const floorY = stageH * 0.90;
    const sandalSolePad = Math.max(rigH * 0.2, srcPx("LEFT_FOOT").y - srcPx("LEFT_KNEE").y) * 0.44 * this.bitmapToWorldScale;
    const offsetX = playW * (0.5 + this.horizontalOffsetFrac) - pelvisSrc.x * this.bitmapToWorldScale;
    const offsetY = (floorY - sandalSolePad) - footY * this.bitmapToWorldScale;

    this.particles = {};
    this.pinnedJoints.clear();
    this.trails = { LEFT_HAND: [], RIGHT_HAND: [], LEFT_FOOT: [], RIGHT_FOOT: [] };
    for (const jm of JOINT_META) {
      const s = srcPx(jm.id);
      const wx = s.x * this.bitmapToWorldScale + offsetX;
      const wy = s.y * this.bitmapToWorldScale + offsetY;
      let mass = 0.80;
      if (jm.id === "PELVIS") mass = 2.8;
      else if (jm.id === "NECK") mass = 2.0;
      else if (jm.id === "HEAD") mass = 1.5;
      else if (jm.id.includes("SHOULDER")) mass = 1.4;
      else if (jm.id.includes("KNEE")) mass = 1.3;
      else if (jm.id.includes("ELBOW")) mass = 0.95;
      this.particles[jm.id] = { id: jm.id, x: wx, y: wy, oldX: wx, oldY: wy, mass, radius: 14 };
    }
    this.buildConstraintsAndMetrics();
  }

  buildConstraintsAndMetrics() {
    this.constraints = [];
    const d = (a, b) => Math.max(10, dist2(this.particles[a], this.particles[b]));

    for (const [a, b] of SKELETON_BONES) {
      this.constraints.push({ a, b, rest: d(a, b), stiffness: 0.98 });
    }
    this.constraints.push({ a: "LEFT_SHOULDER", b: "RIGHT_SHOULDER", rest: d("LEFT_SHOULDER", "RIGHT_SHOULDER"), stiffness: 0.95 });
    this.constraints.push({ a: "LEFT_SHOULDER", b: "PELVIS", rest: d("LEFT_SHOULDER", "PELVIS"), stiffness: 0.94 });
    this.constraints.push({ a: "RIGHT_SHOULDER", b: "PELVIS", rest: d("RIGHT_SHOULDER", "PELVIS"), stiffness: 0.94 });
    this.constraints.push({ a: "HEAD", b: "LEFT_SHOULDER", rest: d("HEAD", "LEFT_SHOULDER"), stiffness: 0.25 });
    this.constraints.push({ a: "HEAD", b: "RIGHT_SHOULDER", rest: d("HEAD", "RIGHT_SHOULDER"), stiffness: 0.25 });

    const pNeck = this.particles.NECK, pLSh = this.particles.LEFT_SHOULDER, pRSh = this.particles.RIGHT_SHOULDER;
    const headLen = d("HEAD", "NECK");
    const torsoLen = d("NECK", "PELVIS");
    const shoulderHalfW = d("LEFT_SHOULDER", "RIGHT_SHOULDER") * 0.5;
    const shoulderDrop = clamp(((pLSh.y + pRSh.y) * 0.5) - pNeck.y, -10, torsoLen * 0.35);
    const upperArmLen = (d("LEFT_SHOULDER", "LEFT_ELBOW") + d("RIGHT_SHOULDER", "RIGHT_ELBOW")) * 0.5;
    const forearmLen = (d("LEFT_ELBOW", "LEFT_HAND") + d("RIGHT_ELBOW", "RIGHT_HAND")) * 0.5;
    const thighLen = (d("PELVIS", "LEFT_KNEE") + d("PELVIS", "RIGHT_KNEE")) * 0.5;
    const shinLen = (d("LEFT_KNEE", "LEFT_FOOT") + d("RIGHT_KNEE", "RIGHT_FOOT")) * 0.5;

    this.particles.HEAD.radius = clamp(headLen * 0.82, 16, 62);
    this.particles.NECK.radius = clamp(shoulderHalfW * 0.34, 10, 34);
    this.particles.LEFT_SHOULDER.radius = clamp(shoulderHalfW * 0.42, 12, 38);
    this.particles.RIGHT_SHOULDER.radius = clamp(shoulderHalfW * 0.42, 12, 38);
    this.particles.PELVIS.radius = clamp(shoulderHalfW * 0.52, 16, 46);
    this.particles.LEFT_ELBOW.radius = clamp(upperArmLen * 0.18, 8, 22);
    this.particles.RIGHT_ELBOW.radius = clamp(upperArmLen * 0.18, 8, 22);
    this.particles.LEFT_HAND.radius = clamp(forearmLen * 0.24, 10, 26);
    this.particles.RIGHT_HAND.radius = clamp(forearmLen * 0.24, 10, 26);
    this.particles.LEFT_KNEE.radius = clamp(thighLen * 0.18, 10, 26);
    this.particles.RIGHT_KNEE.radius = clamp(thighLen * 0.18, 10, 26);
    this.particles.LEFT_FOOT.radius = clamp(shinLen * 0.42, 16, 52);
    this.particles.RIGHT_FOOT.radius = clamp(shinLen * 0.42, 16, 52);

    this.metrics = { headLen, torsoLen, shoulderHalfW, shoulderDrop, upperArmLen, forearmLen, thighLen, shinLen, hipHalfW: shoulderHalfW * 0.54 };
  }

  step(dtSec, opts) {
    if (!this.isInitialized()) return;
    this.lastImpactStrength = 0;
    const timeScale = opts.slowMotion ? 0.25 : 1.0;
    const dt = clamp(dtSec * timeScale, 0.002, 0.030);
    if (opts.isPlaying) this.simTimeSec += dt * opts.speed;

    const styleObj = ANIMATION_STYLES.find(s => s.id === opts.styleId) || ANIMATION_STYLES[0];
    const zeroG = opts.styleId === "ZERO_GRAVITY";
    const isCustomStatic = opts.styleId === "CUSTOM_LOOP" && (opts.isPoseCapture || !opts.isPlaying || opts.customKeyframes.length < 2);

    const baseG = 1420 * opts.gravity;
    const gx = (zeroG || isCustomStatic) ? Math.sin(this.simTimeSec * 0.8) * 26 : 0;
    const gy = zeroG ? Math.cos(this.simTimeSec * 0.65) * 22 : (isCustomStatic ? 0 : (styleObj.purePhysics ? baseG : baseG * 0.22));
    const damping = isCustomStatic ? 0.72 : (zeroG ? 0.991 : (styleObj.purePhysics ? 0.992 : 0.88));

    const dtSq = dt * dt;
    const maxVel = 52;
    for (const p of Object.values(this.particles)) {
      if (this.pinnedJoints.has(p.id) && p.id !== this.grabbedJoint) {
        const anchor = this.pinnedJoints.get(p.id);
        p.x = anchor.x; p.y = anchor.y;
        p.oldX = anchor.x; p.oldY = anchor.y;
        continue;
      }
      const vx = clamp((p.x - p.oldX) * damping, -maxVel, maxVel);
      const vy = clamp((p.y - p.oldY) * damping, -maxVel, maxVel);
      p.oldX = p.x; p.oldY = p.y;
      p.x += vx + gx * dtSq;
      p.y += vy + gy * dtSq;
    }

    if (!styleObj.purePhysics && !isCustomStatic && this.metrics) {
      const target = PresetPoseSolver.solveTargetPose(
        opts.styleId,
        this.simTimeSec,
        this.stageWidth,
        this.stageHeight,
        this.metrics,
        opts.customKeyframes,
        this.horizontalOffsetFrac
      );
      const pull = opts.styleId === "ROBOT_POP" ? 0.42 : (opts.styleId === "IDLE_STAND" ? 0.34 : 0.28);
      for (const [id, pt] of Object.entries(target)) {
        if (id === this.grabbedJoint || this.pinnedJoints.has(id)) continue;
        const p = this.particles[id];
        p.x += (pt.x - p.x) * pull;
        p.y += (pt.y - p.y) * pull;
      }
    }

    if (this.grabbedJoint && this.pointerTarget) {
      const gp = this.particles[this.grabbedJoint];
      const follow = isCustomStatic ? 0.95 : 0.70;
      gp.x += (this.pointerTarget.x - gp.x) * follow;
      gp.y += (this.pointerTarget.y - gp.y) * follow;
      if (this.pinnedJoints.has(this.grabbedJoint)) {
        this.pinnedJoints.set(this.grabbedJoint, { x: gp.x, y: gp.y });
      }
    }

    const marginX = this.stageWidth * 0.03;
    const topMargin = this.stageHeight * 0.045;
    const floorY = this.stageHeight * 0.90;
    const bounce = clamp(opts.bounciness, 0.05, 0.82);
    const enforceLimits = styleObj.purePhysics && !isCustomStatic;

    for (let iter = 0; iter < 8; iter++) {
      for (const c of this.constraints) {
        const pa = this.particles[c.a], pb = this.particles[c.b];
        const dx = pb.x - pa.x, dy = pb.y - pa.y;
        const dist = Math.max(0.0001, Math.hypot(dx, dy));
        const diff = ((dist - c.rest) / dist) * c.stiffness;
        const pinA = this.pinnedJoints.has(c.a) && c.a !== this.grabbedJoint;
        const pinB = this.pinnedJoints.has(c.b) && c.b !== this.grabbedJoint;
        const invA = pinA ? 0.0 : ((c.a === this.grabbedJoint && isCustomStatic) ? 0.05 : 1 / pa.mass);
        const invB = pinB ? 0.0 : ((c.b === this.grabbedJoint && isCustomStatic) ? 0.05 : 1 / pb.mass);
        const tot = invA + invB;
        if (tot < 1e-5) continue;
        pa.x += dx * diff * (invA / tot);
        pa.y += dy * diff * (invA / tot);
        pb.x -= dx * diff * (invB / tot);
        pb.y -= dy * diff * (invB / tot);
      }

      if (enforceLimits && iter % 2 === 0) {
        this.enforceAnatomicalLimits();
      }

      for (const p of Object.values(this.particles)) {
        if (this.pinnedJoints.has(p.id) && p.id !== this.grabbedJoint) {
          const anchor = this.pinnedJoints.get(p.id);
          p.x = anchor.x; p.y = anchor.y;
          continue;
        }
        const vx = p.x - p.oldX, vy = p.y - p.oldY;
        const minX = marginX + p.radius * 0.7;
        const maxX = Math.max(this.stageWidth * 0.6, this.stageWidth - 72 - marginX) - p.radius * 0.7;
        const minY = topMargin + p.radius;
        const maxY = floorY - p.radius;
        if (p.x < minX) {
          p.x = minX; p.oldX = p.x + vx * bounce;
          if (Math.abs(vx) > 9) this.lastImpactStrength = Math.max(this.lastImpactStrength, Math.abs(vx) / 24);
        } else if (p.x > maxX) {
          p.x = maxX; p.oldX = p.x + vx * bounce;
          if (Math.abs(vx) > 9) this.lastImpactStrength = Math.max(this.lastImpactStrength, Math.abs(vx) / 24);
        }
        if (p.y < minY) { p.y = minY; p.oldY = p.y + vy * bounce; }
        else if (p.y > maxY) {
          p.y = maxY;
          p.oldY = p.y + vy * bounce;
          p.oldX = p.x - vx * 0.80;
          if (vy > 10) this.lastImpactStrength = Math.max(this.lastImpactStrength, vy / 24);
        }
      }
    }

    // Record motion trails for hands & feet
    for (const id of ["LEFT_HAND", "RIGHT_HAND", "LEFT_FOOT", "RIGHT_FOOT"]) {
      const p = this.particles[id];
      if (!p) continue;
      const arr = this.trails[id];
      arr.push({ x: p.x, y: p.y });
      if (arr.length > 14) arr.shift();
    }
  }

  enforceHinge(parent, pivot, child, minRad, maxRad, stiffness) {
    const refAng = Math.atan2(pivot.y - parent.y, pivot.x - parent.x);
    const chAng = Math.atan2(child.y - pivot.y, child.x - pivot.x);
    let rel = chAng - refAng;
    while (rel > Math.PI) rel -= Math.PI * 2;
    while (rel < -Math.PI) rel += Math.PI * 2;
    if (rel < minRad || rel > maxRad) {
      const targetAng = refAng + clamp(rel, minRad, maxRad);
      const len = Math.max(8, dist2(child, pivot));
      child.x += (pivot.x + Math.cos(targetAng) * len - child.x) * stiffness;
      child.y += (pivot.y + Math.sin(targetAng) * len - child.y) * stiffness;
    }
  }

  enforceAnatomicalLimits() {
    const P = this.particles;
    this.enforceHinge(P.PELVIS, P.NECK, P.HEAD, -0.85, 0.85, 0.38);
    this.enforceHinge(P.LEFT_SHOULDER, P.LEFT_ELBOW, P.LEFT_HAND, -2.35, 0.35, 0.32);
    this.enforceHinge(P.RIGHT_SHOULDER, P.RIGHT_ELBOW, P.RIGHT_HAND, -0.35, 2.35, 0.32);
    this.enforceHinge(P.PELVIS, P.LEFT_KNEE, P.LEFT_FOOT, -2.25, 0.65, 0.28);
    this.enforceHinge(P.PELVIS, P.RIGHT_KNEE, P.RIGHT_FOOT, -0.65, 2.25, 0.28);

    const minSep = (this.metrics ? this.metrics.hipHalfW : 28) * 1.15;
    const dx = P.RIGHT_KNEE.x - P.LEFT_KNEE.x, dy = P.RIGHT_KNEE.y - P.LEFT_KNEE.y;
    const dist = Math.max(0.01, Math.hypot(dx, dy));
    if (dist < minSep) {
      const push = (minSep - dist) * 0.16;
      P.LEFT_KNEE.x -= (dx / dist) * push; P.LEFT_KNEE.y -= (dy / dist) * push;
      P.RIGHT_KNEE.x += (dx / dist) * push; P.RIGHT_KNEE.y += (dy / dist) * push;
    }
  }

  grabNearest(x, y, maxR = 130) {
    let best = null, bestD = maxR;
    for (const p of Object.values(this.particles)) {
      const d = Math.hypot(p.x - x, p.y - y);
      if (d < bestD) { bestD = d; best = p.id; }
    }
    this.grabbedJoint = best;
    this.pointerTarget = best ? { x, y } : null;
    return best;
  }

  drag(x, y) {
    if (this.grabbedJoint) {
      this.pointerTarget = {
        x: clamp(x, this.stageWidth * 0.03, this.stageWidth * 0.97),
        y: clamp(y, this.stageHeight * 0.04, this.stageHeight * 0.93)
      };
    }
  }

  release() {
    this.grabbedJoint = null;
    this.pointerTarget = null;
  }

  jump() {
    const sway = (Math.random() - 0.5) * 12;
    for (const p of Object.values(this.particles)) {
      p.oldY = p.y + 26 * (0.9 + Math.random() * 0.22);
      p.oldX = p.x - sway;
    }
  }

  tumble() {
    const dir = Math.random() > 0.5 ? 1 : -1;
    for (const p of Object.values(this.particles)) {
      let spin = (Math.random() - 0.5) * 14;
      if (p.id === "HEAD" || p.id.includes("HAND")) spin = 22 * dir;
      else if (p.id.includes("FOOT")) spin = -18 * dir;
      p.oldX = p.x - spin;
      p.oldY = p.y + (14 + Math.random() * 12);
    }
  }

  gentleRelease() {
    const sway = Math.random() > 0.5 ? 4.5 : -4.5;
    for (const p of Object.values(this.particles)) {
      const f = (p.id === "HEAD" || p.id === "NECK") ? 1.3 : 0.7;
      p.oldX = p.x - sway * f;
      p.oldY = p.y - 2.5;
    }
  }

  resetPose() {
    if (!this.lastRig) return;
    this.simTimeSec = 0;
    this.pinnedJoints.clear();
    this.configure(this.lastRig, this.lastBmpW, this.lastBmpH, this.stageWidth, this.stageHeight, true, this.horizontalOffsetFrac);
  }

  togglePinNearest(x, y, maxR = 110) {
    let best = null, bestD = maxR;
    for (const p of Object.values(this.particles)) {
      const d = Math.hypot(p.x - x, p.y - y);
      if (d < bestD) { bestD = d; best = p; }
    }
    if (!best) return null;
    if (this.pinnedJoints.has(best.id)) {
      this.pinnedJoints.delete(best.id);
      return { id: best.id, pinned: false };
    }
    this.pinnedJoints.set(best.id, { x: best.x, y: best.y });
    return { id: best.id, pinned: true };
  }

  clearPins() {
    this.pinnedJoints.clear();
  }

  applyRadialForce(cx, cy, strength, radius = 340) {
    for (const p of Object.values(this.particles)) {
      if (this.pinnedJoints.has(p.id)) continue;
      const dx = p.x - cx, dy = p.y - cy;
      const dist = Math.max(18, Math.hypot(dx, dy));
      if (dist > radius) continue;
      const falloff = 1 - dist / radius;
      const imp = (strength * falloff) * 0.016;
      p.oldX -= (dx / dist) * imp;
      p.oldY -= (dy / dist) * imp;
    }
  }

  applyDirectionalWind(fx, fy) {
    for (const p of Object.values(this.particles)) {
      if (this.pinnedJoints.has(p.id)) continue;
      p.oldX -= fx * 0.014;
      p.oldY -= fy * 0.014;
    }
  }

  collideTrampoline(cx, y, w, launchVel) {
    let launched = false;
    const halfW = w * 0.52;
    for (const p of Object.values(this.particles)) {
      if (Math.abs(p.x - cx) <= halfW && p.y + p.radius >= y - 6 && p.y - p.radius <= y + 18) {
        const vy = p.y - p.oldY;
        if (vy >= -2) {
          p.y = y - p.radius - 2;
          p.oldY = p.y + launchVel;
          launched = true;
        }
      }
    }
    return launched;
  }

  collideRotatingBar(cx, cy, halfLen, angle, omega) {
    const ux = Math.cos(angle), uy = Math.sin(angle);
    let hitPt = null;
    for (const p of Object.values(this.particles)) {
      const rx = p.x - cx, ry = p.y - cy;
      const proj = clamp(rx * ux + ry * uy, -halfLen, halfLen);
      const qx = cx + proj * ux, qy = cy + proj * uy;
      const dx = p.x - qx, dy = p.y - qy;
      const d = Math.hypot(dx, dy);
      const minD = p.radius + 9;
      if (d < minD && d > 0.01) {
        const nx = dx / d, ny = dy / d;
        p.x = qx + nx * minD;
        p.y = qy + ny * minD;
        const tx = -uy * omega * proj * 0.025;
        const ty = ux * omega * proj * 0.025;
        p.oldX = p.x - (nx * 9 + tx);
        p.oldY = p.y - (ny * 9 + ty);
        hitPt = { x: qx, y: qy };
      }
    }
    return hitPt;
  }

  collideCircleProp(cx, cy, r, bounceMul = 1.2) {
    let hit = null;
    for (const p of Object.values(this.particles)) {
      const dx = p.x - cx, dy = p.y - cy;
      const d = Math.hypot(dx, dy);
      const minD = p.radius + r;
      if (d < minD && d > 0.01) {
        const nx = dx / d, ny = dy / d;
        const overlap = minD - d;
        p.x += nx * overlap;
        p.y += ny * overlap;
        p.oldX = p.x - nx * 8 * bounceMul;
        p.oldY = p.y - ny * 8 * bounceMul;
        hit = { pushX: -nx, pushY: -ny };
      }
    }
    return hit;
  }

  collideBoxProp(bx, by, bw, bh) {
    for (const p of Object.values(this.particles)) {
      const qx = clamp(p.x, bx, bx + bw);
      const qy = clamp(p.y, by, by + bh);
      const dx = p.x - qx, dy = p.y - qy;
      const d = Math.hypot(dx, dy);
      if (d < p.radius && d > 0.01) {
        const nx = dx / d, ny = dy / d;
        p.x = qx + nx * p.radius;
        p.y = qy + ny * p.radius;
        if (ny < -0.5) p.oldY = p.y + 1.5;
      }
    }
  }

  collideWithOther(other) {
    if (!other || !other.isInitialized()) return;
    const keys = ["HEAD", "NECK", "PELVIS", "LEFT_SHOULDER", "RIGHT_SHOULDER", "LEFT_KNEE", "RIGHT_KNEE"];
    for (const ka of keys) {
      const pa = this.particles[ka];
      if (!pa) continue;
      for (const kb of keys) {
        const pb = other.particles[kb];
        if (!pb) continue;
        const dx = pb.x - pa.x, dy = pb.y - pa.y;
        const d = Math.hypot(dx, dy);
        const minD = (pa.radius + pb.radius) * 0.72;
        if (d < minD && d > 0.01) {
          const push = (minD - d) * 0.35;
          const nx = dx / d, ny = dy / d;
          if (!this.pinnedJoints.has(ka)) { pa.x -= nx * push; pa.y -= ny * push; }
          if (!other.pinnedJoints.has(kb)) { pb.x += nx * push; pb.y += ny * push; }
        }
      }
    }
  }

  captureNormalizedOffsets() {
    const pelvis = this.particles.PELVIS;
    if (!pelvis) return {};
    const scale = Math.max(30, this.metrics ? this.metrics.torsoLen : 120);
    const out = {};
    for (const [id, p] of Object.entries(this.particles)) {
      out[id] = { x: (p.x - pelvis.x) / scale, y: (p.y - pelvis.y) / scale };
    }
    return out;
  }
}

const StageRenderer = {
  drawBackdrop(ctx, w, h, themeId) {
    const floorY = h * 0.90;
    if (themeId === "STUDIO_DARK") {
      const grad = ctx.createRadialGradient(w * 0.5, h * 0.36, 10, w * 0.5, h * 0.36, Math.max(w, h) * 0.78);
      grad.addColorStop(0, "#222a3e");
      grad.addColorStop(0.58, "#10141f");
      grad.addColorStop(1, "#0a0c12");
      ctx.fillStyle = grad;
      ctx.fillRect(0, 0, w, h);

      ctx.strokeStyle = "rgba(154,164,186,0.10)";
      ctx.lineWidth = 1;
      const step = Math.min(w, h) / 10;
      ctx.beginPath();
      for (let x = step; x < w; x += step) { ctx.moveTo(x, 0); ctx.lineTo(x, floorY); }
      for (let y = step; y < floorY; y += step) { ctx.moveTo(0, y); ctx.lineTo(w, y); }
      ctx.stroke();
      this.drawFloorLine(ctx, w, floorY, "rgba(255,107,53,0.45)");
    } else if (themeId === "NEON_GRID") {
      const grad = ctx.createLinearGradient(0, 0, 0, h);
      grad.addColorStop(0, "#0a0e1c");
      grad.addColorStop(0.68, "#12162e");
      grad.addColorStop(1, "#0a2026");
      ctx.fillStyle = grad;
      ctx.fillRect(0, 0, w, h);

      ctx.strokeStyle = "rgba(45,212,191,0.24)";
      ctx.lineWidth = 1.5;
      const vpX = w * 0.5;
      ctx.beginPath();
      for (let i = -6; i <= 6; i++) {
        ctx.moveTo(vpX + i * w * 0.04, floorY);
        ctx.lineTo(vpX + i * w * 0.18, h);
      }
      for (let r = 1; r <= 4; r++) {
        const t = r / 4;
        const y = floorY + (h - floorY) * (t * t);
        ctx.moveTo(0, y); ctx.lineTo(w, y);
      }
      ctx.stroke();
      this.drawFloorLine(ctx, w, floorY, "rgba(45,212,191,0.8)");
    } else if (themeId === "SUNSET_STAGE") {
      const grad = ctx.createLinearGradient(0, 0, 0, h);
      grad.addColorStop(0, "#221124");
      grad.addColorStop(0.65, "#562130");
      grad.addColorStop(1, "#1a0e18");
      ctx.fillStyle = grad;
      ctx.fillRect(0, 0, w, h);

      const spot = ctx.createRadialGradient(w * 0.5, h * 0.22, 10, w * 0.5, h * 0.22, Math.max(w, h) * 0.65);
      spot.addColorStop(0, "rgba(255,145,77,0.36)");
      spot.addColorStop(1, "rgba(255,145,77,0)");
      ctx.fillStyle = spot;
      ctx.fillRect(0, 0, w, h);
      this.drawFloorLine(ctx, w, floorY, "rgba(251,191,36,0.65)");
    } else {
      const grad = ctx.createRadialGradient(w * 0.35, h * 0.28, 10, w * 0.35, h * 0.28, Math.max(w, h) * 0.85);
      grad.addColorStop(0, "#161e3a");
      grad.addColorStop(0.55, "#0a0c18");
      grad.addColorStop(1, "#05060c");
      ctx.fillStyle = grad;
      ctx.fillRect(0, 0, w, h);

      for (let i = 0; i < 56; i++) {
        const fx = ((Math.sin(i * 12.9898) * 43758.545) % 1 + 1) % 1;
        const fy = ((Math.cos(i * 78.233) * 24634.634) % 1 + 1) % 1;
        ctx.fillStyle = i % 7 === 0 ? "rgba(45,212,191,0.75)" : "rgba(240,245,255,0.6)";
        ctx.beginPath();
        ctx.arc(fx * w, fy * h, 1.3 + (i % 3) * 0.9, 0, Math.PI * 2);
        ctx.fill();
      }
    }
  },

  drawFloorLine(ctx, w, floorY, color) {
    const grad = ctx.createLinearGradient(0, floorY, w, floorY);
    grad.addColorStop(0, "transparent");
    grad.addColorStop(0.5, color);
    grad.addColorStop(1, "transparent");
    ctx.strokeStyle = grad;
    ctx.lineWidth = 2.5;
    ctx.beginPath();
    ctx.moveTo(0, floorY);
    ctx.lineTo(w, floorY);
    ctx.stroke();
  },

  drawSinglePuppet(ctx, w, h, puppet, showSkeleton, showTrails) {
    const { assets, engine, outfit, accessories, trailColor } = puppet;
    if (!assets || !engine || !engine.isInitialized()) return;

    const J = engine.particles;
    const scale = engine.bitmapToWorldScale;
    const floorY = h * 0.90;

    // Motion trails behind puppet
    if (showTrails && typeof StageExtrasRenderer !== "undefined") {
      StageExtrasRenderer.drawTrails(ctx, engine, trailColor || "#2DD4BF");
    }

    // Ground shadow
    const pelvis = J.PELVIS;
    const alt = Math.max(0, floorY - pelvis.y);
    const shScale = clamp(1 - alt / (h * 0.95), 0.35, 1.05);
    const rx = Math.max(12, w * 0.14 * shScale);
    const ry = Math.max(6, h * 0.020 * shScale);
    ctx.save();
    ctx.translate(pelvis.x, floorY + 3);
    ctx.scale(1, ry / rx);
    const shGrad = ctx.createRadialGradient(0, 0, 1, 0, 0, rx);
    shGrad.addColorStop(0, `rgba(0,0,0,${(0.5 * shScale).toFixed(2)})`);
    shGrad.addColorStop(1, "rgba(0,0,0,0)");
    ctx.fillStyle = shGrad;
    ctx.beginPath();
    ctx.arc(0, 0, rx, 0, Math.PI * 2);
    ctx.fill();
    ctx.restore();

    // Back accessories (cape, neon wings)
    if (typeof StageExtrasRenderer !== "undefined") {
      StageExtrasRenderer.drawPuppetAccessoriesBack(ctx, J, accessories);
    }

    const neck = J.NECK, lSh = J.LEFT_SHOULDER, rSh = J.RIGHT_SHOULDER;
    const tLen = Math.max(1, dist2(neck, pelvis));
    const tDirX = (pelvis.x - neck.x) / tLen, tDirY = (pelvis.y - neck.y) / tLen;
    const lHip = { x: pelvis.x + (lSh.x - rSh.x) * 0.27 + tDirX * tLen * 0.055, y: pelvis.y + (lSh.y - rSh.y) * 0.27 + tDirY * tLen * 0.055 };
    const rHip = { x: pelvis.x + (rSh.x - lSh.x) * 0.27 + tDirX * tLen * 0.055, y: pelvis.y + (rSh.y - lSh.y) * 0.27 + tDirY * tLen * 0.055 };

    const mapEnds = {
      HEAD: [neck, J.HEAD],
      TORSO: [neck, pelvis],
      LEFT_UPPER_ARM: [lSh, J.LEFT_ELBOW],
      RIGHT_UPPER_ARM: [rSh, J.RIGHT_ELBOW],
      LEFT_FOREARM: [J.LEFT_ELBOW, J.LEFT_HAND],
      RIGHT_FOREARM: [J.RIGHT_ELBOW, J.RIGHT_HAND],
      LEFT_THIGH: [lHip, J.LEFT_KNEE],
      RIGHT_THIGH: [rHip, J.RIGHT_KNEE],
      LEFT_SHIN: [J.LEFT_KNEE, J.LEFT_FOOT],
      RIGHT_SHIN: [J.RIGHT_KNEE, J.RIGHT_FOOT]
    };

    const drawPart = (partId) => {
      const part = assets.parts[partId];
      if (!part) return;
      const [start, end] = mapEnds[partId];
      const liveLen = dist2(start, end);
      const ang = Math.atan2(end.y - start.y, end.x - start.x);
      const sx = clamp(liveLen / Math.max(8, part.restLengthPx), scale * 0.84, scale * 1.18);

      ctx.save();
      ctx.translate(start.x, start.y);
      ctx.rotate(ang);
      ctx.scale(sx, scale);
      ctx.drawImage(part.canvas, -part.pivotX, -part.pivotY);
      ctx.restore();
    };

    // Draw all body limbs except HEAD first
    for (const partId of PART_DRAW_ORDER) {
      if (partId !== "HEAD") drawPart(partId);
    }

    // Draw instant 1-tap articulated 2D Outfit / Costume overlay cleanly below the head
    if (outfit && typeof WardrobeRenderer !== "undefined") {
      WardrobeRenderer.drawOutfit(ctx, J, outfit);
    }

    // Draw HEAD last so the person's real face & hair stay 100% intact and on top of collars
    drawPart("HEAD");

    // Front accessories (sunglasses, gold crown)
    if (typeof StageExtrasRenderer !== "undefined") {
      StageExtrasRenderer.drawPuppetAccessoriesFront(ctx, J, accessories);
      StageExtrasRenderer.drawMarionettePins(ctx, engine);
    }

    if (showSkeleton) {
      ctx.strokeStyle = "rgba(45,212,191,0.86)";
      ctx.lineWidth = 3.5;
      ctx.lineCap = "round";
      ctx.beginPath();
      for (const [a, b] of SKELETON_BONES) {
        ctx.moveTo(J[a].x, J[a].y);
        ctx.lineTo(J[b].x, J[b].y);
      }
      ctx.stroke();

      for (const p of Object.values(J)) {
        const r = p.id === engine.grabbedJoint ? 9 : 6;
        ctx.fillStyle = "#ff6b35";
        ctx.strokeStyle = "#ffffff";
        ctx.lineWidth = 2;
        ctx.beginPath();
        ctx.arc(p.x, p.y, r, 0, Math.PI * 2);
        ctx.fill();
        ctx.stroke();
      }
    }

    if (engine.grabbedJoint && engine.pointerTarget) {
      const anchor = J[engine.grabbedJoint];
      const pt = engine.pointerTarget;
      ctx.strokeStyle = "rgba(45,212,191,0.92)";
      ctx.lineWidth = 3.5;
      ctx.beginPath();
      ctx.moveTo(anchor.x, anchor.y);
      ctx.lineTo(pt.x, pt.y);
      ctx.stroke();

      ctx.fillStyle = "rgba(45,212,191,0.28)";
      ctx.beginPath();
      ctx.arc(pt.x, pt.y, 18, 0, Math.PI * 2);
      ctx.fill();
      ctx.strokeStyle = "#ffffff";
      ctx.lineWidth = 2;
      ctx.beginPath();
      ctx.arc(pt.x, pt.y, 6, 0, Math.PI * 2);
      ctx.stroke();
    }
  },

  drawStage(ctx, w, h, themeId, puppets, extras = {}) {
    this.drawBackdrop(ctx, w, h, themeId);

    if (typeof StageExtrasRenderer !== "undefined") {
      if (extras.beatEnergy) StageExtrasRenderer.drawBeatPulse(ctx, w, h, extras.beatEnergy);
      if (extras.miniGame) StageExtrasRenderer.drawMiniGameWorld(ctx, extras.miniGame);
      if (extras.propsEngine) StageExtrasRenderer.drawProps(ctx, extras.propsEngine);
    }

    for (const puppet of puppets) {
      this.drawSinglePuppet(ctx, w, h, puppet, !!extras.showSkeleton, !!extras.showTrails);
    }

    if (typeof StageExtrasRenderer !== "undefined" && extras.propsEngine) {
      StageExtrasRenderer.drawComicBursts(ctx, extras.propsEngine);
    }
  }
};

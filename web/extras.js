// KuklaLab Web Extras — Interactive Props, Mini-Games, Force Tools, Joint Accessories, Web Audio SFX & Pose Library

const FORCE_TOOLS = [
  { id: "GRAB", title: "Tut & Fırlat", short: "Tut", icon: "✋" },
  { id: "PIN", title: "İğnele", short: "İğne", icon: "📌" },
  { id: "WIND", title: "Rüzgar", short: "Rüzgar", icon: "💨" },
  { id: "BLACK_HOLE", title: "Kara Delik", short: "Çekim", icon: "🌀" },
  { id: "SHOCKWAVE", title: "Şok Dalgası", short: "Şok", icon: "💥" }
];

const STAGE_PROP_TYPES = [
  { id: "TRAMPOLINE", title: "Trambolin", icon: "🟧" },
  { id: "SPINNER", title: "Dönen Çubuk", icon: "⚙️" },
  { id: "BOUNCY_BALL", title: "Zıplayan Top", icon: "🟢" },
  { id: "CRATE", title: "Kutu", icon: "📦" },
  { id: "PENDULUM", title: "Sarkaç", icon: "⛓️" }
];

const JOINT_ACCESSORIES = [
  { id: "SUNGLASSES", title: "Gözlük", icon: "🕶️" },
  { id: "CROWN", title: "Taç", icon: "👑" },
  { id: "WINGS", title: "Neon Kanat", icon: "🦋" },
  { id: "CAPE", title: "Pelerin", icon: "🦸" }
];

const MINI_GAME_MODES = [
  { id: "TARGET_FLING", title: "Hedef Atışı", subtitle: "Kuklayı fırlatıp parlak hedefleri vur", icon: "🎯" },
  { id: "AIR_FLIP", title: "Takla Ustası", subtitle: "Havada tam tur döndürerek puan topla", icon: "🔄" },
  { id: "BALANCE_CHALLENGE", title: "Denge Testi", subtitle: "Kuklayı rüzgar dalgalarına karşı ayakta tut", icon: "⚖️" }
];

const EASING_MODES = [
  { id: "SMOOTH", title: "Akıcı" },
  { id: "LINEAR", title: "Doğrusal" },
  { id: "BOUNCE", title: "Yaylı" }
];

// Synthesized Web Audio API SFX Engine (zero external files)
class StudioAudioEngine {
  constructor() {
    this.ctx = null;
    this.muted = false;
    this.lastImpactMs = 0;
  }

  ensureCtx() {
    if (this.muted) return null;
    if (!this.ctx) {
      const AC = window.AudioContext || window.webkitAudioContext;
      if (!AC) return null;
      this.ctx = new AC();
    }
    if (this.ctx.state === "suspended") {
      this.ctx.resume().catch(() => {});
    }
    return this.ctx;
  }

  playTone(freqStart, freqEnd, durSec, type = "sine", gainPeak = 0.14) {
    const ctx = this.ensureCtx();
    if (!ctx) return;
    const now = ctx.currentTime;
    const osc = ctx.createOscillator();
    const gain = ctx.createGain();
    osc.type = type;
    osc.frequency.setValueAtTime(freqStart, now);
    osc.frequency.exponentialRampToValueAtTime(Math.max(30, freqEnd), now + durSec);
    gain.gain.setValueAtTime(0.0001, now);
    gain.gain.linearRampToValueAtTime(gainPeak, now + 0.01);
    gain.gain.exponentialRampToValueAtTime(0.0001, now + durSec);
    osc.connect(gain);
    gain.connect(ctx.destination);
    osc.start(now);
    osc.stop(now + durSec + 0.02);
  }

  playBounce() { this.playTone(170, 520, 0.18, "triangle", 0.16); }
  playPop() { this.playTone(420, 860, 0.09, "sine", 0.12); }
  playWhoosh() { this.playTone(300, 110, 0.16, "sawtooth", 0.09); }
  playScore() {
    this.playTone(587, 880, 0.12, "triangle", 0.14);
    setTimeout(() => this.playTone(880, 1175, 0.15, "triangle", 0.14), 80);
  }
  playBeatKick() { this.playTone(130, 46, 0.11, "sine", 0.18); }
  playImpact(strength = 1) {
    const now = performance.now();
    if (now - this.lastImpactMs < 110) return;
    this.lastImpactMs = now;
    const g = clamp(0.06 + strength * 0.08, 0.06, 0.18);
    this.playTone(150, 52, 0.12, "triangle", g);
  }
}

// LocalStorage Pose Library Store
const PoseLibraryStore = {
  KEY: "kuklalab_web_pose_packs_v1",

  loadAll() {
    try {
      const raw = localStorage.getItem(this.KEY);
      const parsed = raw ? JSON.parse(raw) : [];
      return Array.isArray(parsed) ? parsed : [];
    } catch {
      return [];
    }
  },

  savePack(name, keyframes) {
    const clean = (name || "").trim() || `Sekans ${new Date().toLocaleTimeString("tr-TR", { hour: "2-digit", minute: "2-digit" })}`;
    const list = this.loadAll();
    const pack = {
      id: "pack_" + Date.now(),
      name: clean,
      savedAt: Date.now(),
      keyframes: JSON.parse(JSON.stringify(keyframes))
    };
    const next = [pack, ...list].slice(0, 16);
    try {
      localStorage.setItem(this.KEY, JSON.stringify(next));
    } catch { /* ignore */ }
    return next;
  },

  deletePack(id) {
    const next = this.loadAll().filter(p => p.id !== id);
    try {
      localStorage.setItem(this.KEY, JSON.stringify(next));
    } catch { /* ignore */ }
    return next;
  }
};

// Stage Props, Force Effects & Comic Bursts Engine
class StagePropsEngine {
  constructor() {
    this.props = [];
    this.bursts = [];
    this.shockwaves = [];
    this.activeForceField = null; // { type: "WIND"|"BLACK_HOLE", x, y }
    this.nextId = 1;
  }

  addProp(type, stageW, stageH) {
    const playW = Math.max(stageW * 0.65, stageW - 72);
    const floorY = stageH * 0.90;
    const id = this.nextId++;
    const jitter = ((id * 53) % 100 - 50) * 1.4;

    if (type === "TRAMPOLINE") {
      this.props.push({
        id, type,
        x: clamp(playW * 0.5 + jitter, 90, playW - 90),
        y: floorY - 12,
        w: 138,
        h: 18,
        compression: 0
      });
    } else if (type === "SPINNER") {
      this.props.push({
        id, type,
        x: clamp(playW * 0.5 + jitter, 110, playW - 110),
        y: stageH * 0.48,
        halfLen: 88,
        angle: 0,
        omega: 2.35
      });
    } else if (type === "BOUNCY_BALL") {
      this.props.push({
        id, type,
        x: clamp(playW * 0.35 + jitter, 60, playW - 60),
        y: stageH * 0.25,
        vx: (id % 2 === 0 ? 1 : -1) * 140,
        vy: 40,
        radius: 26
      });
    } else if (type === "CRATE") {
      this.props.push({
        id, type,
        x: clamp(playW * 0.65 + jitter, 70, playW - 70),
        y: floorY - 34,
        w: 68,
        h: 68
      });
    } else if (type === "PENDULUM") {
      this.props.push({
        id, type,
        anchorX: clamp(playW * 0.5 + jitter * 0.7, 100, playW - 100),
        anchorY: stageH * 0.09,
        len: Math.min(stageH * 0.36, 220),
        angle: 0.75,
        omega: 0,
        radius: 24,
        x: playW * 0.5,
        y: stageH * 0.4
      });
    }
    if (this.props.length > 8) this.props.shift();
  }

  clearAll() {
    this.props = [];
  }

  addBurst(x, y, text, color = "#FF6B35") {
    if (this.bursts.length > 10) this.bursts.shift();
    this.bursts.push({ x, y, text, color, age: 0, life: 0.72, rot: (Math.random() - 0.5) * 0.32 });
  }

  addShockwave(x, y, color = "#2DD4BF") {
    this.shockwaves.push({ x, y, color, radius: 14, maxRadius: 240, age: 0, life: 0.52 });
  }

  step(dt, stageW, stageH, engines, audio) {
    const playW = Math.max(stageW * 0.65, stageW - 72);
    const floorY = stageH * 0.90;

    // Update bursts & shockwaves
    for (let i = this.bursts.length - 1; i >= 0; i--) {
      const b = this.bursts[i];
      b.age += dt;
      b.y -= 28 * dt;
      if (b.age >= b.life) this.bursts.splice(i, 1);
    }
    for (let i = this.shockwaves.length - 1; i >= 0; i--) {
      const s = this.shockwaves[i];
      s.age += dt;
      s.radius = 14 + (s.maxRadius - 14) * smoothStep(s.age / s.life);
      if (s.age >= s.life) this.shockwaves.splice(i, 1);
    }

    // Apply continuous force field (WIND / BLACK_HOLE)
    if (this.activeForceField) {
      const f = this.activeForceField;
      for (const eng of engines) {
        if (!eng.isInitialized()) continue;
        if (f.type === "BLACK_HOLE") {
          eng.applyRadialForce(f.x, f.y, -2100 * dt, 380);
        } else if (f.type === "WIND") {
          const dirX = f.x < playW * 0.5 ? 1 : -1;
          eng.applyDirectionalWind(dirX * 1550 * dt, -260 * dt);
        }
      }
    }

    // Update each prop and collide with active ragdoll engines
    for (const prop of this.props) {
      if (prop.type === "TRAMPOLINE") {
        prop.compression = Math.max(0, prop.compression - dt * 5.2);
        prop.y = floorY - 12;
        for (const eng of engines) {
          if (!eng.isInitialized()) continue;
          const hit = eng.collideTrampoline(prop.x, prop.y, prop.w, 28);
          if (hit) {
            prop.compression = 1;
            this.addBurst(prop.x, prop.y - 28, "BOING!", "#FF6B35");
            if (audio) audio.playBounce();
          }
        }
      } else if (prop.type === "SPINNER") {
        prop.angle += prop.omega * dt;
        for (const eng of engines) {
          if (!eng.isInitialized()) continue;
          const hit = eng.collideRotatingBar(prop.x, prop.y, prop.halfLen, prop.angle, prop.omega);
          if (hit) {
            this.addBurst(hit.x, hit.y, "POW!", "#FBBF24");
            if (audio) audio.playImpact(0.8);
          }
        }
      } else if (prop.type === "BOUNCY_BALL") {
        prop.vy += 980 * dt;
        prop.x += prop.vx * dt;
        prop.y += prop.vy * dt;
        if (prop.x < prop.radius + 14) { prop.x = prop.radius + 14; prop.vx = Math.abs(prop.vx) * 0.92; }
        if (prop.x > playW - prop.radius - 14) { prop.x = playW - prop.radius - 14; prop.vx = -Math.abs(prop.vx) * 0.92; }
        if (prop.y > floorY - prop.radius) {
          prop.y = floorY - prop.radius;
          prop.vy = -Math.max(260, Math.abs(prop.vy) * 0.88);
          if (audio) audio.playBounce();
        }
        if (prop.y < prop.radius + 20) { prop.y = prop.radius + 20; prop.vy = Math.abs(prop.vy) * 0.8; }
        for (const eng of engines) {
          if (!eng.isInitialized()) continue;
          const hit = eng.collideCircleProp(prop.x, prop.y, prop.radius, 1.35);
          if (hit) {
            prop.vx += hit.pushX * 22;
            prop.vy += hit.pushY * 22;
            if (audio) audio.playImpact(0.6);
          }
        }
      } else if (prop.type === "CRATE") {
        prop.y = floorY - prop.h * 0.5;
        for (const eng of engines) {
          if (!eng.isInitialized()) continue;
          eng.collideBoxProp(prop.x - prop.w * 0.5, prop.y - prop.h * 0.5, prop.w, prop.h);
        }
      } else if (prop.type === "PENDULUM") {
        const gAcc = -(9.81 * 0.85) * Math.sin(prop.angle);
        prop.omega = (prop.omega + gAcc * dt) * 0.999;
        if (Math.abs(prop.omega) < 0.08 && Math.abs(prop.angle) < 0.1) prop.omega += 1.4;
        prop.angle += prop.omega * dt;
        prop.x = prop.anchorX + Math.sin(prop.angle) * prop.len;
        prop.y = prop.anchorY + Math.cos(prop.angle) * prop.len;
        for (const eng of engines) {
          if (!eng.isInitialized()) continue;
          const hit = eng.collideCircleProp(prop.x, prop.y, prop.radius, 1.75);
          if (hit) {
            this.addBurst(prop.x, prop.y - 20, "BAM!", "#2DD4BF");
            if (audio) audio.playImpact(1.0);
          }
        }
      }
    }
  }
}

// 3 Playable Mini-Games + LocalStorage High Scores
class MiniGameEngine {
  constructor() {
    this.SCORE_KEY = "kuklalab_web_highscores_v1";
    this.highScores = this.loadScores();
    this.mode = null; // null | "TARGET_FLING" | "AIR_FLIP" | "BALANCE_CHALLENGE"
    this.score = 0;
    this.combo = 0;
    this.target = null; // { x, y, r, pulse }
    this.prevTorsoAng = null;
    this.accumulatedSpin = 0;
    this.balanceTimer = 0;
    this.windWavePhase = 0;
  }

  loadScores() {
    try {
      const parsed = JSON.parse(localStorage.getItem(this.SCORE_KEY) || "{}");
      return {
        TARGET_FLING: parsed.TARGET_FLING || 0,
        AIR_FLIP: parsed.AIR_FLIP || 0,
        BALANCE_CHALLENGE: parsed.BALANCE_CHALLENGE || 0
      };
    } catch {
      return { TARGET_FLING: 0, AIR_FLIP: 0, BALANCE_CHALLENGE: 0 };
    }
  }

  saveScores() {
    try {
      localStorage.setItem(this.SCORE_KEY, JSON.stringify(this.highScores));
    } catch { /* ignore */ }
  }

  start(mode, stageW, stageH) {
    this.mode = mode;
    this.score = 0;
    this.combo = 0;
    this.prevTorsoAng = null;
    this.accumulatedSpin = 0;
    this.balanceTimer = 0;
    this.windWavePhase = 0;
    if (mode === "TARGET_FLING") {
      this.spawnTarget(stageW, stageH);
    } else {
      this.target = null;
    }
  }

  stop() {
    this.mode = null;
    this.target = null;
  }

  spawnTarget(stageW, stageH) {
    const playW = Math.max(stageW * 0.65, stageW - 72);
    this.target = {
      x: 90 + Math.random() * Math.max(120, playW - 180),
      y: stageH * (0.20 + Math.random() * 0.48),
      r: 34,
      pulse: 0
    };
  }

  addScore(pts) {
    this.score += pts;
    if (this.mode && this.score > (this.highScores[this.mode] || 0)) {
      this.highScores[this.mode] = this.score;
      this.saveScores();
    }
  }

  step(dt, stageW, stageH, engine, propsEngine, audio) {
    if (!this.mode || !engine || !engine.isInitialized()) return;
    const J = engine.particles;
    const floorY = stageH * 0.90;

    if (this.mode === "TARGET_FLING") {
      if (!this.target) this.spawnTarget(stageW, stageH);
      this.target.pulse += dt * 4.5;
      for (const p of Object.values(J)) {
        const d = Math.hypot(p.x - this.target.x, p.y - this.target.y);
        if (d < this.target.r + p.radius * 0.65) {
          this.combo++;
          const pts = 100 + Math.min(200, (this.combo - 1) * 25);
          this.addScore(pts);
          propsEngine.addBurst(this.target.x, this.target.y, `+${pts}`, "#2DD4BF");
          propsEngine.addShockwave(this.target.x, this.target.y, "#FBBF24");
          if (audio) audio.playScore();
          this.spawnTarget(stageW, stageH);
          break;
        }
      }
    } else if (this.mode === "AIR_FLIP") {
      const lowestY = Math.max(J.LEFT_FOOT.y, J.RIGHT_FOOT.y, J.PELVIS.y);
      const isAirborne = lowestY < floorY - 46;
      const ang = Math.atan2(J.NECK.y - J.PELVIS.y, J.NECK.x - J.PELVIS.x);
      if (isAirborne) {
        if (this.prevTorsoAng !== null) {
          let delta = ang - this.prevTorsoAng;
          while (delta > Math.PI) delta -= Math.PI * 2;
          while (delta < -Math.PI) delta += Math.PI * 2;
          this.accumulatedSpin += Math.abs(delta);
          if (this.accumulatedSpin >= Math.PI * 1.75) {
            this.accumulatedSpin -= Math.PI * 1.75;
            this.combo++;
            const pts = 150 * this.combo;
            this.addScore(pts);
            propsEngine.addBurst(J.PELVIS.x, J.PELVIS.y - 36, `TAKLA! +${pts}`, "#FBBF24");
            if (audio) audio.playScore();
          }
        }
        this.prevTorsoAng = ang;
      } else {
        this.accumulatedSpin = 0;
        this.combo = 0;
        this.prevTorsoAng = null;
      }
    } else if (this.mode === "BALANCE_CHALLENGE") {
      this.windWavePhase += dt * 1.7;
      const gust = Math.sin(this.windWavePhase) * 240 * dt;
      engine.applyDirectionalWind(gust, 0);
      const upright = J.HEAD.y < J.PELVIS.y - 40 && Math.abs(J.HEAD.x - J.PELVIS.x) < 120;
      if (upright) {
        this.balanceTimer += dt;
        if (this.balanceTimer >= 0.5) {
          this.balanceTimer -= 0.5;
          this.combo++;
          this.addScore(20);
          if (this.combo % 6 === 0 && audio) audio.playPop();
        }
      } else {
        this.combo = 0;
        this.balanceTimer = 0;
      }
    }
  }
}

// Canvas Renderer for Accessories, Props, Marionette Strings, Trails, Force Fields, Mini-Game HUD & Bursts
const StageExtrasRenderer = {
  drawBeatPulse(ctx, w, h, beatEnergy) {
    if (beatEnergy <= 0.02) return;
    const floorY = h * 0.90;
    ctx.save();
    ctx.strokeStyle = `rgba(45, 212, 191, ${(beatEnergy * 0.7).toFixed(2)})`;
    ctx.lineWidth = 3 + beatEnergy * 6;
    ctx.beginPath();
    ctx.ellipse(w * 0.48, floorY, 70 + (1 - beatEnergy) * 160, 12 + (1 - beatEnergy) * 14, 0, 0, Math.PI * 2);
    ctx.stroke();
    ctx.restore();
  },

  drawTrails(ctx, engine, colorHex = "#2DD4BF") {
    if (!engine || !engine.trails) return;
    const ids = ["LEFT_HAND", "RIGHT_HAND", "LEFT_FOOT", "RIGHT_FOOT"];
    ctx.save();
    ctx.lineCap = "round";
    for (const id of ids) {
      const pts = engine.trails[id];
      if (!pts || pts.length < 2) continue;
      for (let i = 1; i < pts.length; i++) {
        const a = pts[i - 1], b = pts[i];
        const frac = i / pts.length;
        ctx.strokeStyle = colorHex;
        ctx.globalAlpha = frac * 0.42;
        ctx.lineWidth = 2 + frac * 5;
        ctx.beginPath();
        ctx.moveTo(a.x, a.y);
        ctx.lineTo(b.x, b.y);
        ctx.stroke();
      }
    }
    ctx.restore();
  },

  drawPuppetAccessoriesBack(ctx, J, accessories) {
    if (!accessories || accessories.size === 0 || !J || !J.NECK || !J.PELVIS) return;
    const neck = J.NECK, pelvis = J.PELVIS;
    const lSh = J.LEFT_SHOULDER, rSh = J.RIGHT_SHOULDER;
    const shSpan = Math.max(28, Math.hypot(rSh.x - lSh.x, rSh.y - lSh.y));
    const torsoLen = Math.max(40, Math.hypot(pelvis.x - neck.x, pelvis.y - neck.y));

    // Flowing Cape (behind body)
    if (accessories.has("CAPE")) {
      const vx = clamp((pelvis.x - pelvis.oldX) * 5, -45, 45);
      const tAng = Math.atan2(pelvis.y - neck.y, pelvis.x - neck.x);
      const dx = Math.cos(tAng), dy = Math.sin(tAng);
      const capeLen = torsoLen * 1.48;
      const flutter = Math.sin(performance.now() * 0.009) * 14;
      const botL = { x: lSh.x + dx * capeLen - vx - shSpan * 0.25 + flutter, y: lSh.y + dy * capeLen + 10 };
      const botR = { x: rSh.x + dx * capeLen - vx + shSpan * 0.25 + flutter, y: rSh.y + dy * capeLen + 10 };
      ctx.save();
      const grad = ctx.createLinearGradient(neck.x, neck.y, (botL.x + botR.x) * 0.5, (botL.y + botR.y) * 0.5);
      grad.addColorStop(0, "#DC2626");
      grad.addColorStop(1, "#7F1D1D");
      ctx.fillStyle = grad;
      ctx.beginPath();
      ctx.moveTo(lSh.x, lSh.y);
      ctx.lineTo(rSh.x, rSh.y);
      ctx.quadraticCurveTo((rSh.x + botR.x) * 0.5 + 10, (rSh.y + botR.y) * 0.5, botR.x, botR.y);
      ctx.quadraticCurveTo((botL.x + botR.x) * 0.5, (botL.y + botR.y) * 0.5 + 18, botL.x, botL.y);
      ctx.closePath();
      ctx.fill();
      ctx.strokeStyle = "#FBBF24";
      ctx.lineWidth = 2;
      ctx.stroke();
      ctx.restore();
    }

    // Neon Wings (behind body)
    if (accessories.has("WINGS")) {
      const flap = Math.sin(performance.now() * 0.011) * 0.16;
      const mid = { x: (lSh.x + rSh.x) * 0.5, y: (lSh.y + rSh.y) * 0.5 + 8 };
      const torsoTilt = Math.atan2(pelvis.y - neck.y, pelvis.x - neck.x) - Math.PI * 0.5;
      const wingSpan = shSpan * 1.35;
      ctx.save();
      ctx.translate(mid.x, mid.y);
      ctx.rotate(torsoTilt);
      ctx.shadowColor = "#22D3EE";
      ctx.shadowBlur = 14;
      for (const side of [-1, 1]) {
        ctx.save();
        ctx.scale(side, 1);
        ctx.rotate(flap);
        const grad = ctx.createLinearGradient(0, -wingSpan * 0.5, wingSpan, wingSpan * 0.4);
        grad.addColorStop(0, "rgba(34,211,238,0.75)");
        grad.addColorStop(1, "rgba(217,70,239,0.55)");
        ctx.fillStyle = grad;
        ctx.strokeStyle = "#67E8F9";
        ctx.lineWidth = 2;
        ctx.beginPath();
        ctx.moveTo(8, 0);
        ctx.bezierCurveTo(wingSpan * 0.5, -wingSpan * 0.72, wingSpan * 1.15, -wingSpan * 0.45, wingSpan, wingSpan * 0.08);
        ctx.bezierCurveTo(wingSpan * 0.7, wingSpan * 0.25, wingSpan * 0.45, wingSpan * 0.55, 8, wingSpan * 0.28);
        ctx.closePath();
        ctx.fill();
        ctx.stroke();
        ctx.restore();
      }
      ctx.restore();
    }
  },

  drawPuppetAccessoriesFront(ctx, J, accessories) {
    if (!accessories || accessories.size === 0 || !J || !J.HEAD || !J.NECK) return;
    const head = J.HEAD, neck = J.NECK;
    const headLen = Math.max(18, Math.hypot(head.x - neck.x, head.y - neck.y));
    const headTilt = Math.atan2(head.y - neck.y, head.x - neck.x) + Math.PI * 0.5;

    // Sunglasses
    if (accessories.has("SUNGLASSES")) {
      ctx.save();
      ctx.translate(head.x, head.y);
      ctx.rotate(headTilt);
      const w = headLen * 0.42;
      const h = headLen * 0.24;
      ctx.fillStyle = "#0F172A";
      ctx.strokeStyle = "#2DD4BF";
      ctx.lineWidth = 2;
      ctx.beginPath();
      ctx.roundRect(-w - 3, -h * 0.5, w, h, 4);
      ctx.roundRect(3, -h * 0.5, w, h, 4);
      ctx.fill();
      ctx.stroke();
      ctx.beginPath();
      ctx.moveTo(-3, 0); ctx.lineTo(3, 0);
      ctx.stroke();
      ctx.restore();
    }

    // Gold Crown
    if (accessories.has("CROWN")) {
      ctx.save();
      ctx.translate(head.x, head.y);
      ctx.rotate(headTilt);
      const cw = headLen * 0.62;
      const ch = headLen * 0.46;
      const yBase = -headLen * 0.58;
      ctx.fillStyle = "#FBBF24";
      ctx.strokeStyle = "#92400E";
      ctx.lineWidth = 2;
      ctx.beginPath();
      ctx.moveTo(-cw, yBase);
      ctx.lineTo(-cw * 1.05, yBase - ch);
      ctx.lineTo(-cw * 0.42, yBase - ch * 0.45);
      ctx.lineTo(0, yBase - ch * 1.15);
      ctx.lineTo(cw * 0.42, yBase - ch * 0.45);
      ctx.lineTo(cw * 1.05, yBase - ch);
      ctx.lineTo(cw, yBase);
      ctx.closePath();
      ctx.fill();
      ctx.stroke();
      ctx.fillStyle = "#EF4444";
      ctx.beginPath();
      ctx.arc(0, yBase - ch * 0.35, 3.2, 0, Math.PI * 2);
      ctx.fill();
      ctx.restore();
    }
  },

  drawMarionettePins(ctx, engine) {
    if (!engine || !engine.pinnedJoints || engine.pinnedJoints.size === 0) return;
    ctx.save();
    for (const [id, anchor] of engine.pinnedJoints.entries()) {
      const p = engine.particles[id];
      if (!p) continue;
      ctx.setLineDash([6, 5]);
      ctx.strokeStyle = "rgba(251,191,36,0.85)";
      ctx.lineWidth = 2;
      ctx.beginPath();
      ctx.moveTo(anchor.x, 0);
      ctx.lineTo(p.x, p.y);
      ctx.stroke();
      ctx.setLineDash([]);

      ctx.fillStyle = "#FBBF24";
      ctx.strokeStyle = "#111827";
      ctx.lineWidth = 2;
      ctx.beginPath();
      ctx.arc(p.x, p.y, 7.5, 0, Math.PI * 2);
      ctx.fill();
      ctx.stroke();
    }
    ctx.restore();
  },

  drawProps(ctx, propsEngine) {
    if (!propsEngine) return;
    for (const prop of propsEngine.props) {
      ctx.save();
      if (prop.type === "TRAMPOLINE") {
        const sag = prop.compression * 10;
        const x0 = prop.x - prop.w * 0.5;
        ctx.fillStyle = "#334155";
        ctx.fillRect(x0 + 8, prop.y + 4, 8, 12);
        ctx.fillRect(x0 + prop.w - 16, prop.y + 4, 8, 12);
        ctx.strokeStyle = "#FF6B35";
        ctx.lineWidth = 8;
        ctx.lineCap = "round";
        ctx.beginPath();
        ctx.moveTo(x0, prop.y);
        ctx.quadraticCurveTo(prop.x, prop.y + sag, x0 + prop.w, prop.y);
        ctx.stroke();
        ctx.strokeStyle = "#FDE68A";
        ctx.lineWidth = 2;
        ctx.stroke();
      } else if (prop.type === "SPINNER") {
        ctx.translate(prop.x, prop.y);
        ctx.rotate(prop.angle);
        ctx.fillStyle = "#F59E0B";
        ctx.strokeStyle = "#1E293B";
        ctx.lineWidth = 2;
        ctx.beginPath();
        ctx.roundRect(-prop.halfLen, -7, prop.halfLen * 2, 14, 7);
        ctx.fill();
        ctx.stroke();
        ctx.fillStyle = "#E2E8F0";
        ctx.beginPath();
        ctx.arc(0, 0, 9, 0, Math.PI * 2);
        ctx.fill();
      } else if (prop.type === "BOUNCY_BALL") {
        const grad = ctx.createRadialGradient(prop.x - 7, prop.y - 7, 3, prop.x, prop.y, prop.radius);
        grad.addColorStop(0, "#6EE7B7");
        grad.addColorStop(1, "#059669");
        ctx.fillStyle = grad;
        ctx.strokeStyle = "#A7F3D0";
        ctx.lineWidth = 2;
        ctx.beginPath();
        ctx.arc(prop.x, prop.y, prop.radius, 0, Math.PI * 2);
        ctx.fill();
        ctx.stroke();
      } else if (prop.type === "CRATE") {
        const x0 = prop.x - prop.w * 0.5, y0 = prop.y - prop.h * 0.5;
        ctx.fillStyle = "#92400E";
        ctx.strokeStyle = "#F59E0B";
        ctx.lineWidth = 2.5;
        ctx.beginPath();
        ctx.roundRect(x0, y0, prop.w, prop.h, 8);
        ctx.fill();
        ctx.stroke();
        ctx.beginPath();
        ctx.moveTo(x0 + 6, y0 + 6); ctx.lineTo(x0 + prop.w - 6, y0 + prop.h - 6);
        ctx.moveTo(x0 + prop.w - 6, y0 + 6); ctx.lineTo(x0 + 6, y0 + prop.h - 6);
        ctx.stroke();
      } else if (prop.type === "PENDULUM") {
        ctx.strokeStyle = "#94A3B8";
        ctx.lineWidth = 3;
        ctx.beginPath();
        ctx.moveTo(prop.anchorX, prop.anchorY);
        ctx.lineTo(prop.x, prop.y);
        ctx.stroke();
        ctx.fillStyle = "#475569";
        ctx.beginPath();
        ctx.arc(prop.anchorX, prop.anchorY, 6, 0, Math.PI * 2);
        ctx.fill();
        const grad = ctx.createRadialGradient(prop.x - 6, prop.y - 6, 3, prop.x, prop.y, prop.radius);
        grad.addColorStop(0, "#E2E8F0");
        grad.addColorStop(1, "#334155");
        ctx.fillStyle = grad;
        ctx.strokeStyle = "#2DD4BF";
        ctx.lineWidth = 2;
        ctx.beginPath();
        ctx.arc(prop.x, prop.y, prop.radius, 0, Math.PI * 2);
        ctx.fill();
        ctx.stroke();
      }
      ctx.restore();
    }

    // Active Force Field Visual
    if (propsEngine.activeForceField) {
      const f = propsEngine.activeForceField;
      ctx.save();
      if (f.type === "BLACK_HOLE") {
        const grad = ctx.createRadialGradient(f.x, f.y, 4, f.x, f.y, 68);
        grad.addColorStop(0, "rgba(15,23,42,0.95)");
        grad.addColorStop(0.55, "rgba(139,92,246,0.55)");
        grad.addColorStop(1, "rgba(139,92,246,0)");
        ctx.fillStyle = grad;
        ctx.beginPath();
        ctx.arc(f.x, f.y, 68, 0, Math.PI * 2);
        ctx.fill();
      } else if (f.type === "WIND") {
        ctx.strokeStyle = "rgba(56,189,248,0.75)";
        ctx.lineWidth = 3;
        ctx.lineCap = "round";
        for (let i = -2; i <= 2; i++) {
          const y = f.y + i * 16;
          ctx.beginPath();
          ctx.moveTo(f.x - 36, y);
          ctx.lineTo(f.x + 36, y);
          ctx.stroke();
        }
      }
      ctx.restore();
    }

    // Shockwave Rings
    for (const s of propsEngine.shockwaves) {
      const alpha = clamp(1 - s.age / s.life, 0, 1);
      ctx.save();
      ctx.strokeStyle = s.color;
      ctx.globalAlpha = alpha * 0.85;
      ctx.lineWidth = 4 * alpha + 1;
      ctx.beginPath();
      ctx.arc(s.x, s.y, s.radius, 0, Math.PI * 2);
      ctx.stroke();
      ctx.restore();
    }
  },

  drawMiniGameWorld(ctx, miniGame) {
    if (!miniGame || !miniGame.mode) return;
    if (miniGame.mode === "TARGET_FLING" && miniGame.target) {
      const t = miniGame.target;
      const r = t.r + Math.sin(t.pulse) * 4;
      ctx.save();
      ctx.shadowColor = "#2DD4BF";
      ctx.shadowBlur = 16;
      ctx.fillStyle = "rgba(45,212,191,0.20)";
      ctx.strokeStyle = "#2DD4BF";
      ctx.lineWidth = 3.5;
      ctx.beginPath();
      ctx.arc(t.x, t.y, r, 0, Math.PI * 2);
      ctx.fill();
      ctx.stroke();

      ctx.strokeStyle = "#FF6B35";
      ctx.lineWidth = 3;
      ctx.beginPath();
      ctx.arc(t.x, t.y, r * 0.55, 0, Math.PI * 2);
      ctx.stroke();

      ctx.fillStyle = "#FBBF24";
      ctx.beginPath();
      ctx.arc(t.x, t.y, 7, 0, Math.PI * 2);
      ctx.fill();
      ctx.restore();
    }
  },

  drawComicBursts(ctx, propsEngine) {
    if (!propsEngine) return;
    for (const b of propsEngine.bursts) {
      const alpha = clamp(1 - b.age / b.life, 0, 1);
      const sc = 0.8 + Math.min(0.45, b.age * 2.5);
      ctx.save();
      ctx.translate(b.x, b.y);
      ctx.rotate(b.rot);
      ctx.scale(sc, sc);
      ctx.globalAlpha = alpha;
      ctx.font = "800 20px 'Space Grotesk', sans-serif";
      ctx.textAlign = "center";
      ctx.lineWidth = 4;
      ctx.strokeStyle = "#0C0F16";
      ctx.strokeText(b.text, 0, 0);
      ctx.fillStyle = b.color;
      ctx.fillText(b.text, 0, 0);
      ctx.restore();
    }
  }
};
